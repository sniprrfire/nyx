package dev.nyx.gui.component;

import dev.nyx.gui.Theme;
import dev.nyx.setting.ModeSetting;
import net.minecraft.client.gui.DrawContext;

public class ModeComponent extends SettingComponent<ModeSetting> {
    public ModeComponent(ModeSetting s) { super(s); }

    @Override public int height() { return 13; }

    @Override
    protected void draw(DrawContext ctx, int mx, int my, float delta) {
        ctx.fill(x, y, x + w, y + height(), Theme.setting());
        String value = "\u2039 " + setting.get() + " \u203A";
        if (Theme.glass()) {
            int maxVal = (w - PAD * 2 - 2) / 2;
            int vw = dev.nyx.gui.GuiText.fittedWidth(value, maxVal);
            float cx = x + w - PAD - vw - 4;
            dev.nyx.gui.RenderUtil.roundRect(ctx, cx, y + 1.5f, vw + 8, height() - 3, (height() - 3) / 2f,
                    dev.nyx.util.ColorUtil.withAlpha(Theme.accent(y), hoveredNow ? 70 : 42));
        }
        labelAndValue(ctx, setting.getName(), value, textY(), Theme.TEXT_DIM, Theme.glass() ? 0xFFFFFFFF : Theme.accent(y));
    }

    @Override
    public boolean mouseClicked(double mx, double my, int button) {
        if (!hovered(mx, my) || button > 1) return false;
        setting.cycle(button == 0);
        return true;
    }
}
