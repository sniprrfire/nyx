package dev.nyx.module.render;

import dev.nyx.module.Category;
import dev.nyx.module.Module;
import dev.nyx.setting.ColorSetting;
import dev.nyx.setting.NumberSetting;
import dev.nyx.util.Projection;
import net.minecraft.client.gui.DrawContext;
import net.minecraft.util.math.BlockPos;
import net.minecraft.world.World;

import java.util.ArrayList;
import java.util.List;

/** Marks holes in the bedrock floor that lead straight into the void (Overworld / Nether). */
public class VoidESP extends Module {
    private final NumberSetting range = add(new NumberSetting("Range", "Horizontal radius", 24, 4, 64, 4));
    private final ColorSetting color = add(new ColorSetting("Color", "", 0xFFFF3030));

    private List<BlockPos> holes = new ArrayList<>();
    private int timer;

    public VoidESP() {
        super("VoidESP", "Shows holes into the void", Category.RENDER);
    }

    @Override public boolean rendersWorld() { return true; }
    @Override public String getSuffix() { return String.valueOf(holes.size()); }

    @Override
    public void onTick() {
        if (--timer > 0) return;
        timer = 20;
        List<BlockPos> found = new ArrayList<>();
        if (mc.world.getRegistryKey() == World.END) { holes = found; return; } // no bedrock floor there
        int bottom = mc.world.getBottomY(), r = range.getInt();
        BlockPos c = mc.player.getBlockPos();
        if (c.getY() - bottom > 64) { holes = found; return; } // too far up to matter
        BlockPos.Mutable p = new BlockPos.Mutable();
        for (int x = -r; x <= r; x++)
            for (int z = -r; z <= r; z++) {
                p.set(c.getX() + x, bottom, c.getZ() + z);
                if (!mc.world.isChunkLoaded(p.getX() >> 4, p.getZ() >> 4)) continue;
                if (!mc.world.getBlockState(p).getCollisionShape(mc.world, p).isEmpty()) continue;
                found.add(p.toImmutable());
            }
        holes = found;
    }

    @Override
    public void onWorldOverlay(DrawContext ctx, float td, int sw, int sh) {
        int col = color.get();
        for (BlockPos b : holes)
            Projection.box3D(ctx, b.getX(), b.getY(), b.getZ(), b.getX() + 1, b.getY() + 0.1, b.getZ() + 1, 1.5f, col);
    }

    @Override protected void onDisable() { holes = new ArrayList<>(); }
}
