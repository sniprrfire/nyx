package dev.nyx.gui;

import dev.nyx.gui.component.*;
import dev.nyx.module.Module;
import dev.nyx.setting.*;
import dev.nyx.util.Animation;
import dev.nyx.util.ColorUtil;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.gui.DrawContext;

import java.util.ArrayList;
import java.util.List;

public class ModuleButton {
    private static int ROW() { return Theme.row(); }

    final Module module;
    private final List<Component> components = new ArrayList<>();
    private final KeybindComponent bind;
    private final Animation expand = new Animation(0);
    private final Animation hover = new Animation(0);
    private final Animation enabledAnim;
    private boolean expanded;
    private int x, y, w;

    ModuleButton(Module module) {
        this.module = module;
        for (Setting<?> s : module.getSettings()) {
            if (s instanceof BooleanSetting b) components.add(new BooleanComponent(b));
            else if (s instanceof NumberSetting n) components.add(new NumberComponent(n));
            else if (s instanceof ModeSetting m) components.add(new ModeComponent(m));
            else if (s instanceof ColorSetting c) components.add(new ColorComponent(c));
        }
        bind = new KeybindComponent(module);
        components.add(bind);
        enabledAnim = new Animation(module.isEnabled() ? 1 : 0);
    }

    private int settingsHeight() {
        int h = 0;
        for (Component c : components) if (c.isVisible()) h += c.height();
        return h;
    }

    int height() { return ROW() + Math.round(settingsHeight() * expand.get()); }

    void render(DrawContext ctx, int x, int y, int w, int mx, int my, float delta) {
        this.x = x; this.y = y; this.w = w;
        culled = false;
        var font = MinecraftClient.getInstance().textRenderer;

        boolean rowHover = mx >= x && mx < x + w && my >= y && my < y + ROW();
        hover.setTarget(rowHover ? 1 : 0);
        enabledAnim.setTarget(module.isEnabled() ? 1 : 0);
        expand.setTarget(expanded ? 1 : 0);
        float h = hover.update(delta, 20), en = enabledAnim.update(delta, Theme.animSpeed());
        expand.update(delta, Theme.animSpeed());

        var g = Theme.gui();
        if (Theme.glass()) { renderGlass(ctx, mx, my, delta, h, en); return; }
        // row background + enabled highlight
        ctx.fill(x, y, x + w, y + ROW(), ColorUtil.blend(Theme.panel(), Theme.panelHover(), h));
        int accent = Theme.accent(y);
        String style = g.enabledStyle.get();
        if (en > 0.01f) {
            if (style.equals("Fill") || style.equals("Full"))
                ctx.fill(x, y, x + w, y + ROW(), ColorUtil.withAlpha(accent, (int) ((style.equals("Full") ? 200 : 45) * en)));
            if (style.equals("Fill") || style.equals("Bar"))
                ctx.fill(x, y, x + Math.max(1, Math.round(2 * en)), y + ROW(), accent);
        }
        int onColor = style.equals("Text") || style.equals("Bar") ? accent : 0xFFFFFFFF;
        int textColor = ColorUtil.blend(Theme.TEXT_DIM, onColor, Math.max(en, h * 0.5f));
        if (guardBlocked()) textColor = 0xFF5E5E6C;
        int ty = y + (ROW() - 8) / 2 + 1;
        drawGuard(ctx, x + w - 14, y + ROW() / 2f);
        String name = module.getName();
        int nameMax = w - 12 - (g.textAlign.is("Center") ? 0 : 18);
        int nw = GuiText.fittedWidth(name, nameMax);
        int tx = g.textAlign.is("Center") ? x + (w - nw) / 2 : x + 6 + Math.round(en * 2);
        GuiText.draw(ctx, name, tx, ty, nameMax - (g.textAlign.is("Center") ? 0 : Math.round(en * 2)), textColor, h > 0.5f);
        if (!g.textAlign.is("Center")) {
            String indicator = expanded ? "-" : "+";
            ctx.drawText(font, indicator, x + w - 6 - font.getWidth(indicator), ty, Theme.TEXT_DIM, false);
        }

        // settings (clipped while animating)
        float e = expand.get();
        if (e > 0.001f) {
            int sh = Math.round(settingsHeight() * e);
            ctx.enableScissor(x, y + ROW(), x + w, y + ROW() + sh);
            int cy = y + ROW();
            for (Component c : components) {
                if (!c.isVisible()) continue;
                c.render(ctx, x, cy, w, mx, my, delta);
                cy += c.height();
            }
            // accent line on the left of the settings block
            ctx.fill(x, y + ROW(), x + 1, y + ROW() + sh, Theme.accent(y, 160));
            ctx.disableScissor();
        }
    }

    /** Glass row: floating pill for hover/enabled, glowing status dot, inset settings card. */
    private void renderGlass(DrawContext ctx, int mx, int my, float delta, float h, float en) {
        var g = Theme.gui();
        var font = MinecraftClient.getInstance().textRenderer;
        float R = Math.max(0, Theme.radius() * 0.65f);
        int row = ROW();
        int accent = Theme.accent(y);
        String style = g.enabledStyle.get();

        if (h > 0.01f) RenderUtil.roundRect(ctx, x + 3, y + 1, w - 6, row - 2, R, ColorUtil.withAlpha(0xFFFFFF, (int) (20 * h)));
        if (en > 0.01f) {
            switch (style) {
                case "Full" -> RenderUtil.roundRect(ctx, x + 3, y + 1, w - 6, row - 2, R, R, R, R,
                        ColorUtil.withAlpha(accent, (int) (190 * en)), ColorUtil.withAlpha(Theme.accent(y + 40), (int) (150 * en)));
                case "Fill" -> RenderUtil.roundRect(ctx, x + 3, y + 1, w - 6, row - 2, R, R, R, R,
                        ColorUtil.withAlpha(accent, (int) (62 * en)), ColorUtil.withAlpha(accent, (int) (30 * en)));
                default -> {}
            }
            if (style.equals("Fill") || style.equals("Bar")) {
                float cy = y + row / 2f;
                if (Theme.glowOn()) RenderUtil.glow(ctx, x + 7, cy - 1.75f, 3.5f, 3.5f, 1.75f, ColorUtil.withAlpha(accent, (int) (255 * en)), 3);
                RenderUtil.circle(ctx, x + 8.75f, cy, 1.75f * en, accent);
            }
        }
        boolean dot = style.equals("Fill") || style.equals("Bar");
        int onColor = style.equals("Text") || style.equals("Bar") ? accent : 0xFFFFFFFF;
        int textColor = ColorUtil.blend(Theme.TEXT_DIM, onColor, Math.max(en, h * 0.5f));
        if (guardBlocked()) textColor = 0xFF5E5E6C;
        int ty = y + (row - 8) / 2 + 1;
        drawGuard(ctx, x + w - 16, y + row / 2f);
        String name = module.getName();
        int nameMax = w - 16 - (g.textAlign.is("Center") ? 0 : 18);
        int nw = GuiText.fittedWidth(name, nameMax);
        int tx = g.textAlign.is("Center") ? x + (w - nw) / 2 : x + (dot ? 9 : 7) + Math.round(en * (dot ? 4 : 2));
        GuiText.draw(ctx, name, tx, ty, nameMax, textColor, h > 0.5f);
        if (!g.textAlign.is("Center")) {
            String indicator = expanded ? "−" : "+";
            ctx.drawText(font, indicator, x + w - 8 - font.getWidth(indicator), ty, ColorUtil.withAlpha(Theme.TEXT_DIM, 170), false);
        }

        float e = expand.get();
        if (e > 0.001f) {
            int sh = Math.round(settingsHeight() * e);
            ctx.enableScissor(x, y + row, x + w, y + row + sh);
            RenderUtil.roundRect(ctx, x + 3, y + row, w - 6, settingsHeight(), R, 0x38000000);
            RenderUtil.roundRect(ctx, x + 3, y + row + 2, 1.5f, Math.max(0, settingsHeight() - 4), 0.75f, Theme.accent(y, 190));
            int cy = y + row;
            for (Component c : components) {
                if (!c.isVisible()) continue;
                c.render(ctx, x + 2, cy, w - 4, mx, my, delta);
                cy += c.height();
            }
            ctx.disableScissor();
        }
    }

    /** Off-screen: keep the layout (for clicks/tooltips) but skip all drawing. */
    // ---- Server Guard: risk dot, or a lock when this server doesn't allow the module ----

    private boolean guardBlocked() {
        return dev.nyx.guard.ServerGuard.currentServer() != null && dev.nyx.guard.ServerGuard.active()
                && !dev.nyx.guard.ServerGuard.allows(module);
    }

    private void drawGuard(DrawContext ctx, float cx, float cy) {
        var sg = dev.nyx.Nyx.modules().get(dev.nyx.module.client.ServerGuardModule.class);
        if (sg == null || !sg.isEnabled()) return;
        var risk = dev.nyx.guard.Risk.of(module);
        if (guardBlocked()) {
            boolean paused = dev.nyx.guard.ServerGuard.isPaused(module);
            int c = paused ? ColorUtil.withAlpha(risk.color, (int) (150 + 100 * Math.sin(System.currentTimeMillis() / 260.0)))
                           : 0xFF8A8A98;
            // tiny padlock: shackle + body
            int lx = Math.round(cx) - 3, ly = Math.round(cy) - 4;
            ctx.fill(lx + 1, ly, lx + 5, ly + 1, c);
            ctx.fill(lx + 1, ly, lx + 2, ly + 3, c);
            ctx.fill(lx + 4, ly, lx + 5, ly + 3, c);
            ctx.fill(lx, ly + 3, lx + 6, ly + 8, c);
            ctx.fill(lx + 2, ly + 5, lx + 4, ly + 6, 0xFF101016);
        } else if (sg.riskDots.isOn()) {
            RenderUtil.circle(ctx, cx, cy, 1.6f, ColorUtil.withAlpha(risk.color, 210));
        }
    }

    void place(int x, int y, int w) {
        this.x = x; this.y = y; this.w = w;
        culled = true;
    }

    private boolean culled;

    boolean rowHovered(double mx, double my) {
        if (culled) return false;
        return mx >= x && mx < x + w && my >= y && my < y + ROW(); }

    boolean mouseClicked(double mx, double my, int button) {
        if (culled) return false;
        if (rowHovered(mx, my)) {
            switch (button) {
                case 0 -> module.toggle();
                case 1 -> expanded = !expanded;
                case 2 -> { expanded = true; bind.startListening(); } // middle click = quick bind
                default -> {}
            }
            return true;
        }
        if (expanded && expand.get() > 0.9f) {
            for (Component c : components) if (c.isVisible() && c.mouseClicked(mx, my, button)) return true;
        }
        return false;
    }

    void mouseReleased(double mx, double my, int button) {
        for (Component c : components) c.mouseReleased(mx, my, button);
    }

    boolean keyPressed(int key) {
        for (Component c : components) if (c.keyPressed(key)) return true;
        return false;
    }

    boolean isBinding() { return bind.isListening(); }

    Component hoveredComponent(double mx, double my) {
        if (culled || !expanded || expand.get() < 0.9f) return null;
        for (Component c : components) if (c.isVisible() && c.hovered(mx, my)) return c;
        return null;
    }
}
