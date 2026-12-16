package dev.nyx.gui.hud;

import dev.nyx.Nyx;
import dev.nyx.gui.RenderUtil;
import dev.nyx.gui.Theme;
import dev.nyx.module.Module;
import dev.nyx.module.client.HudModule;
import dev.nyx.setting.BooleanSetting;
import dev.nyx.util.ColorUtil;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.gui.Click;
import net.minecraft.client.gui.DrawContext;
import net.minecraft.client.gui.screen.Screen;
import net.minecraft.client.input.KeyInput;
import net.minecraft.text.Text;
import org.lwjgl.glfw.GLFW;

import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.Deque;
import java.util.List;

/**
 * HUD editor (Lunar-style): drag HUD elements, snap to screen edges / center / other elements
 * with guide lines, scale with the corner handle or the mouse wheel, toggle elements on and off.
 *   Drag = move (hold Shift = no snapping)    Wheel / corner handle = scale (50% - 300%)
 *   Right click = reset element    Arrows = nudge (Shift = 10px)    R / Delete = reset selected
 *   Ctrl+Z = undo    Esc = save and close
 */
public class HudEditor extends Screen {
    private static boolean open, pending;
    private static Screen pendingParent;

    /** Queue opening (works from chat commands, keybinds and the ClickGUI). */
    public static void open() {
        pending = true;
        pendingParent = MinecraftClient.getInstance().currentScreen instanceof dev.nyx.gui.ClickGui cg ? cg : null;
    }

    /** Called every client tick. */
    public static void tick(MinecraftClient mc) {
        if (!pending) return;
        pending = false;
        if (mc.player == null) return; // needs a world: the editor moves the live HUD
        mc.setScreen(new HudEditor(pendingParent));
    }

    public static boolean isOpen() { return open; }

    // ---- what can be toggled from the "Elements" menu ----
    private record Toggle(String label, java.util.function.BooleanSupplier on, Runnable flip) {}

    private static final String[] HUD_MODULES = {
            "Keystrokes", "TargetHUD", "ArmorHUD", "PotionHUD", "Radar", "Clock", "CompassBar", "InventoryHUD",
            "ItemCounter", "PlayerList", "SaturationHUD", "ServerInfo", "SessionInfo", "SpeedGraph", "BlockInfo",
            "FlightHUD", "RegionMap"
    };

    private final Screen parent;
    private final List<Toggle> toggles = new ArrayList<>();
    private boolean snap = true, menuOpen;

    private HudElement selected, dragging;
    private boolean scaling;
    private float grabX, grabY;
    private float guideX = -1, guideY = -1;
    private long openedAt;

    private record Snapshot(HudElement e, float dx, float dy, float scale) {}
    private final Deque<Snapshot> undo = new ArrayDeque<>();

    public HudEditor(Screen parent) {
        super(Text.literal("Nyx HUD Editor"));
        this.parent = parent;
    }

    @Override public boolean shouldPause() { return false; }

    @Override
    protected void init() {
        open = true;
        openedAt = System.currentTimeMillis();
        toggles.clear();
        HudModule hud = Nyx.modules().get(HudModule.class);
        toggles.add(setting("Watermark", hud.watermark, hud));
        toggles.add(setting("ArrayList", hud.arrayList, hud));
        for (String n : HUD_MODULES) {
            Module m = Nyx.modules().get(n);
            if (m != null) toggles.add(new Toggle(n, m::isEnabled, m::toggle));
        }
    }

    private static Toggle setting(String label, BooleanSetting s, HudModule hud) {
        return new Toggle(label, () -> hud.isEnabled() && s.isOn(), () -> {
            if (!hud.isEnabled()) { hud.setEnabled(true); s.set(true); }
            else s.set(!s.isOn());
        });
    }

    // ---------------- geometry ----------------

    private List<HudElement> visible() {
        List<HudElement> out = new ArrayList<>();
        for (HudElement e : HudElement.all()) if (e.visible()) out.add(e);
        return out;
    }

    private static boolean inside(HudElement e, double mx, double my) {
        return mx >= e.sx() && mx <= e.sx() + e.sw() && my >= e.sy() && my <= e.sy() + e.sh();
    }

    private static boolean onHandle(HudElement e, double mx, double my) {
        float hx = e.sx() + e.sw(), hy = e.sy() + e.sh();
        return Math.abs(mx - hx) <= 4 && Math.abs(my - hy) <= 4;
    }

    private HudElement elementAt(double mx, double my) {
        HudElement best = null;
        for (HudElement e : visible())
            if (inside(e, mx, my) && (best == null || e.sw() * e.sh() < best.sw() * best.sh())) best = e; // smallest on top
        return best;
    }

    private boolean shiftDown() {
        long h = client.getWindow().getHandle();
        return GLFW.glfwGetKey(h, GLFW.GLFW_KEY_LEFT_SHIFT) == GLFW.GLFW_PRESS || GLFW.glfwGetKey(h, GLFW.GLFW_KEY_RIGHT_SHIFT) == GLFW.GLFW_PRESS;
    }

    private void pushUndo(HudElement e) {
        undo.push(new Snapshot(e, e.dx, e.dy, e.scale));
        while (undo.size() > 50) undo.removeLast();
    }

    // toolbar: [Elements] [Snap] [Reset All] [Done]
    private static final String[] TOOLS = {"Elements", "Snap", "Reset All", "Done"};
    private int toolX(int i) {
        int total = 0;
        for (String t : TOOLS) total += toolW(t) + 4;
        int x = width / 2 - total / 2;
        for (int k = 0; k < i; k++) x += toolW(TOOLS[k]) + 4;
        return x;
    }
    private int toolW(String t) { return textRenderer.getWidth(t.equals("Snap") ? "Snap: Off" : t) + 16; }
    private static final int TOOL_Y = 8, TOOL_H = 16;

    // ---------------- render ----------------

    @Override
    public void renderBackground(DrawContext ctx, int mouseX, int mouseY, float delta) {
        // no blur / dirt: the live HUD has to stay visible behind the editor
    }

    @Override
    public void render(DrawContext ctx, int mx, int my, float delta) {
        long now = System.currentTimeMillis();
        float intro = Math.min(1f, (now - openedAt) / 250f);
        // faint grid + center lines
        int ga = (int) (14 * intro);
        for (int x = 0; x < width; x += 20) ctx.fill(x, 0, x + 1, height, ColorUtil.withAlpha(0xFFFFFFFF, ga));
        for (int y = 0; y < height; y += 20) ctx.fill(0, y, width, y + 1, ColorUtil.withAlpha(0xFFFFFFFF, ga));
        ctx.fill(width / 2, 0, width / 2 + 1, height, Theme.accent(0, (int) (40 * intro)));
        ctx.fill(0, height / 2, width, height / 2 + 1, Theme.accent(0, (int) (40 * intro)));

        updateDrag(mx, my);

        HudElement hover = dragging != null ? dragging : elementAt(mx, my);
        for (HudElement e : visible()) {
            float x = e.sx(), y = e.sy(), w = e.sw(), h = e.sh();
            boolean sel = e == selected, hov = e == hover;
            if (sel) {
                if (Theme.gui().glow.isOn()) RenderUtil.glow(ctx, x - 1, y - 1, w + 2, h + 2, 3, Theme.accent(0, 120), 6);
                RenderUtil.roundOutline(ctx, x - 1, y - 1, w + 2, h + 2, 3, 1f, Theme.accent());
                // corner handle
                RenderUtil.roundRect(ctx, x + w - 3, y + h - 3, 6, 6, 2, 0xFFFFFFFF);
                RenderUtil.roundOutline(ctx, x + w - 3, y + h - 3, 6, 6, 2, 0.75f, Theme.accent());
            } else {
                RenderUtil.roundRect(ctx, x - 1, y - 1, w + 2, h + 2, 3, ColorUtil.withAlpha(0xFFFFFFFF, hov ? 26 : 10));
                RenderUtil.roundOutline(ctx, x - 1, y - 1, w + 2, h + 2, 3, 0.6f, ColorUtil.withAlpha(0xFFFFFFFF, hov ? 170 : 60));
            }
            if (sel || hov) {
                String label = e.name + "  " + Math.round(e.scale * 100) + "%";
                int lw = textRenderer.getWidth(label) + 8;
                float ly = y - 14 < 0 ? y + h + 3 : y - 14;
                float lx = Math.max(2, Math.min(width - lw - 2, x));
                RenderUtil.roundRect(ctx, lx, ly, lw, 11, 3, sel ? Theme.accent(0, 230) : 0xC0101016);
                ctx.drawText(textRenderer, label, (int) lx + 4, (int) ly + 2, 0xFFFFFFFF, false);
            }
        }

        // snap guides
        if (dragging != null && !scaling) {
            if (guideX >= 0) ctx.fill((int) guideX, 0, (int) guideX + 1, height, Theme.accent(0, 220));
            if (guideY >= 0) ctx.fill(0, (int) guideY, width, (int) guideY + 1, Theme.accent(0, 220));
        }

        renderToolbar(ctx, mx, my, intro);
        if (menuOpen) renderMenu(ctx, mx, my);

        String hint = "Drag to move  ·  Shift = free  ·  Wheel / corner = scale  ·  Right click = reset  ·  Ctrl+Z = undo  ·  Esc = save";
        ctx.drawText(textRenderer, hint, (width - textRenderer.getWidth(hint)) / 2, height - 12, ColorUtil.withAlpha(Theme.TEXT_DIM, (int) (255 * intro)), true);
    }

    private void renderToolbar(DrawContext ctx, int mx, int my, float intro) {
        int x0 = toolX(0), x1 = toolX(TOOLS.length - 1) + toolW(TOOLS[TOOLS.length - 1]);
        RenderUtil.shadow(ctx, x0 - 4, TOOL_Y - 4, x1 - x0 + 8, TOOL_H + 8, 8, 6, 110);
        RenderUtil.roundRectGradient(ctx, x0 - 4, TOOL_Y - 4, x1 - x0 + 8, TOOL_H + 8, 8, Theme.glassTop() | 0xD0000000, Theme.glassBottom() | 0xE0000000);
        RenderUtil.roundOutline(ctx, x0 - 4, TOOL_Y - 4, x1 - x0 + 8, TOOL_H + 8, 8, 0.5f, Theme.glassBorder());
        for (int i = 0; i < TOOLS.length; i++) {
            String t = TOOLS[i].equals("Snap") ? (snap ? "Snap: On" : "Snap: Off") : TOOLS[i];
            int x = toolX(i), w = toolW(TOOLS[i]);
            boolean hov = mx >= x && mx < x + w && my >= TOOL_Y && my < TOOL_Y + TOOL_H;
            boolean active = (i == 0 && menuOpen) || (i == 1 && snap) || i == 3;
            int bg = active ? Theme.accent(x, hov ? 230 : 170) : ColorUtil.withAlpha(0xFFFFFFFF, hov ? 40 : 14);
            RenderUtil.roundRect(ctx, x, TOOL_Y, w, TOOL_H, 5, bg);
            ctx.drawText(textRenderer, t, x + (w - textRenderer.getWidth(t)) / 2, TOOL_Y + 4, 0xFFFFFFFF, false);
        }
    }

    private int menuX() { return toolX(0); }
    private int menuY() { return TOOL_Y + TOOL_H + 6; }
    private static final int MENU_W = 120, ROW = 13;

    private void renderMenu(DrawContext ctx, int mx, int my) {
        int x = menuX(), y = menuY(), h = toggles.size() * ROW + 6;
        RenderUtil.shadow(ctx, x, y, MENU_W, h, 6, 6, 120);
        RenderUtil.roundRectGradient(ctx, x, y, MENU_W, h, 6, Theme.glassTop() | 0xE8000000, Theme.glassBottom() | 0xF0000000);
        RenderUtil.roundOutline(ctx, x, y, MENU_W, h, 6, 0.5f, Theme.glassBorder());
        for (int i = 0; i < toggles.size(); i++) {
            Toggle t = toggles.get(i);
            int ry = y + 3 + i * ROW;
            boolean hov = mx >= x && mx < x + MENU_W && my >= ry && my < ry + ROW;
            if (hov) RenderUtil.roundRect(ctx, x + 2, ry, MENU_W - 4, ROW, 3, 0x22FFFFFF);
            boolean on = t.on().getAsBoolean();
            ctx.drawText(textRenderer, t.label(), x + 7, ry + 3, on ? 0xFFFFFFFF : Theme.TEXT_DIM, false);
            // switch
            int sx = x + MENU_W - 22, sy = ry + 3;
            RenderUtil.roundRect(ctx, sx, sy, 16, 7, 3.5f, on ? Theme.accent(ry, 220) : 0x40FFFFFF);
            RenderUtil.circle(ctx, on ? sx + 12.5f : sx + 3.5f, sy + 3.5f, 2.6f, 0xFFFFFFFF);
        }
    }

    // ---------------- dragging / snapping ----------------

    private void updateDrag(double mx, double my) {
        guideX = guideY = -1;
        if (dragging == null) return;
        HudElement e = dragging;
        if (scaling) {
            float s = (float) ((mx - e.sx()) / Math.max(1, e.bw));
            s = Math.round(Math.max(0.5f, Math.min(3f, s)) * 20) / 20f; // 5% steps
            e.scale = s;
            return;
        }
        float w = e.sw(), h = e.sh();
        float px = (float) mx - grabX, py = (float) my - grabY;
        if (snap && !shiftDown()) {
            float[] xs = {2, width / 2f, width - 2};
            float[] ys = {2, height / 2f, height - 2};
            List<Float> tx = new ArrayList<>(), ty = new ArrayList<>();
            for (float v : xs) tx.add(v);
            for (float v : ys) ty.add(v);
            for (HudElement o : visible()) {
                if (o == e) continue;
                tx.add(o.sx()); tx.add(o.sx() + o.sw() / 2); tx.add(o.sx() + o.sw());
                ty.add(o.sy()); ty.add(o.sy() + o.sh() / 2); ty.add(o.sy() + o.sh());
            }
            float best = 5;
            float[] edgesX = {px, px + w / 2, px + w};
            for (float t : tx) for (int k = 0; k < 3; k++) {
                float d = Math.abs(edgesX[k] - t);
                if (d < best) { best = d; guideX = t; px += t - edgesX[k]; edgesX = new float[]{px, px + w / 2, px + w}; }
            }
            best = 5;
            float[] edgesY = {py, py + h / 2, py + h};
            for (float t : ty) for (int k = 0; k < 3; k++) {
                float d = Math.abs(edgesY[k] - t);
                if (d < best) { best = d; guideY = t; py += t - edgesY[k]; edgesY = new float[]{py, py + h / 2, py + h}; }
            }
        }
        px = Math.max(0, Math.min(width - w, px));
        py = Math.max(0, Math.min(height - h, py));
        e.dx = Math.round(px - e.bx);
        e.dy = Math.round(py - e.by);
    }

    // ---------------- input ----------------

    @Override
    public boolean mouseClicked(Click click, boolean doubled) {
        double mx = click.x(), my = click.y();
        int b = click.button();
        // toolbar
        if (my >= TOOL_Y && my < TOOL_Y + TOOL_H) {
            for (int i = 0; i < TOOLS.length; i++) {
                int x = toolX(i), w = toolW(TOOLS[i]);
                if (mx >= x && mx < x + w) {
                    switch (i) {
                        case 0 -> menuOpen = !menuOpen;
                        case 1 -> snap = !snap;
                        case 2 -> { for (HudElement e : HudElement.all()) { if (e.moved()) pushUndo(e); e.reset(); } }
                        case 3 -> close();
                    }
                    return true;
                }
            }
        }
        // elements menu
        if (menuOpen) {
            int x = menuX(), y = menuY(), h = toggles.size() * ROW + 6;
            if (mx >= x && mx < x + MENU_W && my >= y && my < y + h) {
                int i = (int) ((my - y - 3) / ROW);
                if (i >= 0 && i < toggles.size()) toggles.get(i).flip().run();
                return true;
            }
            menuOpen = false;
        }
        // handle of the selected element first (it sits on the corner, partly outside)
        if (b == 0 && selected != null && selected.visible() && onHandle(selected, mx, my)) {
            pushUndo(selected);
            dragging = selected; scaling = true;
            return true;
        }
        HudElement e = elementAt(mx, my);
        if (e == null) { selected = null; return super.mouseClicked(click, doubled); }
        selected = e;
        if (b == 1 || (b == 0 && doubled)) { pushUndo(e); e.reset(); return true; } // right / double click = reset
        if (b == 0) {
            pushUndo(e);
            dragging = e; scaling = false;
            grabX = (float) mx - e.sx(); grabY = (float) my - e.sy();
        }
        return true;
    }

    @Override
    public boolean mouseReleased(Click click) {
        dragging = null; scaling = false;
        return super.mouseReleased(click);
    }

    @Override
    public boolean mouseScrolled(double mx, double my, double horizontal, double vertical) {
        HudElement e = elementAt(mx, my);
        if (e == null) e = selected;
        if (e == null) return false;
        if (e != selected) selected = e;
        pushUndo(e);
        e.scale = Math.round(Math.max(0.5f, Math.min(3f, e.scale + (float) Math.signum(vertical) * 0.05f)) * 20) / 20f;
        return true;
    }

    @Override
    public boolean keyPressed(KeyInput in) {
        int k = in.key();
        boolean ctrl = (in.modifiers() & GLFW.GLFW_MOD_CONTROL) != 0, shift = (in.modifiers() & GLFW.GLFW_MOD_SHIFT) != 0;
        if (ctrl && k == GLFW.GLFW_KEY_Z) {
            Snapshot s = undo.poll();
            if (s != null) { s.e().dx = s.dx(); s.e().dy = s.dy(); s.e().scale = s.scale(); selected = s.e(); }
            return true;
        }
        if (selected != null) {
            int step = shift ? 10 : 1;
            switch (k) {
                case GLFW.GLFW_KEY_LEFT -> { pushUndo(selected); selected.dx -= step; return true; }
                case GLFW.GLFW_KEY_RIGHT -> { pushUndo(selected); selected.dx += step; return true; }
                case GLFW.GLFW_KEY_UP -> { pushUndo(selected); selected.dy -= step; return true; }
                case GLFW.GLFW_KEY_DOWN -> { pushUndo(selected); selected.dy += step; return true; }
                case GLFW.GLFW_KEY_R, GLFW.GLFW_KEY_DELETE -> { pushUndo(selected); selected.reset(); return true; }
                default -> {}
            }
        }
        return super.keyPressed(in);
    }

    @Override
    public void close() {
        client.setScreen(parent);
    }

    @Override
    public void removed() {
        open = false;
        Nyx.config().save();
        super.removed();
    }
}
