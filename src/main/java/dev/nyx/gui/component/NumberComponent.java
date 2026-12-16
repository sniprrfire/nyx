package dev.nyx.gui.component;

import dev.nyx.gui.Theme;
import dev.nyx.setting.NumberSetting;
import dev.nyx.util.Animation;
import net.minecraft.client.gui.DrawContext;
import org.lwjgl.glfw.GLFW;

public class NumberComponent extends SettingComponent<NumberSetting> {
    private boolean dragging;
    private final Animation fill;

    public NumberComponent(NumberSetting s) {
        super(s);
        fill = new Animation((float) s.getPercent());
    }

    @Override public int height() { return 17; }

    @Override
    protected void draw(DrawContext ctx, int mx, int my, float delta) {
        int left = x + PAD + 2, right = x + w - PAD;
        if (dragging) {
            double pct = Math.max(0, Math.min(1, (mx - left) / (double) (right - left)));
            setting.set(setting.getMin() + pct * (setting.getMax() - setting.getMin()));
        }

        ctx.fill(x, y, x + w, y + height(), Theme.setting());
        labelAndValue(ctx, setting.getName(), setting.display(), y + 2, Theme.TEXT_DIM, Theme.TEXT);

        fill.setTarget((float) setting.getPercent());
        float p = fill.update(delta, Theme.animSpeed() * 1.5f);
        int barY = y + height() - 5;
        if (Theme.glass()) {
            float bh = 2.5f, by = barY - 0.25f, endX = left + p * (right - left);
            dev.nyx.gui.RenderUtil.roundRect(ctx, left, by, right - left, bh, bh / 2, 0x30FFFFFF);
            dev.nyx.gui.RenderUtil.roundRect(ctx, left, by, Math.max(bh, endX - left), bh, bh / 2, Theme.accent(y));
            if (Theme.glowOn() && (dragging || hoveredNow)) dev.nyx.gui.RenderUtil.glow(ctx, endX - 2.75f, by + bh / 2 - 2.75f, 5.5f, 5.5f, 2.75f, Theme.accent(y), 3);
            dev.nyx.gui.RenderUtil.circle(ctx, endX, by + bh / 2, dragging ? 3.2f : 2.75f, 0xFFFFFFFF);
            return;
        }
        ctx.fill(left, barY, right, barY + 2, Theme.TRACK);
        int end = left + Math.round(p * (right - left));
        ctx.fill(left, barY, end, barY + 2, Theme.accent(y));
        ctx.fill(end - 1, barY - 1, end + 1, barY + 3, 0xFFFFFFFF);
    }

    @Override
    public boolean mouseClicked(double mx, double my, int button) {
        if (!hovered(mx, my)) return false;
        if (button == 0) { dragging = true; return true; }
        if (button == 1) { // right click: step down, shift+right click: step up
            boolean shift = GLFW.glfwGetKey(mc.getWindow().getHandle(), GLFW.GLFW_KEY_LEFT_SHIFT) == GLFW.GLFW_PRESS;
            setting.set(setting.get() + (shift ? setting.getStep() : -setting.getStep()));
            return true;
        }
        return false;
    }

    @Override
    public void mouseReleased(double mx, double my, int button) { if (button == 0) dragging = false; }
}
