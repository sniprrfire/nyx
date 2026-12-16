package dev.nyx.module.render;

import dev.nyx.gui.Theme;
import dev.nyx.module.Category;
import dev.nyx.module.Module;
import dev.nyx.setting.BooleanSetting;
import dev.nyx.setting.NumberSetting;
import dev.nyx.util.ColorUtil;
import dev.nyx.util.Projection;
import net.minecraft.client.gui.DrawContext;

/** Lines along the edges of the chunk you're in (and corner posts of the neighbours). */
public class ChunkBorders extends Module {
    private final NumberSetting height = add(new NumberSetting("Height", "Blocks above/below you", 24, 4, 64, 2));
    private final NumberSetting gridStep = add(new NumberSetting("Grid", "Horizontal line spacing", 4, 1, 16, 1));
    private final BooleanSetting neighbours = add(new BooleanSetting("Neighbours", "Corner posts of the 8 chunks around", true));

    public ChunkBorders() {
        super("ChunkBorders", "Shows chunk edges", Category.RENDER);
    }

    @Override public boolean rendersWorld() { return true; }

    @Override
    public void onWorldOverlay(DrawContext ctx, float td, int sw, int sh) {
        int cx = mc.player.getChunkPos().x << 4, cz = mc.player.getChunkPos().z << 4;
        double y0 = Math.floor(mc.player.getY()) - height.get(), y1 = Math.floor(mc.player.getY()) + height.get();
        int c = Theme.accent(), dim = ColorUtil.withAlpha(c, 90);
        for (int dx = 0; dx <= 16; dx += 16)
            for (int dz = 0; dz <= 16; dz += 16)
                Projection.line3D(ctx, cx + dx, y0, cz + dz, cx + dx, y1, cz + dz, 2f, c);
        for (double y = Math.ceil(y0 / gridStep.get()) * gridStep.get(); y <= y1; y += gridStep.get()) {
            Projection.line3D(ctx, cx, y, cz, cx + 16, y, cz, 1f, dim);
            Projection.line3D(ctx, cx, y, cz + 16, cx + 16, y, cz + 16, 1f, dim);
            Projection.line3D(ctx, cx, y, cz, cx, y, cz + 16, 1f, dim);
            Projection.line3D(ctx, cx + 16, y, cz, cx + 16, y, cz + 16, 1f, dim);
        }
        if (neighbours.isOn())
            for (int dx = -16; dx <= 32; dx += 16)
                for (int dz = -16; dz <= 32; dz += 16) {
                    if (dx >= 0 && dx <= 16 && dz >= 0 && dz <= 16) continue;
                    Projection.line3D(ctx, cx + dx, y0, cz + dz, cx + dx, y1, cz + dz, 1f, ColorUtil.withAlpha(0xFFFFFFFF, 70));
                }
    }
}
