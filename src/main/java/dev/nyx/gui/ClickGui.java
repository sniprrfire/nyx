package dev.nyx.gui;

import dev.nyx.util.ColorUtil;
import com.google.gson.JsonObject;
import dev.nyx.Nyx;
import dev.nyx.module.Category;
import dev.nyx.module.client.ClickGuiModule;
import net.minecraft.client.gui.Click;
import net.minecraft.client.gui.DrawContext;
import net.minecraft.client.gui.screen.Screen;
import net.minecraft.client.input.CharInput;
import net.minecraft.client.input.KeyInput;
import net.minecraft.text.Text;
import org.lwjgl.glfw.GLFW;

import java.util.ArrayList;
import java.util.List;

public class ClickGui extends Screen {
    // panels live across GUI opens so positions/animations persist
    private static final List<Panel> panels = new ArrayList<>();
    private static JsonObject pendingLayout;
    private static int scroll;

    private String search = "";
    private boolean swallowChar; // char event that follows a key used for binding
    private long lastFrame = System.nanoTime();

    // open / close animation
    private final long openedAt = System.currentTimeMillis();
    private long closingAt = -1;
    private static final long OPEN_MS = 420, STAGGER_MS = 45, CLOSE_MS = 220;

    // click ripples
    private record Ripple(float x, float y, long start) {}
    private final List<Ripple> ripples = new ArrayList<>();

    // background stars (normalized 0..1 coordinates, generated once)
    private static final int STARS = 90;
    private static final float[] starX = new float[STARS], starY = new float[STARS], starS = new float[STARS], starP = new float[STARS];
    static {
        java.util.Random r = new java.util.Random(0x4E7978L);
        for (int i = 0; i < STARS; i++) { starX[i] = r.nextFloat(); starY[i] = r.nextFloat(); starS[i] = 0.4f + r.nextFloat() * 1.3f; starP[i] = r.nextFloat() * 6.28f; }
    }

    public ClickGui() {
        super(Text.literal("Nyx"));
        if (panels.isEmpty()) createPanels();
    }

    private static void createPanels() {
        int x = 10;
        for (Category c : Category.values()) {
            panels.add(new Panel(c, x, 30));
            x += Panel.width() + 8;
        }
        if (pendingLayout != null) { applyLayout(pendingLayout); pendingLayout = null; }
    }

    @Override public boolean shouldPause() { return false; }

    @Override
    public void renderBackground(DrawContext ctx, int mouseX, int mouseY, float delta) {
        // Glass + Blur: vanilla's background blur behind the panels (called once per frame by Screen).
        // Otherwise skipped: dimming is drawn in render() so it works no matter who calls renderBackground.
        var g = Nyx.modules().get(ClickGuiModule.class);
        if (g.blur.isOn() && Theme.glass() && client != null && client.world != null) super.renderBackground(ctx, mouseX, mouseY, delta);
    }

    @Override
    public void render(DrawContext ctx, int mx, int my, float tickDelta) {
        long now = System.nanoTime();
        float dt = Math.min(0.1f, (now - lastFrame) / 1_000_000_000f);
        lastFrame = now;

        ClickGuiModule g = Nyx.modules().get(ClickGuiModule.class);
        if (g.resetLayout.isOn()) { resetLayout(); g.resetLayout.set(false); }
        g.applyPresetIfChanged();
        long ms = System.currentTimeMillis();
        boolean anim = g.openAnim.isOn();
        float closeT = closingAt < 0 ? 0 : Math.min(1f, (ms - closingAt) / (float) CLOSE_MS);
        if (closingAt >= 0 && (closeT >= 1 || !anim)) { finishClose(); return; }
        float openT = anim ? Math.min(1f, (ms - openedAt) / (float) OPEN_MS) : 1f;
        float vis = openT * (1 - closeT); // overall visibility for background layers

        if (g.dimScreen.isOn())
            ctx.fill(0, 0, width, height, ((int) ((g.dimAlpha.getInt() & 0xFF) * vis)) << 24);
        renderBackgroundFx(ctx, g, vis, ms);

        String query = search.toLowerCase();
        for (int i = 0; i < panels.size(); i++) {
            Panel p = panels.get(i);
            if (!anim) { p.render(ctx, mx, my, dt, query, scroll); continue; }
            float t;
            if (closingAt < 0) t = clamp01((ms - openedAt - i * STAGGER_MS) / (float) (OPEN_MS - 120));
            else t = 1 - clamp01((ms - closingAt - (panels.size() - 1 - i) * 18L) / (float) (CLOSE_MS - 80));
            if (t <= 0) continue;
            if (t >= 1) { p.render(ctx, mx, my, dt, query, scroll); continue; }
            float e = closingAt < 0 ? easeOutBack(t) : t * t;
            float cx = p.x + Panel.width() / 2f, cy = p.y;
            var m = ctx.getMatrices();
            m.pushMatrix();
            m.translate(cx, cy + (1 - e) * -40);
            float s = 0.82f + 0.18f * e;
            m.scale(s, s);
            m.translate(-cx, -cy);
            p.render(ctx, -9999, -9999, dt, query, scroll); // no hover while animating
            m.popMatrix();
        }

        if (g.ripples.isOn()) renderRipples(ctx, ms);

        if (g.searchBar.isOn()) renderSearchBar(ctx);
        renderCornerButtons(ctx, mx, my);
        Toasts.render(ctx);

        if (Nyx.modules().get(ClickGuiModule.class).descriptions.isOn()) {
            String[] tip = null;
            for (int i = panels.size() - 1; i >= 0 && tip == null; i--)
                tip = panels.get(i).hoveredDescription(mx, my, query);
            if (tip != null) drawTooltip(ctx, tip, mx, my);
        }
    }

    // bottom-left buttons: HUD Editor / Configs
    private static final String[] CORNER = {"\u270E HUD Editor", "\u2630 Configs"};
    private int cornerX(int i) { int x = 6; for (int k = 0; k < i; k++) x += textRenderer.getWidth(CORNER[k]) + 18; return x; }
    private int cornerW(int i) { return textRenderer.getWidth(CORNER[i]) + 14; }

    private void renderCornerButtons(DrawContext ctx, int mx, int my) {
        int y = height - 22;
        for (int i = 0; i < CORNER.length; i++) {
            int x = cornerX(i), w = cornerW(i);
            boolean hov = mx >= x && mx < x + w && my >= y && my < y + 16;
            if (Theme.glass()) {
                RenderUtil.shadow(ctx, x, y, w, 16, 8, 5, 90);
                RenderUtil.roundRectGradient(ctx, x, y, w, 16, 8, Theme.glassTop(), Theme.glassBottom());
                RenderUtil.roundOutline(ctx, x, y, w, 16, 8, 0.5f, hov ? Theme.accent(0, 220) : Theme.glassBorder());
            } else {
                ctx.fill(x, y, x + w, y + 16, hov ? 0xF0202028 : 0xE0121217);
                ctx.fill(x, y + 15, x + w, y + 16, Theme.accent());
            }
            ctx.drawText(textRenderer, CORNER[i], x + 7, y + 4, hov ? Theme.accent() : Theme.TEXT, false);
        }
    }

    private boolean cornerClick(double mx, double my) {
        int y = height - 22;
        if (my < y || my >= y + 16) return false;
        for (int i = 0; i < CORNER.length; i++) {
            int x = cornerX(i);
            if (mx >= x && mx < x + cornerW(i)) {
                if (i == 0) dev.nyx.gui.hud.HudEditor.open();
                else client.setScreen(new dev.nyx.gui.ConfigScreen(this));
                return true;
            }
        }
        return false;
    }

    private static float clamp01(float v) { return v < 0 ? 0 : v > 1 ? 1 : v; }

    private static float easeOutBack(float t) {
        float c1 = 1.4f, c3 = c1 + 1;
        return 1 + c3 * (float) Math.pow(t - 1, 3) + c1 * (float) Math.pow(t - 1, 2);
    }

    /** Slow aurora bands in the accent colors + a twinkling star field drifting upwards. */
    private void renderBackgroundFx(DrawContext ctx, ClickGuiModule g, float vis, long ms) {
        String fx = g.backgroundFx.get();
        if (fx.equals("None") || vis <= 0.01f) return;
        double time = ms / 1000.0;
        if (fx.startsWith("Aurora")) {
            int bands = 3;
            for (int b = 0; b < bands; b++) {
                int col = Theme.accent(b * 60);
                // each band: a soft vertical gradient strip, its center wobbling across the screen
                int slices = 24;
                float sliceW = width / (float) slices;
                for (int i = 0; i < slices; i++) {
                    double xN = i / (double) slices;
                    double wave = Math.sin(xN * 5.5 + time * (0.35 + b * 0.12) + b * 2.1) * 0.5
                            + Math.sin(xN * 2.3 - time * 0.21 + b) * 0.5;
                    float cy = (float) (height * (0.28 + b * 0.16) + wave * height * 0.09);
                    float h = (float) (height * (0.16 + 0.05 * Math.sin(time * 0.5 + i * 0.4 + b)));
                    int a = (int) ((38 - b * 7) * vis);
                    int x0 = (int) (i * sliceW), x1 = (int) ((i + 1) * sliceW) + 1;
                    ctx.fillGradient(x0, (int) (cy - h), x1, (int) cy, 0, ColorUtil.withAlpha(col, a));
                    ctx.fillGradient(x0, (int) cy, x1, (int) (cy + h * 0.6f), ColorUtil.withAlpha(col, a), 0);
                }
            }
        }
        if (fx.endsWith("Stars") || fx.equals("Stars")) {
            for (int i = 0; i < STARS; i++) {
                float y = (float) ((starY[i] - time * 0.012 * starS[i]) % 1.0);
                if (y < 0) y += 1;
                float x = starX[i] * width + (float) Math.sin(time * 0.3 + starP[i]) * 6;
                float tw = 0.5f + 0.5f * (float) Math.sin(time * 2.2 * starS[i] + starP[i]);
                int a = (int) (200 * tw * vis);
                if (a < 6) continue;
                int c = i % 5 == 0 ? Theme.accent(i * 9, a) : ColorUtil.withAlpha(0xFFFFFFFF, a);
                RenderUtil.circle(ctx, x, y * height, starS[i] * (0.6f + 0.5f * tw), c);
            }
        }
    }

    private void renderRipples(DrawContext ctx, long ms) {
        ripples.removeIf(r -> ms - r.start() > 450);
        for (Ripple r : ripples) {
            float t = (ms - r.start()) / 450f;
            float e = 1 - (1 - t) * (1 - t);
            float rad = 3 + 16 * e;
            RenderUtil.roundOutline(ctx, r.x() - rad, r.y() - rad, rad * 2, rad * 2, rad, 1.2f * (1 - t) + 0.4f, Theme.accent(0, (int) (220 * (1 - t))));
        }
    }

    @Override
    public void close() {
        if (closingAt >= 0) return;
        if (!Nyx.modules().get(ClickGuiModule.class).openAnim.isOn()) { finishClose(); return; }
        closingAt = System.currentTimeMillis();
    }

    private void finishClose() {
        closingAt = Long.MAX_VALUE / 4; // never re-enter
        super.close();
    }

    /** Full name in accent color, then the description wrapped to the "Tooltip Width" setting. */
    private void drawTooltip(DrawContext ctx, String[] tip, int mx, int my) {
        int maxW = Theme.gui().tooltipWidth.getInt();
        java.util.List<net.minecraft.text.OrderedText> lines = new java.util.ArrayList<>();
        if (tip[1] != null && !tip[1].isEmpty())
            lines.addAll(textRenderer.wrapLines(net.minecraft.text.Text.literal(tip[1]), maxW));
        java.util.List<net.minecraft.text.OrderedText> extra = tip[2] == null ? java.util.List.of()
                : textRenderer.wrapLines(net.minecraft.text.Text.literal(tip[2]), maxW);

        int w = textRenderer.getWidth(tip[0]);
        for (var l : lines) w = Math.max(w, textRenderer.getWidth(l));
        for (var l : extra) w = Math.max(w, textRenderer.getWidth(l));
        int h = 10 + lines.size() * 10 + (extra.isEmpty() ? 0 : 3 + extra.size() * 10);

        int tx = mx + 12, ty = my + 10;
        if (tx + w + 4 > width) tx = Math.max(4, mx - w - 12);
        if (ty + h + 4 > height) ty = Math.max(4, height - h - 4);

        if (Theme.glass()) {
            float R = Math.max(3, Theme.radius());
            RenderUtil.shadow(ctx, tx - 5, ty - 5, w + 10, h + 8, R, 6, 110);
            RenderUtil.roundRectGradient(ctx, tx - 5, ty - 5, w + 10, h + 8, R, Theme.glassTop() | 0xE0000000, Theme.glassBottom() | 0xF0000000);
            RenderUtil.accentLine(ctx, tx - 3, ty - 5, w + 6, 1, 230);
            RenderUtil.roundOutline(ctx, tx - 5, ty - 5, w + 10, h + 8, R, 0.5f, Theme.glassBorder());
        } else {
            ctx.fill(tx - 4, ty - 4, tx + w + 4, ty + h + 2, 0xF20E0E12);
            ctx.fill(tx - 4, ty - 4, tx - 3, ty + h + 2, Theme.accent());
        }
        ctx.drawText(textRenderer, tip[0], tx, ty, Theme.accent(), false);
        int ly = ty + 11;
        for (var l : lines) { ctx.drawText(textRenderer, l, tx, ly, Theme.TEXT, false); ly += 10; }
        if (!extra.isEmpty()) {
            ly += 2;
            for (var l : extra) { ctx.drawText(textRenderer, l, tx, ly, Theme.TEXT_DIM, false); ly += 10; }
        }
    }

    private void renderSearchBar(DrawContext ctx) {
        int w = 160, x = (width - w) / 2, y = height - 24;
        if (Theme.glass()) {
            RenderUtil.shadow(ctx, x, y, w, 16, 8, 6, 100);
            RenderUtil.roundRectGradient(ctx, x, y, w, 16, 8, Theme.glassTop(), Theme.glassBottom());
            RenderUtil.roundOutline(ctx, x, y, w, 16, 8, 0.5f, search.isEmpty() ? Theme.glassBorder() : Theme.accent(0, 200));
            ctx.drawText(textRenderer, "\u2315", x + 6, y + 4, Theme.accent(), false);
            x += 10;
        } else {
            ctx.fill(x, y, x + w, y + 16, 0xE0121217);
            ctx.fill(x, y + 15, x + w, y + 16, Theme.accent());
        }
        boolean caret = (System.currentTimeMillis() / 500) % 2 == 0;
        String shown = search.isEmpty() ? "Search modules..." : search + (caret ? "_" : "");
        ctx.drawText(textRenderer, shown, x + 5, y + 4, search.isEmpty() ? Theme.TEXT_DIM : Theme.TEXT, false);
        String brand = Nyx.NAME + " " + Nyx.VERSION;
        ctx.drawText(textRenderer, brand, width - textRenderer.getWidth(brand) - 4, height - 12, Theme.accent(), true);
    }

    // ---- input (1.21.9+ input API) ----

    @Override
    public boolean mouseClicked(Click click, boolean doubled) {
        double mx = click.x(), my = click.y();
        int button = click.button();
        if (closingAt >= 0) return true;
        if (click.button() == 0 && cornerClick(mx, my)) return true;
        if (Nyx.modules().get(ClickGuiModule.class).ripples.isOn()) ripples.add(new Ripple((float) mx, (float) my, System.currentTimeMillis()));
        String query = search.toLowerCase();
        // topmost panel (last drawn) gets the click first
        for (int i = panels.size() - 1; i >= 0; i--) {
            Panel p = panels.get(i);
            if (p.mouseClicked(mx, my, button, query, scroll)) {
                panels.remove(i);
                panels.add(p); // bring to front
                return true;
            }
        }
        return super.mouseClicked(click, doubled);
    }

    @Override
    public boolean mouseReleased(Click click) {
        for (Panel p : panels) p.mouseReleased(click.x(), click.y(), click.button());
        return super.mouseReleased(click);
    }

    @Override
    public boolean mouseScrolled(double mx, double my, double horizontal, double vertical) {
        scroll += (int) (vertical * 14);
        return true;
    }

    @Override
    public boolean keyPressed(KeyInput input) {
        int key = input.key();
        for (Panel p : panels) if (p.keyPressed(key)) { swallowChar = true; return true; }
        swallowChar = false;

        if (key == GLFW.GLFW_KEY_BACKSPACE && !search.isEmpty()) {
            search = search.substring(0, search.length() - 1);
            return true;
        }
        if (key == GLFW.GLFW_KEY_ESCAPE && !search.isEmpty()) {
            search = "";
            return true;
        }
        // same key that opened the GUI closes it
        if (key == Nyx.modules().get(ClickGuiModule.class).getKey() && search.isEmpty()) {
            close();
            return true;
        }
        return super.keyPressed(input);
    }

    @Override
    public boolean charTyped(CharInput input) {
        if (swallowChar) { swallowChar = false; return true; }
        int cp = input.codepoint();
        if (Character.isLetterOrDigit(cp) || cp == ' ') {
            if (search.length() < 24) search += Character.toString(cp);
            return true;
        }
        return super.charTyped(input);
    }

    @Override
    public void removed() {
        Nyx.config().save();
        super.removed();
    }

    /** Puts every panel back in one row (wrapping to a new row when the screen is too narrow). */
    private void resetLayout() {
        int x = 10, y = 30, w = Panel.width();
        for (Panel p : panels) {
            if (x + w > width - 4) { x = 10; y += 200; }
            p.x = x; p.y = y; p.open = true;
            x += w + 8;
        }
        scroll = 0;
    }

    // ---- layout persistence ----

    public static JsonObject saveLayout() {
        JsonObject o = new JsonObject();
        for (Panel p : panels) {
            JsonObject po = new JsonObject();
            po.addProperty("x", p.x);
            po.addProperty("y", p.y);
            po.addProperty("open", p.open);
            o.add(p.category.name(), po);
        }
        if (panels.isEmpty() && pendingLayout != null) return pendingLayout;
        return o;
    }

    public static void loadLayout(JsonObject o) {
        if (panels.isEmpty()) { pendingLayout = o; return; } // panels are created lazily on first open
        applyLayout(o);
    }

    private static void applyLayout(JsonObject o) {
        for (Panel p : panels) {
            if (!o.has(p.category.name())) continue;
            JsonObject po = o.getAsJsonObject(p.category.name());
            p.x = po.get("x").getAsInt();
            p.y = po.get("y").getAsInt();
            p.open = po.get("open").getAsBoolean();
        }
    }
}
