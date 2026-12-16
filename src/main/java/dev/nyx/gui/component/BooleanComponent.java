package dev.nyx.gui.component;

import dev.nyx.gui.Theme;
import dev.nyx.setting.BooleanSetting;
import dev.nyx.util.Animation;
import dev.nyx.util.ColorUtil;
import net.minecraft.client.gui.DrawContext;

public class BooleanComponent extends SettingComponent<BooleanSetting> {
    private final Animation knob;

    public BooleanComponent(BooleanSetting s) {
        super(s);
        knob = new Animation(s.isOn() ? 1 : 0);
    }

    @Override public int height() { return 13; }

    @Override
    protected void draw(DrawContext ctx, int mx, int my, float delta) {
        ctx.fill(x, y, x + w, y + height(), Theme.setting());
        dev.nyx.gui.GuiText.draw(ctx, setting.getName(), x + PAD + 2, textY(), w - PAD * 2 - 2 - 14 - 5,
                setting.isOn() ? Theme.TEXT : Theme.TEXT_DIM, hoveredNow);

        // small toggle switch
        knob.setTarget(setting.isOn() ? 1 : 0);
        float t = knob.update(delta, Theme.animSpeed());
        if (Theme.glass()) {
            float gw = 16, gh = 8, gx = x + w - PAD - gw, gy = y + (height() - gh) / 2f;
            int track = ColorUtil.blend(0x33FFFFFF, Theme.accent(y), t);
            if (Theme.glowOn() && t > 0.05f) dev.nyx.gui.RenderUtil.glow(ctx, gx, gy, gw, gh, gh / 2, ColorUtil.withAlpha(Theme.accent(y), (int) (255 * t)), 3);
            dev.nyx.gui.RenderUtil.roundRect(ctx, gx, gy, gw, gh, gh / 2, track);
            float kr = gh / 2 - 1.2f;
            dev.nyx.gui.RenderUtil.circle(ctx, gx + gh / 2 + t * (gw - gh), gy + gh / 2, kr, 0xFFFFFFFF);
            return;
        }
        int sw = 14, sh = 7;
        int sx = x + w - PAD - sw, sy = y + (height() - sh) / 2;
        ctx.fill(sx, sy, sx + sw, sy + sh, ColorUtil.blend(Theme.TRACK, Theme.accent(y), t));
        int kx = sx + 1 + Math.round(t * (sw - sh));
        ctx.fill(kx, sy + 1, kx + sh - 2, sy + sh - 1, 0xFFFFFFFF);
    }

    @Override
    public boolean mouseClicked(double mx, double my, int button) {
        if (button == 0 && hovered(mx, my)) { setting.toggle(); return true; }
        return false;
    }
}
