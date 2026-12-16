package dev.nyx.particle;

import dev.nyx.util.ColorUtil;
import dev.nyx.util.Projection;
import net.minecraft.client.gui.DrawContext;
import org.joml.Matrix3x2fStack;

import java.util.List;

/**
 * Draws Nyx particles as pixel-art sprites on the overlay layer. Shapes are built from filled rects on a
 * 16×16 grid (-8..8) that is scaled to the particle's perspective size, so they look the same at any distance.
 */
public final class ParticleRenderer {
    private ParticleRenderer() {}

    /** Heart rows: y, x0, x1 (grid units). */
    private static final int[][] HEART = {
            {-5, -5, -1}, {-5, 1, 5}, {-4, -6, 6}, {-3, -6, 6}, {-2, -6, 6}, {-1, -5, 5},
            {0, -4, 4}, {1, -3, 3}, {2, -2, 2}, {3, -1, 1}};

    /** Crescent rows (y, x0, x1): disc r=6 minus a disc r=5 shifted up-right. Built once. */
    private static final int[][] MOON;
    static {
        java.util.List<int[]> runs = new java.util.ArrayList<>();
        for (int y = -7; y < 7; y++) {
            int start = Integer.MIN_VALUE;
            for (int x = -7; x <= 7; x++) {
                double cx = x + 0.5, cy = y + 0.5;
                boolean on = x < 7 && cx * cx + cy * cy <= 36 && (cx - 3) * (cx - 3) + (cy + 1.5) * (cy + 1.5) > 25;
                if (on && start == Integer.MIN_VALUE) start = x;
                if (!on && start != Integer.MIN_VALUE) { runs.add(new int[]{y, start, x}); start = Integer.MIN_VALUE; }
            }
        }
        MOON = runs.toArray(new int[0][]);
    }

    public static void render(DrawContext ctx, float td) {
        List<Particle> list = NyxParticles.live();
        if (list.isEmpty() || !Projection.isValid()) return;
        int sw = Projection.screenW(), sh = Projection.screenH();
        double time = System.currentTimeMillis() / 1000.0;
        Matrix3x2fStack m = ctx.getMatrices();

        for (int i = 0, n = list.size(); i < n; i++) {
            Particle p = list.get(i);
            double x = p.px + (p.x - p.px) * td, y = p.py + (p.y - p.py) * td, z = p.pz + (p.z - p.pz) * td;
            if (!Projection.project(x, y, z)) continue;
            float t = p.progress(td);
            double px = p.size * Projection.scale;
            if (p.shrink) px *= 1 - t * t * 0.8;
            if (px < 0.4) continue;
            if (px > 96) px = 96;
            double sx = Projection.sx, sy = Projection.sy;
            if (sx < -px * 2 || sy < -px * 2 || sx > sw + px * 2 || sy > sh + px * 2) continue;

            float alpha = 1f - t * t;                       // fade out
            if (p.fadeIn) alpha *= Math.min(1f, t * 6f);    // and in
            if (p.twinkle) alpha *= (float) (0.55 + 0.45 * Math.sin(time * 6 + p.hueOffset * 40));
            if (alpha <= 0.02f) continue;

            int base = p.rainbow ? ColorUtil.hsb((float) (time * 0.25 + p.hueOffset + t * 0.3), 0.7f, 1f, 255)
                    : ColorUtil.blend(p.colorStart, p.colorEnd, t);
            int a = (int) (alpha * ((base >>> 24) & 0xFF));
            int col = ColorUtil.withAlpha(base, a);

            float rot = p.rot + p.spin * td;
            if (p.shape == Shape.SPARK) {
                // point the streak along the screen-space velocity
                double ox = sx, oy = sy;
                if (Projection.project(x + p.vx, y + p.vy, z + p.vz)) rot = (float) Math.toDegrees(Math.atan2(Projection.sy - oy, Projection.sx - ox));
                sx = ox; sy = oy;
            }

            float u = (float) (px / 16.0); // one grid unit in pixels
            m.pushMatrix();
            m.translate((float) sx, (float) sy);
            m.rotate((float) Math.toRadians(rot));
            m.scale(u, u);
            if (p.glow) glow(ctx, ColorUtil.withAlpha(base, (int) (a * 0.22f)), p.shape);
            draw(ctx, p.shape, col, m);
            m.popMatrix();
        }
    }

    private static void glow(DrawContext ctx, int c, Shape s) {
        if (s == Shape.SPARK) { ctx.fill(-11, -3, 11, 3, c); return; }
        ctx.fill(-10, -7, 10, 7, c);
        ctx.fill(-7, -10, 7, 10, c);
    }

    private static void draw(DrawContext ctx, Shape s, int c, Matrix3x2fStack m) {
        int core = ColorUtil.blend(c, ColorUtil.withAlpha(0xFFFFFF, c >>> 24), 0.55f); // bright center
        switch (s) {
            case DOT -> {
                ctx.fill(-3, -5, 3, 5, c);
                ctx.fill(-5, -3, 5, 3, c);
                ctx.fill(-4, -4, 4, 4, c);
                ctx.fill(-2, -2, 2, 2, core);
            }
            case STAR -> {
                ctx.fill(-1, -8, 1, 8, c);
                ctx.fill(-8, -1, 8, 1, c);
                ctx.fill(-2, -4, 2, 4, c);
                ctx.fill(-4, -2, 4, 2, c);
                ctx.fill(-1, -1, 1, 1, core);
            }
            case SPARK -> {
                ctx.fill(-8, -1, 8, 1, c);
                ctx.fill(-4, -2, 6, 2, c);
                ctx.fill(2, -1, 7, 1, core);
            }
            case HEART -> {
                for (int[] row : HEART) ctx.fill(row[1], row[0], row[2], row[0] + 1, c);
                ctx.fill(-4, -4, -2, -2, core); // shine
            }
            case SNOWFLAKE -> {
                for (int k = 0; k < 3; k++) {
                    ctx.fill(-7, -1, 7, 1, c);
                    ctx.fill(-6, -3, -5, 3, c);   // little branches at both ends
                    ctx.fill(5, -3, 6, 3, c);
                    m.rotate((float) Math.toRadians(60));
                }
                ctx.fill(-2, -2, 2, 2, core);
            }
            case RING -> {
                ctx.fill(-3, -7, 3, -5, c); ctx.fill(-3, 5, 3, 7, c);
                ctx.fill(-7, -3, -5, 3, c); ctx.fill(5, -3, 7, 3, c);
                ctx.fill(-5, -5, -3, -3, c); ctx.fill(3, -5, 5, -3, c);
                ctx.fill(-5, 3, -3, 5, c); ctx.fill(3, 3, 5, 5, c);
            }
            case DIAMOND -> {
                m.rotate((float) Math.toRadians(45));
                ctx.fill(-4, -4, 4, 4, c);
                ctx.fill(-2, -2, 2, 2, core);
            }
            case CROSS -> {
                ctx.fill(-2, -7, 2, 7, c);
                ctx.fill(-7, -2, 7, 2, c);
                ctx.fill(-1, -1, 1, 1, core);
            }
            case MOON -> { for (int[] run : MOON) ctx.fill(run[1], run[0], run[2], run[0] + 1, c); }
        }
    }
}
