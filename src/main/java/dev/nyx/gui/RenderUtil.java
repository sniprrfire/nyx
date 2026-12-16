package dev.nyx.gui;

import dev.nyx.Nyx;
import dev.nyx.util.ColorUtil;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.gl.RenderPipelines;
import net.minecraft.client.gui.DrawContext;
import net.minecraft.client.texture.NativeImage;
import net.minecraft.client.texture.NativeImageBackedTexture;
import net.minecraft.util.Identifier;
import org.joml.Matrix3x2fStack;

import java.util.HashMap;
import java.util.Map;

/**
 * Fast smooth rounded shapes for the GUI and HUD.
 *
 * <p>Corners, rings, shadows and glows come from small white alpha-mask textures that are generated once per size
 * (in real screen pixels, anti-aliased) and cached. Each shape is drawn as a 9-slice: 4 textured corner quads plus
 * a few plain fills. A rounded rect is ~7 draw calls no matter how big the radius or GUI scale is (the old version
 * drew every corner pixel row separately, which made the ClickGUI lag).</p>
 *
 * <p>All drawing happens in physical pixels (GUI scale undone), so corners stay crisp and 1:1 with the texture.</p>
 */
public final class RenderUtil {
    private RenderUtil() {}

    private static final MinecraftClient mc = MinecraftClient.getInstance();
    private static final Map<Long, Mask> masks = new HashMap<>();
    private static boolean texturesBroken;

    /** A generated mask: full shape is size×size; the corner quadrant is q×q. */
    private record Mask(Identifier id, int size, int q) {}

    private static double scale() {
        return Math.max(1.0, (double) mc.getWindow().getScaleFactor());
    }

    // ------------------------------------------------------------------ mask textures

    private static final int DISC = 0, RING = 1, SOFT = 2;

    /**
     * DISC: anti-aliased disc of radius r (texture 2r×2r).
     * RING: anti-aliased ring, outer radius r, thickness t.
     * SOFT: disc of radius r blurred outward by t (texture 2(r+t)), used for shadows and glows.
     */
    private static Mask mask(int type, int r, int t) {
        long key = ((long) type << 40) | ((long) r << 20) | t;
        Mask m = masks.get(key);
        if (m != null) return m;
        int q = type == SOFT ? r + t : r;
        int size = q * 2;
        try {
            NativeImage img = new NativeImage(size, size, true);
            double c = q; // center
            for (int y = 0; y < size; y++)
                for (int x = 0; x < size; x++) {
                    float a;
                    if (type == SOFT) {
                        double d = dist(x, y, c) - r;
                        a = d <= 0 ? 1f : (float) Math.pow(Math.max(0, 1 - d / Math.max(1, t)), 2.2);
                    } else {
                        a = coverage(x, y, c, r);
                        if (type == RING) a = Math.max(0, a - coverage(x, y, c, Math.max(0, r - t)));
                    }
                    img.setColorArgb(x, y, ((int) (a * 255 + 0.5f) << 24) | 0xFFFFFF);
                }
            Identifier id = Identifier.of("nyx", "shape/" + type + "_" + r + "_" + t);
            NativeImageBackedTexture tex = new NativeImageBackedTexture(() -> "nyx_shape", img);
            mc.getTextureManager().registerTexture(id, tex);
            tex.upload();
            m = new Mask(id, size, q);
        } catch (Throwable e) {
            if (!texturesBroken) Nyx.LOGGER.warn("Nyx: shape textures unavailable, using square fallback", e);
            texturesBroken = true;
            m = new Mask(null, size, q);
        }
        masks.put(key, m);
        return m;
    }

    private static double dist(int x, int y, double c) {
        double dx = x + 0.5 - c, dy = y + 0.5 - c;
        return Math.sqrt(dx * dx + dy * dy);
    }

    /** Fraction of the pixel covered by a disc of radius r (4×4 supersampling). */
    private static float coverage(int x, int y, double c, double r) {
        if (r <= 0) return 0;
        double r2 = r * r;
        int in = 0;
        for (int sy = 0; sy < 4; sy++)
            for (int sx = 0; sx < 4; sx++) {
                double dx = x + (sx + 0.5) / 4 - c, dy = y + (sy + 0.5) / 4 - c;
                if (dx * dx + dy * dy <= r2) in++;
            }
        return in / 16f;
    }

    /** Draws one quadrant (0 = TL, 1 = TR, 2 = BR, 3 = BL) of a mask at physical pixel position. */
    private static void quadrant(DrawContext ctx, Mask m, int corner, int x, int y, int color) {
        if (m.id() == null) { ctx.fill(x, y, x + m.q(), y + m.q(), color); return; }
        int u = (corner == 1 || corner == 2) ? m.q() : 0;
        int v = (corner >= 2) ? m.q() : 0;
        ctx.drawTexture(RenderPipelines.GUI_TEXTURED, m.id(), x, y, u, v, m.q(), m.q(), m.q(), m.q(), m.size(), m.size(), color);
    }

    /** Stretches a 1-pixel strip of a mask (for soft edges). horizontal = strip along the top/bottom edge. */
    private static void strip(DrawContext ctx, Mask m, boolean topOrLeft, boolean horizontal, int x, int y, int len, int color) {
        if (len <= 0) return;
        if (m.id() == null) {
            if (horizontal) ctx.fill(x, y, x + len, y + m.q(), color); else ctx.fill(x, y, x + m.q(), y + len, color);
            return;
        }
        int q = m.q();
        if (horizontal) // column at the center of the texture, top or bottom half
            ctx.drawTexture(RenderPipelines.GUI_TEXTURED, m.id(), x, y, q, topOrLeft ? 0 : q, len, q, 1, q, m.size(), m.size(), color);
        else            // row at the center, left or right half
            ctx.drawTexture(RenderPipelines.GUI_TEXTURED, m.id(), x, y, topOrLeft ? 0 : q, q, q, len, q, 1, m.size(), m.size(), color);
    }

    private static Matrix3x2fStack begin(DrawContext ctx, double s) {
        Matrix3x2fStack m = ctx.getMatrices();
        m.pushMatrix();
        m.scale((float) (1 / s), (float) (1 / s));
        return m;
    }

    // ------------------------------------------------------------------ rounded rect

    public static void roundRect(DrawContext ctx, float x, float y, float w, float h, float r, int color) {
        roundRect(ctx, x, y, w, h, r, r, r, r, color, color);
    }

    /** Vertical gradient (top → bottom) rounded rect. */
    public static void roundRectGradient(DrawContext ctx, float x, float y, float w, float h, float r, int top, int bottom) {
        roundRect(ctx, x, y, w, h, r, r, r, r, top, bottom);
    }

    public static void roundRectTop(DrawContext ctx, float x, float y, float w, float h, float r, int color) {
        roundRect(ctx, x, y, w, h, r, r, 0, 0, color, color);
    }

    public static void roundRectBottom(DrawContext ctx, float x, float y, float w, float h, float r, int color) {
        roundRect(ctx, x, y, w, h, 0, 0, r, r, color, color);
    }

    /** Radii top-left, top-right, bottom-right, bottom-left (GUI units) and a vertical gradient. */
    public static void roundRect(DrawContext ctx, float x, float y, float w, float h,
                                 float rtl, float rtr, float rbr, float rbl, int top, int bottom) {
        if (w <= 0 || h <= 0 || ((top | bottom) >>> 24) == 0) return;
        double s = scale();
        int X = (int) Math.round(x * s), Y = (int) Math.round(y * s);
        int W = (int) Math.round((x + w) * s) - X, H = (int) Math.round((y + h) * s) - Y;
        if (W <= 0 || H <= 0) return;
        int max = Math.min(W, H) / 2;
        int TL = clampR(rtl * s, max), TR = clampR(rtr * s, max), BR = clampR(rbr * s, max), BL = clampR(rbl * s, max);
        boolean grad = top != bottom;
        int mt = Math.max(TL, TR), mb = Math.max(BL, BR);
        int topC = grad ? ColorUtil.blend(top, bottom, mt / 2f / H) : top;
        int botC = grad ? ColorUtil.blend(top, bottom, 1 - mb / 2f / H) : top;

        begin(ctx, s);
        // corners
        if (TL > 0) quadrant(ctx, mask(DISC, TL, 0), 0, X, Y, topC);
        if (TR > 0) quadrant(ctx, mask(DISC, TR, 0), 1, X + W - TR, Y, topC);
        if (BR > 0) quadrant(ctx, mask(DISC, BR, 0), 2, X + W - BR, Y + H - BR, botC);
        if (BL > 0) quadrant(ctx, mask(DISC, BL, 0), 3, X, Y + H - BL, botC);
        // top band (between / below the top corners)
        if (mt > 0) {
            ctx.fill(X + TL, Y, X + W - TR, Y + mt, topC);
            if (TL < mt) ctx.fill(X, Y + TL, X + TL, Y + mt, topC);
            if (TR < mt) ctx.fill(X + W - TR, Y + TR, X + W, Y + mt, topC);
        }
        // middle
        if (H - mb > mt) {
            if (grad) ctx.fillGradient(X, Y + mt, X + W, Y + H - mb, ColorUtil.blend(top, bottom, mt / (float) H),
                    ColorUtil.blend(top, bottom, (H - mb) / (float) H));
            else ctx.fill(X, Y + mt, X + W, Y + H - mb, top);
        }
        // bottom band
        if (mb > 0) {
            ctx.fill(X + BL, Y + H - mb, X + W - BR, Y + H, botC);
            if (BL < mb) ctx.fill(X, Y + H - mb, X + BL, Y + H - BL, botC);
            if (BR < mb) ctx.fill(X + W - BR, Y + H - mb, X + W, Y + H - BR, botC);
        }
        ctx.getMatrices().popMatrix();
    }

    private static int clampR(double r, int max) { return (int) Math.max(0, Math.min(Math.round(r), max)); }

    // ------------------------------------------------------------------ outline

    /** Rounded outline (thickness in GUI units, 0.5 = one pixel at scale 2). */
    public static void roundOutline(DrawContext ctx, float x, float y, float w, float h, float r, float thickness, int color) {
        if (w <= 0 || h <= 0 || (color >>> 24) == 0) return;
        double s = scale();
        int X = (int) Math.round(x * s), Y = (int) Math.round(y * s);
        int W = (int) Math.round((x + w) * s) - X, H = (int) Math.round((y + h) * s) - Y;
        int T = Math.max(1, (int) Math.round(thickness * s));
        int R = clampR(r * s, Math.min(W, H) / 2);
        begin(ctx, s);
        if (R > 0) {
            Mask m = mask(RING, R, Math.min(T, R));
            quadrant(ctx, m, 0, X, Y, color);
            quadrant(ctx, m, 1, X + W - R, Y, color);
            quadrant(ctx, m, 2, X + W - R, Y + H - R, color);
            quadrant(ctx, m, 3, X, Y + H - R, color);
        }
        ctx.fill(X + R, Y, X + W - R, Y + T, color);             // top
        ctx.fill(X + R, Y + H - T, X + W - R, Y + H, color);     // bottom
        ctx.fill(X, Y + R, X + T, Y + H - R, color);             // left
        ctx.fill(X + W - T, Y + R, X + W, Y + H - R, color);     // right
        ctx.getMatrices().popMatrix();
    }

    // ------------------------------------------------------------------ soft shapes

    /** Soft drop shadow (9-slice of one blurred mask). size = blur in GUI units. */
    public static void shadow(DrawContext ctx, float x, float y, float w, float h, float r, int size, int alpha) {
        soft(ctx, x, y + 1.5f, w, h, r, size, ColorUtil.withAlpha(0, Math.min(255, (int) (alpha * 0.75f))));
    }

    /** Colored glow around a shape. */
    public static void glow(DrawContext ctx, float x, float y, float w, float h, float r, int color, int size) {
        soft(ctx, x, y, w, h, r, size, ColorUtil.withAlpha(color, (int) ((color >>> 24) * 0.55f)));
    }

    private static void soft(DrawContext ctx, float x, float y, float w, float h, float r, float blur, int color) {
        if ((color >>> 24) == 0 || w <= 0 || h <= 0) return;
        double s = scale();
        int B = Math.max(1, (int) Math.round(blur * s));
        int X = (int) Math.round(x * s) - B, Y = (int) Math.round(y * s) - B;
        int W = (int) Math.round((x + w) * s) - (int) Math.round(x * s) + 2 * B;
        int H = (int) Math.round((y + h) * s) - (int) Math.round(y * s) + 2 * B;
        int R = clampR(r * s, Math.min(W - 2 * B, H - 2 * B) / 2);
        Mask m = mask(SOFT, R, B);
        int q = m.q();
        if (W < 2 * q || H < 2 * q) return;
        begin(ctx, s);
        quadrant(ctx, m, 0, X, Y, color);
        quadrant(ctx, m, 1, X + W - q, Y, color);
        quadrant(ctx, m, 2, X + W - q, Y + H - q, color);
        quadrant(ctx, m, 3, X, Y + H - q, color);
        strip(ctx, m, true, true, X + q, Y, W - 2 * q, color);           // top edge
        strip(ctx, m, false, true, X + q, Y + H - q, W - 2 * q, color);  // bottom edge
        strip(ctx, m, true, false, X, Y + q, H - 2 * q, color);          // left edge
        strip(ctx, m, false, false, X + W - q, Y + q, H - 2 * q, color); // right edge
        ctx.fill(X + q, Y + q, X + W - q, Y + H - q, color);             // center
        ctx.getMatrices().popMatrix();
    }

    /** Filled anti-aliased circle (center + radius in GUI units). */
    public static void circle(DrawContext ctx, float cx, float cy, float radius, int color) {
        if (radius <= 0) return;
        roundRect(ctx, cx - radius, cy - radius, radius * 2, radius * 2, radius, color);
    }

    // ------------------------------------------------------------------ lines

    /** 2D line as a rotated quad (screen space). */
    public static void line(DrawContext ctx, float x1, float y1, float x2, float y2, float thickness, int color) {
        float dx = x2 - x1, dy = y2 - y1;
        float len = (float) Math.sqrt(dx * dx + dy * dy);
        if (len < 0.01f) return;
        Matrix3x2fStack m = ctx.getMatrices();
        m.pushMatrix();
        m.translate(x1, y1);
        m.rotate((float) Math.atan2(dy, dx));
        m.translate(0, -thickness / 2f);
        m.scale(len, thickness);
        ctx.fill(0, 0, 1, 1, color);
        m.popMatrix();
    }

    /** Horizontal accent "light strip" following the theme gradient, fading out at both ends. */
    public static void accentLine(DrawContext ctx, float x, float y, float w, float h, int alpha) {
        int segs = Math.max(2, Math.min(24, (int) (w / 8)));
        double s = scale();
        begin(ctx, s);
        int Y = (int) Math.round(y * s), Y2 = Math.max(Y + 1, (int) Math.round((y + h) * s));
        for (int i = 0; i < segs; i++) {
            int x1 = (int) Math.round((x + w * i / segs) * s), x2 = (int) Math.round((x + w * (i + 1) / segs) * s);
            float t = (i + 0.5f) / segs;
            float edge = Math.min(1f, Math.min(t, 1 - t) * 5f);
            ctx.fill(x1, Y, x2, Y2, Theme.accent((int) (x + w * t), (int) (alpha * edge)));
        }
        ctx.getMatrices().popMatrix();
    }

    // ------------------------------------------------------------------ shared HUD box

    /**
     * The one box every HUD element uses, so they all match the ClickGUI: glass (rounded, shadow, light strip,
     * edge) or flat (dark rect + accent line) depending on the theme style and the "Glass HUD" setting.
     */
    public static void hudBox(DrawContext ctx, float x, float y, float w, float h) {
        dev.nyx.gui.hud.HudElement.report(x, y, w, h);
        if (Theme.glass() && Theme.gui().glassHud.isOn()) {
            float r = Math.min(Math.max(3, Theme.radius()), Math.min(w, h) / 2);
            if (Theme.gui().shadows.isOn()) shadow(ctx, x, y, w, h, r, 5, 110);
            roundRectGradient(ctx, x, y, w, h, r, Theme.glassTop() | 0xB0000000, Theme.glassBottom() | 0xC8000000);
            accentLine(ctx, x + r * 0.6f, y, w - r * 1.2f, 1, 220);
            roundOutline(ctx, x, y, w, h, r, 0.5f, Theme.glassBorder());
        } else {
            ctx.fill((int) x, (int) y, (int) (x + w), (int) (y + h), 0xA0101014);
            ctx.fill((int) x, (int) y, (int) (x + w), (int) y + 1, Theme.accent());
        }
    }

    /** Rounded progress bar (track + fill) used by HUDs. */
    public static void bar(DrawContext ctx, float x, float y, float w, float h, float pct, int color) {
        pct = Math.max(0, Math.min(1, pct));
        if (Theme.glass() && Theme.gui().glassHud.isOn()) {
            roundRect(ctx, x, y, w, h, h / 2, 0x30FFFFFF);
            if (pct > 0) roundRect(ctx, x, y, Math.max(h, w * pct), h, h / 2, color);
        } else {
            ctx.fill((int) x, (int) y, (int) (x + w), (int) (y + h), Theme.TRACK);
            ctx.fill((int) x, (int) y, (int) (x + w * pct), (int) (y + h), color);
        }
    }

    /** Drops cached masks (e.g. after a resource reload); they are rebuilt on demand. */
    public static void clearCache() {
        for (Mask m : masks.values()) if (m.id() != null) mc.getTextureManager().destroyTexture(m.id());
        masks.clear();
    }
}
