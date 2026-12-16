package dev.nyx.gui;

import net.minecraft.client.MinecraftClient;
import net.minecraft.client.font.TextRenderer;
import net.minecraft.client.gui.DrawContext;

/**
 * Text that always fits its space – no overlap, no "...":
 * 1. fits -> drawn normally
 * 2. slightly too long -> shrunk (down to the "Min Text Scale" GUI setting)
 * 3. still too long -> clipped at the edge and scrolled back and forth while hovered
 * The tooltip always shows the full name.
 */
public final class GuiText {
    private static final MinecraftClient mc = MinecraftClient.getInstance();

    private GuiText() {}

    public static TextRenderer font() { return mc.textRenderer; }

    /** Width the text will actually take after shrinking (for laying out things next to it). */
    public static int fittedWidth(String s, int maxW) {
        int w = font().getWidth(s);
        if (w <= maxW) return w;
        float min = Theme.gui().minTextScale.getFloat();
        return Math.min(maxW, Math.round(w * min));
    }

    public static void draw(DrawContext ctx, String s, int x, int y, int maxW, int color, boolean hovered) {
        TextRenderer f = font();
        boolean shadow = Theme.shadow();
        int w = f.getWidth(s);
        if (maxW <= 4) return;
        if (w <= maxW) { ctx.drawText(f, s, x, y, color, shadow); return; }

        float min = Theme.gui().minTextScale.getFloat();
        float scale = Math.max(min, maxW / (float) w);
        var m = ctx.getMatrices();
        if (w * scale <= maxW + 0.5f) {
            m.pushMatrix();
            m.translate(x, y + (1 - scale) * 4f);
            m.scale(scale, scale);
            ctx.drawText(f, s, 0, 0, color, shadow);
            m.popMatrix();
            return;
        }

        // too long even when shrunk: clip, and scroll while hovered
        float overflow = w * scale - maxW;
        float offset = 0;
        if (hovered && Theme.gui().scrollText.isOn()) {
            double period = 1500 + overflow * 40;                 // ms for one direction
            double t = (System.currentTimeMillis() % (long) (period * 2 + 1600)) - 800; // pause at both ends
            double p = Math.max(0, Math.min(1, t / period));
            if (t > period) p = Math.max(0, 1 - (t - period - 800) / period);
            offset = (float) (p * overflow);
        }
        ctx.enableScissor(x, y - 2, x + maxW, y + 10);
        m.pushMatrix();
        m.translate(x - offset, y + (1 - scale) * 4f);
        m.scale(scale, scale);
        ctx.drawText(f, s, 0, 0, color, shadow);
        m.popMatrix();
        ctx.disableScissor();
    }
}
