package dev.nyx.util;

import net.minecraft.client.MinecraftClient;
import net.minecraft.client.gui.DrawContext;
import net.minecraft.world.World;

/**
 * Shared look for chunk overlays (NewChunks, ActivityFinder...): a thin filled slab with a soft glow
 * outline. Edges shared with a neighbour of the same group are skipped, so groups of chunks read as
 * one clean area instead of a grid.
 */
public final class ChunkDraw {
    private static final MinecraftClient mc = MinecraftClient.getInstance();

    private ChunkDraw() {}

    /** Fixed "ground level" per dimension, so chunk squares never follow your height. */
    public static double groundY() {
        if (mc.world == null) return 63;
        if (mc.world.getRegistryKey() == World.NETHER) return 31.05;  // lava sea level
        if (mc.world.getRegistryKey() == World.END) return 60.05;     // main island surface
        return mc.world.getSeaLevel() + 0.05;                         // 63 in the overworld
    }

    /** 1 near, fading to 0.25 at maxChunks away. */
    public static float fade(int cx, int cz, int maxChunks) {
        if (mc.player == null) return 1;
        double dx = cx - mc.player.getChunkPos().x, dz = cz - mc.player.getChunkPos().z;
        double d = Math.sqrt(dx * dx + dz * dz);
        return (float) Math.max(0.25, 1 - d / (maxChunks + 1.0));
    }

    /**
     * One chunk square at height y.
     * @param edges bit mask of edges to draw: 1 = north (-Z), 2 = east (+X), 4 = south (+Z), 8 = west (-X)
     */
    public static void square(DrawContext ctx, int cx, int cz, double y, int color, int fillAlpha, boolean fill, boolean outline,
                              int edges, float alphaMul) {
        double x0 = cx << 4, z0 = cz << 4, x1 = x0 + 16, z1 = z0 + 16;
        if (fill && fillAlpha > 0)
            Projection.boxFill(ctx, x0, y, z0, x1, y + 0.04, z1, ColorUtil.withAlpha(color, (int) (fillAlpha * alphaMul)));
        if (!outline || edges == 0) return;
        int glow = ColorUtil.withAlpha(color, (int) (55 * alphaMul));
        int core = ColorUtil.withAlpha(ColorUtil.blend(color, 0xFFFFFFFF, 0.15f), (int) (235 * alphaMul));
        double yy = y + 0.05;
        if ((edges & 1) != 0) edge(ctx, x0, yy, z0, x1, yy, z0, glow, core);
        if ((edges & 2) != 0) edge(ctx, x1, yy, z0, x1, yy, z1, glow, core);
        if ((edges & 4) != 0) edge(ctx, x1, yy, z1, x0, yy, z1, glow, core);
        if ((edges & 8) != 0) edge(ctx, x0, yy, z1, x0, yy, z0, glow, core);
    }

    private static void edge(DrawContext ctx, double ax, double ay, double az, double bx, double by, double bz, int glow, int core) {
        Projection.line3D(ctx, ax, ay, az, bx, by, bz, 4.5f, glow);   // soft glow
        Projection.line3D(ctx, ax, ay, az, bx, by, bz, 1.4f, core);   // bright core
    }

    /** Filled + glowing box (finder hits, stashes...). */
    public static void glowBox(DrawContext ctx, double x0, double y0, double z0, double x1, double y1, double z1, int color, int fillAlpha) {
        if (fillAlpha > 0) Projection.boxFill(ctx, x0, y0, z0, x1, y1, z1, ColorUtil.withAlpha(color, fillAlpha));
        Projection.box3D(ctx, x0, y0, z0, x1, y1, z1, 4.5f, ColorUtil.withAlpha(color, 50));
        Projection.box3D(ctx, x0, y0, z0, x1, y1, z1, 1.4f, ColorUtil.withAlpha(ColorUtil.blend(color, 0xFFFFFFFF, 0.15f), 235));
    }
}
