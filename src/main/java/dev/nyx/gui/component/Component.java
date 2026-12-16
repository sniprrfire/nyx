package dev.nyx.gui.component;

import dev.nyx.setting.Setting;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.font.TextRenderer;
import net.minecraft.client.gui.DrawContext;

public abstract class Component {
    protected static final MinecraftClient mc = MinecraftClient.getInstance();
    protected static final int PAD = 6;

    // layout of the last frame, used for hit-testing
    protected int x, y, w;

    public abstract int height();

    public void render(DrawContext ctx, int x, int y, int w, int mx, int my, float delta) {
        this.x = x; this.y = y; this.w = w;
        hoveredNow = hovered(mx, my);
        draw(ctx, mx, my, delta);
    }

    protected abstract void draw(DrawContext ctx, int mx, int my, float delta);

    public boolean mouseClicked(double mx, double my, int button) { return false; }
    public void mouseReleased(double mx, double my, int button) {}
    /** @return true if the key was consumed */
    public boolean keyPressed(int key) { return false; }

    public boolean isVisible() { return true; }
    public Setting<?> getSetting() { return null; }

    public boolean hovered(double mx, double my) {
        return mx >= x && mx < x + w && my >= y && my < y + height();
    }

    protected static TextRenderer font() { return mc.textRenderer; }

    protected boolean hoveredNow;

    /** Label on the left, value on the right; the label gets whatever room the value leaves. */
    protected void labelAndValue(DrawContext ctx, String label, String value, int ty, int labelColor, int valueColor) {
        int left = x + PAD + 2, right = x + w - PAD;
        int maxVal = (right - left) / 2;
        int vw = value == null ? 0 : dev.nyx.gui.GuiText.fittedWidth(value, maxVal);
        if (value != null) dev.nyx.gui.GuiText.draw(ctx, value, right - vw, ty, maxVal, valueColor, hoveredNow);
        dev.nyx.gui.GuiText.draw(ctx, label, left, ty, right - left - vw - (value == null ? 0 : 5), labelColor, hoveredNow);
    }
    protected int textY() { return y + (height() - 8) / 2 + 1; }
}
