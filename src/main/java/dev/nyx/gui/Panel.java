package dev.nyx.gui;

import dev.nyx.Nyx;
import dev.nyx.module.Category;
import dev.nyx.module.Module;
import dev.nyx.util.Animation;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.gui.DrawContext;

import java.util.ArrayList;
import java.util.List;

public class Panel {
    static final int HEADER = 18;
    static int width() { return Theme.panelWidth(); }

    final Category category;
    int x, y;
    boolean open = true;
    private final Animation openAnim = new Animation(1);
    private final List<ModuleButton> buttons = new ArrayList<>();
    private boolean dragging;
    private int dragX, dragY;

    Panel(Category category, int x, int y) {
        this.category = category;
        this.x = x;
        this.y = y;
        for (Module m : Nyx.modules().inCategory(category)) buttons.add(new ModuleButton(m));
    }

    private boolean matches(ModuleButton b, String search) {
        return search.isEmpty() || b.module.getName().toLowerCase().contains(search);
    }

    void render(DrawContext ctx, int mx, int my, float delta, String search, int scroll) {
        if (dragging) { x = mx - dragX; y = my - dragY - scroll; }
        if (Theme.glass()) { renderGlass(ctx, mx, my, delta, search, scroll); return; }
        var font = MinecraftClient.getInstance().textRenderer;
        int py = y + scroll;

        // header
        final int WIDTH = width();
        var g = Theme.gui();
        int accent = Theme.accent(py);
        switch (g.headerStyle.get()) {
            case "Filled" -> ctx.fill(x, py, x + WIDTH, py + HEADER, accent);
            case "Gradient" -> ctx.fillGradient(x, py, x + WIDTH, py + HEADER, accent, Theme.header());
            default -> {
                ctx.fill(x, py, x + WIDTH, py + HEADER, Theme.header());
                ctx.fill(x, py + HEADER - 1, x + WIDTH, py + HEADER, accent);
            }
        }
        ctx.drawText(font, category.display, x + 6, py + 5, 0xFFFFFFFF, true);

        int enabled = 0, shown = 0;
        for (ModuleButton b : buttons) {
            if (b.module.isEnabled()) enabled++;
            if (matches(b, search)) shown++;
        }
        if (g.showCounts.isOn()) {
            String count = enabled + "/" + buttons.size();
            boolean filled = !g.headerStyle.is("Dark");
            ctx.drawText(font, count, x + WIDTH - 6 - font.getWidth(count), py + 5, filled ? 0xDDFFFFFF : Theme.TEXT_DIM, false);
        }

        // content
        openAnim.setTarget(open && shown > 0 ? 1 : 0);
        float t = openAnim.update(delta, Theme.animSpeed());
        if (t < 0.001f) {
            if (g.outline.isOn()) outline(ctx, x, py, WIDTH, HEADER, accent);
            return;
        }

        int full = 0;
        for (ModuleButton b : buttons) if (matches(b, search)) full += b.height();
        int visible = Math.round(full * t);

        ctx.enableScissor(x, py + HEADER, x + WIDTH, py + HEADER + visible);
        int cy = py + HEADER;
        int screenH = MinecraftClient.getInstance().getWindow().getScaledHeight();
        for (ModuleButton b : buttons) {
            if (!matches(b, search)) continue;
            int bh = b.height();
            if (cy + bh < Math.max(0, py + HEADER) || cy > Math.min(screenH, py + HEADER + visible)) b.place(x, cy, WIDTH);
            else b.render(ctx, x, cy, WIDTH, mx, my, delta);
            cy += bh;
        }
        ctx.disableScissor();
        // bottom edge
        ctx.fill(x, py + HEADER + visible, x + WIDTH, py + HEADER + visible + 2, Theme.header());
        if (g.outline.isOn()) outline(ctx, x, py, WIDTH, HEADER + visible + 2, accent);
    }

    /** Glass look: one translucent rounded body, light edge, accent light strip under the header, soft shadow. */
    private void renderGlass(DrawContext ctx, int mx, int my, float delta, String search, int scroll) {
        var font = MinecraftClient.getInstance().textRenderer;
        var g = Theme.gui();
        final int W = width();
        int py = y + scroll;
        float R = Theme.radius();

        int enabled = 0, shown = 0, full = 0;
        for (ModuleButton b : buttons) {
            if (b.module.isEnabled()) enabled++;
            if (matches(b, search)) { shown++; full += b.height(); }
        }
        openAnim.setTarget(open && shown > 0 ? 1 : 0);
        float t = openAnim.update(delta, Theme.animSpeed());
        int visible = t < 0.001f ? 0 : Math.round(full * t);
        int footer = visible > 0 ? 4 : 0;
        int total = HEADER + visible + footer;
        int accent = Theme.accent(py);

        if (g.shadows.isOn()) RenderUtil.shadow(ctx, x, py, W, total, R, 8, 120);
        RenderUtil.roundRectGradient(ctx, x, py, W, total, R, Theme.glassTop(), Theme.glassBottom());

        // header tint
        switch (g.headerStyle.get()) {
            case "Filled" -> RenderUtil.roundRect(ctx, x, py, W, HEADER, R, R, visible > 0 ? 0 : R, visible > 0 ? 0 : R,
                    dev.nyx.util.ColorUtil.withAlpha(accent, 170), dev.nyx.util.ColorUtil.withAlpha(accent, 120));
            case "Gradient" -> RenderUtil.roundRect(ctx, x, py, W, HEADER, R, R, visible > 0 ? 0 : R, visible > 0 ? 0 : R,
                    dev.nyx.util.ColorUtil.withAlpha(accent, 110), dev.nyx.util.ColorUtil.withAlpha(accent, 0));
            default -> RenderUtil.roundRect(ctx, x, py, W, HEADER, R, R, visible > 0 ? 0 : R, visible > 0 ? 0 : R,
                    0x14FFFFFF, 0x04FFFFFF);
        }
        if (visible > 0) {
            if (Theme.glowOn()) RenderUtil.accentLine(ctx, x + 4, py + HEADER - 2, W - 8, 3, 50);
            RenderUtil.accentLine(ctx, x + 4, py + HEADER - 1, W - 8, 1, 235);
        }

        int tx = x + 7;
        if (g.icons.isOn()) {
            String icon = Theme.icon(category);
            ctx.drawText(font, icon, tx, py + 5, accent, false);
            tx += font.getWidth(icon) + 4;
        }
        ctx.drawText(font, category.display, tx, py + 5, 0xFFFFFFFF, g.textShadow.isOn());
        if (g.showCounts.isOn()) {
            String count = enabled + "/" + buttons.size();
            int cw = font.getWidth(count);
            RenderUtil.roundRect(ctx, x + W - 10 - cw, py + 3.5f, cw + 6, 11, 5.5f, 0x22FFFFFF);
            ctx.drawText(font, count, x + W - 7 - cw, py + 5, Theme.TEXT_DIM, false);
        }

        if (visible > 0) {
            ctx.enableScissor(x, py + HEADER, x + W, py + HEADER + visible);
            int cy = py + HEADER;
            int screenH = MinecraftClient.getInstance().getWindow().getScaledHeight();
            int clipTop = py + HEADER, clipBottom = py + HEADER + visible;
            for (ModuleButton b : buttons) {
                if (!matches(b, search)) continue;
                int bh = b.height();
                // cull rows that are scrolled/animated out of view: only update their position for hit-testing
                if (cy + bh < Math.max(0, clipTop) || cy > Math.min(screenH, clipBottom)) b.place(x, cy, W);
                else b.render(ctx, x, cy, W, mx, my, delta);
                cy += bh;
            }
            ctx.disableScissor();
        }
        RenderUtil.roundOutline(ctx, x, py, W, total, R, 0.5f,
                g.outline.isOn() ? dev.nyx.util.ColorUtil.withAlpha(accent, 150) : Theme.glassBorder());
    }

    private static void outline(DrawContext ctx, int x, int y, int w, int h, int c) {
        ctx.fill(x - 1, y - 1, x + w + 1, y, c);
        ctx.fill(x - 1, y + h, x + w + 1, y + h + 1, c);
        ctx.fill(x - 1, y, x, y + h, c);
        ctx.fill(x + w, y, x + w + 1, y + h, c);
    }

    boolean headerHovered(double mx, double my, int scroll) {
        int py = y + scroll;
        return mx >= x && mx < x + width() && my >= py && my < py + HEADER;
    }

    boolean mouseClicked(double mx, double my, int button, String search, int scroll) {
        if (headerHovered(mx, my, scroll)) {
            if (button == 0) { dragging = true; dragX = (int) mx - x; dragY = (int) my - (y + scroll); }
            else if (button == 1) open = !open;
            return true;
        }
        if (!open || openAnim.get() < 0.9f) return false;
        for (ModuleButton b : buttons) if (matches(b, search) && b.mouseClicked(mx, my, button)) return true;
        return false;
    }

    void mouseReleased(double mx, double my, int button) {
        if (button == 0) dragging = false;
        for (ModuleButton b : buttons) b.mouseReleased(mx, my, button);
    }

    boolean keyPressed(int key) {
        for (ModuleButton b : buttons) if (b.keyPressed(key)) return true;
        return false;
    }

    boolean isBinding() {
        for (ModuleButton b : buttons) if (b.isBinding()) return true;
        return false;
    }

    /** Description of whatever the mouse is over, for the tooltip. */
    /** @return {title, description, extra} for the tooltip, or null */
    String[] hoveredDescription(double mx, double my, String search) {
        if (!open || openAnim.get() < 0.9f) return null;
        for (ModuleButton b : buttons) {
            if (!matches(b, search)) continue;
            if (b.rowHovered(mx, my)) {
                var m = b.module;
                String key = m.getKey() > 0 ? "Bind: " + dev.nyx.util.KeyHandler.name(m.getKey()) : "Not bound";
                return new String[]{m.getName(), m.getDescription(),
                        (m.isEnabled() ? "Enabled" : "Disabled") + " \u00B7 " + key + " \u00B7 right click for settings"};
            }
            var c = b.hoveredComponent(mx, my);
            if (c != null && c.getSetting() != null) {
                var st = c.getSetting();
                return new String[]{st.getName(), st.getDescription(), null};
            }
        }
        return null;
    }
}
