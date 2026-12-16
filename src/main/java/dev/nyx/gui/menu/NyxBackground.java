package dev.nyx.gui.menu;

import dev.nyx.gui.Theme;
import dev.nyx.util.ColorUtil;
import net.minecraft.client.gui.DrawContext;

/**
 * Animated client background used by the main menu and loading screens:
 * dark gradient tinted with the theme accent, slow glowing orbs, drifting stars and a vignette.
 * Pure DrawContext fills – no textures, so it works on any resource pack.
 */
public final class NyxBackground {
    private static final int STARS = 90;
    private static final float[] sx = new float[STARS], sy = new float[STARS], sp = new float[STARS], ss = new float[STARS];
    static {
        java.util.Random r = new java.util.Random(1337);
        for (int i = 0; i < STARS; i++) { sx[i] = r.nextFloat(); sy[i] = r.nextFloat(); sp[i] = 0.2f + r.nextFloat(); ss[i] = r.nextFloat(); }
    }

    private NyxBackground() {}

    public static void render(DrawContext ctx, int w, int h) { render(ctx, w, h, 255); }

    /** @param alpha 0..255, used for fade-outs */
    public static void render(DrawContext ctx, int w, int h, int alpha) {
        if (alpha <= 0) return;
        double t = System.currentTimeMillis() / 1000.0;
        int accent = Theme.accent(), accent2 = Theme.accent(220);
        int top = ColorUtil.withAlpha(ColorUtil.blend(0xFF07070B, accent, 0.10f), alpha);
        int bottom = ColorUtil.withAlpha(ColorUtil.blend(0xFF050507, accent2, 0.22f), alpha);
        ctx.fillGradient(0, 0, w, h, top, bottom);

        // glowing orbs (stacked translucent squares fake a soft glow)
        orb(ctx, w * (0.25 + 0.08 * Math.sin(t * 0.21)), h * (0.35 + 0.06 * Math.cos(t * 0.17)), Math.min(w, h) * 0.45, accent, alpha);
        orb(ctx, w * (0.78 + 0.06 * Math.cos(t * 0.19)), h * (0.70 + 0.07 * Math.sin(t * 0.23)), Math.min(w, h) * 0.38, accent2, alpha);

        // stars drifting upward, twinkling
        for (int i = 0; i < STARS; i++) {
            double y = (sy[i] - t * 0.012 * sp[i]) % 1.0;
            if (y < 0) y += 1;
            int x = (int) (sx[i] * w), yy = (int) (y * h);
            float tw = (float) (0.5 + 0.5 * Math.sin(t * (1 + sp[i] * 2) + ss[i] * 10));
            int a = (int) ((40 + 170 * tw) * alpha / 255f);
            int size = sp[i] > 0.95f ? 2 : 1;
            ctx.fill(x, yy, x + size, yy + size, ColorUtil.withAlpha(0xFFFFFFFF, a));
        }

        // vignette
        int band = h / 3, va = (int) (150 * alpha / 255f);
        ctx.fillGradient(0, 0, w, band, ColorUtil.withAlpha(0xFF000000, va), 0x00000000);
        ctx.fillGradient(0, h - band, w, h, 0x00000000, ColorUtil.withAlpha(0xFF000000, va));
    }

    private static void orb(DrawContext ctx, double cx, double cy, double r, int color, int alpha) {
        for (int i = 6; i >= 1; i--) {
            int rr = (int) (r * i / 6);
            int a = (int) (9 * alpha / 255f);
            ctx.fill((int) cx - rr, (int) cy - rr, (int) cx + rr, (int) cy + rr, ColorUtil.withAlpha(color, a));
        }
    }

    /** Big "NYX" logo: each letter in a slightly shifted accent color, with a soft shadow. */
    public static void logo(DrawContext ctx, String text, int cx, int y, float scale, int alpha) {
        var font = net.minecraft.client.MinecraftClient.getInstance().textRenderer;
        var m = ctx.getMatrices();
        int w = font.getWidth(text);
        m.pushMatrix();
        m.translate(cx - w * scale / 2f, y);
        m.scale(scale, scale);
        int x = 0;
        for (int i = 0; i < text.length(); i++) {
            String ch = String.valueOf(text.charAt(i));
            int c = ColorUtil.withAlpha(Theme.accent(i * 40), alpha);
            ctx.drawText(font, ch, x + 1, 1, ColorUtil.withAlpha(0xFF000000, alpha / 2), false);
            ctx.drawText(font, ch, x, 0, c, false);
            x += font.getWidth(ch);
        }
        m.popMatrix();
    }
}
