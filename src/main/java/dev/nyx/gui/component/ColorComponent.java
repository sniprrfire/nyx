package dev.nyx.gui.component;

import dev.nyx.gui.Theme;
import dev.nyx.setting.ColorSetting;
import dev.nyx.util.ColorUtil;
import net.minecraft.client.gui.DrawContext;

/** Hue slider: drag across the rainbow bar to pick a color. */
public class ColorComponent extends SettingComponent<ColorSetting> {
    private static final int SEGMENTS = 24;
    private boolean dragging;

    public ColorComponent(ColorSetting s) { super(s); }

    @Override public int height() { return 18; }

    @Override
    protected void draw(DrawContext ctx, int mx, int my, float delta) {
        int left = x + PAD + 2, right = x + w - PAD;
        if (dragging) {
            float pct = (float) Math.max(0, Math.min(0.999, (mx - left) / (double) (right - left)));
            setting.setHue(pct);
        }
        ctx.fill(x, y, x + w, y + height(), Theme.setting());
        dev.nyx.gui.GuiText.draw(ctx, setting.getName(), left, y + 2, right - left - 14, Theme.TEXT_DIM, hoveredNow);
        int barY = y + height() - 6, width = right - left;
        if (Theme.glass()) {
            dev.nyx.gui.RenderUtil.roundRect(ctx, right - 11, y + 2, 11, 7, 2.5f, setting.get());
            dev.nyx.gui.RenderUtil.roundOutline(ctx, right - 11, y + 2, 11, 7, 2.5f, 0.5f, 0x50FFFFFF);
            float bh = 3.5f;
            for (int i = 0; i < SEGMENTS; i++) {
                float x1 = left + width * i / (float) SEGMENTS, x2 = left + width * (i + 1) / (float) SEGMENTS;
                float rl = i == 0 ? bh / 2 : 0, rr = i == SEGMENTS - 1 ? bh / 2 : 0;
                int c = ColorUtil.hsb(i / (float) SEGMENTS, 0.7f, 1f, 255);
                dev.nyx.gui.RenderUtil.roundRect(ctx, x1, barY, x2 - x1 + (i == SEGMENTS - 1 ? 0 : 0.6f), bh, rl, rr, rr, rl, c, c);
            }
            float kx = left + setting.getHue() * width;
            dev.nyx.gui.RenderUtil.circle(ctx, kx, barY + bh / 2, 3f, 0xFFFFFFFF);
            dev.nyx.gui.RenderUtil.circle(ctx, kx, barY + bh / 2, 1.8f, setting.get());
            return;
        }
        ctx.fill(right - 10, y + 2, right, y + 9, setting.get());

        for (int i = 0; i < SEGMENTS; i++) {
            int x1 = left + width * i / SEGMENTS, x2 = left + width * (i + 1) / SEGMENTS;
            ctx.fill(x1, barY, x2, barY + 3, ColorUtil.hsb(i / (float) SEGMENTS, 0.7f, 1f, 255));
        }
        int kx = left + Math.round(setting.getHue() * width);
        ctx.fill(kx - 1, barY - 1, kx + 1, barY + 4, 0xFFFFFFFF);
    }

    @Override
    public boolean mouseClicked(double mx, double my, int button) {
        if (button == 0 && hovered(mx, my)) { dragging = true; return true; }
        return false;
    }

    @Override
    public void mouseReleased(double mx, double my, int button) { if (button == 0) dragging = false; }
}
