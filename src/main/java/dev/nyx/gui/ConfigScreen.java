package dev.nyx.gui;

import dev.nyx.Nyx;
import dev.nyx.config.ConfigManager;
import dev.nyx.util.ColorUtil;
import net.minecraft.client.gui.Click;
import net.minecraft.client.gui.DrawContext;
import net.minecraft.client.gui.screen.Screen;
import net.minecraft.client.input.CharInput;
import net.minecraft.client.input.KeyInput;
import net.minecraft.text.Text;
import org.lwjgl.glfw.GLFW;

import java.util.ArrayList;
import java.util.List;

/**
 * Config manager: your saved configs (load / overwrite / delete) and the built-in presets.
 * Configs are full copies of your setup (modules, settings, keybinds, GUI and HUD layout).
 */
public class ConfigScreen extends Screen {
    private final Screen parent;
    private List<String> configs = new ArrayList<>();
    private String name = "";
    private String pendingDelete;
    private long deleteAt, openedAt;
    private int scroll;

    private record Hit(int x, int y, int w, int h, Runnable action) {
        boolean in(double mx, double my) { return mx >= x && mx < x + w && my >= y && my < y + h; }
    }
    private final List<Hit> hits = new ArrayList<>();

    private static boolean pending;
    /** For chat commands: open on the next tick (the chat screen closes first). */
    public static void openLater() { pending = true; }
    public static void tick(net.minecraft.client.MinecraftClient mc) {
        if (pending) { pending = false; mc.setScreen(new ConfigScreen(null)); }
    }

    public ConfigScreen(Screen parent) {
        super(Text.literal("Nyx Configs"));
        this.parent = parent;
    }

    @Override public boolean shouldPause() { return false; }

    @Override
    protected void init() {
        openedAt = System.currentTimeMillis();
        configs = Nyx.config().profiles();
    }

    private void toast(String t, String s) { Toasts.push(t, s, 0xFF6AE8FF); }

    private void saveNew() {
        String n = name.trim();
        if (n.isEmpty()) return;
        if (Nyx.config().saveProfile(n)) { toast("Config saved", n); name = ""; configs = Nyx.config().profiles(); }
    }

    // ---------------- render ----------------

    private int panelW() { return Math.min(420, width - 20); }
    private int px() { return (width - panelW()) / 2; }
    private int py() { return Math.max(10, height / 2 - 120); }
    private int ph() { return Math.min(240, height - 20); }

    @Override
    public void render(DrawContext ctx, int mx, int my, float delta) {
        super.render(ctx, mx, my, delta);
        hits.clear();
        long now = System.currentTimeMillis();
        float t = Math.min(1f, (now - openedAt) / 260f);
        float e = 1 - (1 - t) * (1 - t) * (1 - t);
        var m = ctx.getMatrices();
        m.pushMatrix();
        m.translate(0, (1 - e) * 14);

        int x = px(), y = py(), w = panelW(), h = ph();
        RenderUtil.shadow(ctx, x, y, w, h, 10, 12, (int) (130 * e));
        RenderUtil.roundRectGradient(ctx, x, y, w, h, 10, Theme.glassTop() | 0xE8000000, Theme.glassBottom() | 0xF2000000);
        RenderUtil.roundOutline(ctx, x, y, w, h, 10, 0.6f, Theme.glassBorder());
        RenderUtil.accentLine(ctx, x + 12, y, w - 24, 1, 230);
        ctx.drawText(textRenderer, "Configs", x + 12, y + 10, Theme.accent(), false);
        String sub = "Load, save and share your whole setup";
        ctx.drawText(textRenderer, sub, x + 12 + textRenderer.getWidth("Configs  "), y + 10, Theme.TEXT_DIM, false);

        // close button
        int cx = x + w - 20, cy = y + 7;
        boolean ch = mx >= cx && mx < cx + 14 && my >= cy && my < cy + 14;
        RenderUtil.roundRect(ctx, cx, cy, 14, 14, 4, ch ? 0x60FF4D5E : 0x20FFFFFF);
        ctx.drawText(textRenderer, "✕", cx + 4, cy + 3, 0xFFFFFFFF, false);
        hits.add(new Hit(cx, cy, 14, 14, this::close));

        int colW = (w - 36) / 2;
        int lx = x + 12, rx = x + 24 + colW, top = y + 28;

        // ----- left: your configs -----
        ctx.drawText(textRenderer, "YOUR CONFIGS", lx, top, Theme.TEXT_DIM, false);
        // name input + save
        int iy = top + 12, iw = colW - 46;
        RenderUtil.roundRect(ctx, lx, iy, iw, 16, 5, 0xC007070B);
        RenderUtil.roundOutline(ctx, lx, iy, iw, 16, 5, 0.6f, name.isEmpty() ? Theme.glassBorder() : Theme.accent(0, 200));
        boolean caret = (now / 500) % 2 == 0;
        ctx.drawText(textRenderer, name.isEmpty() ? "New config name..." : name + (caret ? "_" : ""), lx + 5, iy + 4,
                name.isEmpty() ? 0xFF55556A : 0xFFFFFFFF, false);
        button(ctx, lx + iw + 4, iy, 42, 16, "Save", true, mx, my, this::saveNew);

        int listY = iy + 22, listH = y + h - 12 - listY, rowH = 18;
        int maxScroll = Math.max(0, configs.size() * rowH - listH);
        scroll = Math.max(0, Math.min(scroll, maxScroll));
        ctx.enableScissor(lx, listY, lx + colW, listY + listH);
        if (configs.isEmpty())
            ctx.drawText(textRenderer, "No configs yet. Type a name and hit Save.", lx + 2, listY + 4, Theme.TEXT_DIM, false);
        for (int i = 0; i < configs.size(); i++) {
            String c = configs.get(i);
            int ry = listY + i * rowH - scroll;
            if (ry + rowH < listY || ry > listY + listH) continue;
            boolean hov = mx >= lx && mx < lx + colW && my >= ry && my < ry + rowH - 2 && my >= listY && my < listY + listH;
            RenderUtil.roundRect(ctx, lx, ry, colW, rowH - 2, 5, hov ? 0x28FFFFFF : 0x12FFFFFF);
            ctx.drawText(textRenderer, c, lx + 6, ry + 4, 0xFFFFFFFF, false);
            boolean confirm = c.equals(pendingDelete) && now - deleteAt < 2500;
            int bx = lx + colW - 3;
            bx -= confirm ? 34 : 14;
            button(ctx, bx, ry + 2, confirm ? 32 : 12, 12, confirm ? "Sure?" : "✕", false, mx, my, () -> {
                if (c.equals(pendingDelete) && System.currentTimeMillis() - deleteAt < 2500) {
                    Nyx.config().deleteProfile(c); configs = Nyx.config().profiles(); pendingDelete = null; toast("Config deleted", c);
                } else { pendingDelete = c; deleteAt = System.currentTimeMillis(); }
            });
            bx -= 36;
            button(ctx, bx, ry + 2, 34, 12, "Update", false, mx, my, () -> { Nyx.config().saveProfile(c); toast("Config updated", c); });
            bx -= 30;
            button(ctx, bx, ry + 2, 28, 12, "Load", true, mx, my, () -> { if (Nyx.config().loadProfile(c)) toast("Config loaded", c); });
        }
        ctx.disableScissor();

        // ----- right: presets -----
        ctx.drawText(textRenderer, "PRESETS", rx, top, Theme.TEXT_DIM, false);
        int cy2 = top + 12;
        int cardH = Math.max(30, Math.min(44, (y + h - 12 - cy2) / ConfigManager.PRESETS.length - 4));
        for (String[] p : ConfigManager.PRESETS) {
            boolean hov = mx >= rx && mx < rx + colW && my >= cy2 && my < cy2 + cardH;
            RenderUtil.roundRect(ctx, rx, cy2, colW, cardH, 6, hov ? 0x26FFFFFF : 0x12FFFFFF);
            RenderUtil.roundRect(ctx, rx, cy2 + 4, 2, cardH - 8, 1, Theme.accent(cy2));
            ctx.drawText(textRenderer, p[1], rx + 8, cy2 + 5, 0xFFFFFFFF, false);
            String d = Nyx.config().presetDescription(p[0]);
            var lines = textRenderer.wrapLines(Text.literal(d), colW - 56);
            int ly = cy2 + 16;
            for (int i = 0; i < Math.min(2, lines.size()) && ly + 8 < cy2 + cardH; i++, ly += 9)
                ctx.drawText(textRenderer, lines.get(i), rx + 8, ly, Theme.TEXT_DIM, false);
            button(ctx, rx + colW - 44, cy2 + 4, 40, 13, "Apply", true, mx, my, () -> {
                if (Nyx.config().applyPreset(p[0])) toast("Preset applied", p[1]);
            });
            cy2 += cardH + 4;
        }
        m.popMatrix();

        String hint = "Configs are saved in .minecraft/config/nyx/profiles  ·  share the .json files with friends";
        ctx.drawText(textRenderer, hint, (width - textRenderer.getWidth(hint)) / 2, height - 12, Theme.TEXT_DIM, true);
        Toasts.render(ctx);
    }

    private void button(DrawContext ctx, int x, int y, int w, int h, String label, boolean primary, int mx, int my, Runnable r) {
        boolean hov = mx >= x && mx < x + w && my >= y && my < y + h;
        int bg = primary ? Theme.accent(y, hov ? 240 : 170) : ColorUtil.withAlpha(0xFFFFFFFF, hov ? 50 : 20);
        RenderUtil.roundRect(ctx, x, y, w, h, Math.min(5, h / 2f), bg);
        ctx.drawText(textRenderer, label, x + (w - textRenderer.getWidth(label)) / 2, y + (h - 8) / 2, 0xFFFFFFFF, false);
        hits.add(new Hit(x, y, w, h, r));
    }

    // ---------------- input ----------------

    @Override
    public boolean mouseClicked(Click click, boolean doubled) {
        if (click.button() == 0)
            for (int i = hits.size() - 1; i >= 0; i--)
                if (hits.get(i).in(click.x(), click.y())) { hits.get(i).action().run(); return true; }
        return super.mouseClicked(click, doubled);
    }

    @Override
    public boolean mouseScrolled(double mx, double my, double h, double v) {
        scroll -= (int) (v * 18);
        return true;
    }

    @Override
    public boolean keyPressed(KeyInput in) {
        int k = in.key();
        if (k == GLFW.GLFW_KEY_BACKSPACE && !name.isEmpty()) { name = name.substring(0, name.length() - 1); return true; }
        if (k == GLFW.GLFW_KEY_ENTER || k == GLFW.GLFW_KEY_KP_ENTER) { saveNew(); return true; }
        return super.keyPressed(in);
    }

    @Override
    public boolean charTyped(CharInput in) {
        int cp = in.codepoint();
        if ((Character.isLetterOrDigit(cp) || cp == '-' || cp == '_') && name.length() < 24) { name += Character.toString(cp); return true; }
        return super.charTyped(in);
    }

    @Override
    public void close() { client.setScreen(parent); }
}
