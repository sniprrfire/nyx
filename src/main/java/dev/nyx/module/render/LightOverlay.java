package dev.nyx.module.render;

import dev.nyx.module.Category;
import dev.nyx.module.Module;
import dev.nyx.setting.BooleanSetting;
import dev.nyx.setting.NumberSetting;
import dev.nyx.util.Projection;
import net.minecraft.client.gui.DrawContext;
import net.minecraft.util.math.BlockPos;
import net.minecraft.world.LightType;

import java.util.ArrayList;
import java.util.List;

/**
 * Marks blocks where hostile mobs can spawn (block light 0 since 1.18): red X = spawnable at any time,
 * yellow X = only spawnable at night (lit by the sky during the day). Handy for lighting up bases and farms.
 */
public class LightOverlay extends Module {
    private final NumberSetting range = add(new NumberSetting("Range", "Horizontal radius", 12, 4, 32, 1));
    private final NumberSetting vRange = add(new NumberSetting("Vertical", "Blocks up/down", 6, 2, 16, 1));
    private final BooleanSetting nightOnly = add(new BooleanSetting("Show Night Spots", "Also mark spots lit only by daylight (yellow)", true));

    private final List<long[]> marks = new ArrayList<>(); // {packed pos, red?1:0}
    private int timer;

    public LightOverlay() {
        super("LightOverlay", "Shows where mobs can spawn", Category.RENDER);
    }

    @Override public boolean rendersWorld() { return true; }

    @Override
    public void onTick() {
        if (--timer > 0) return;
        timer = 10;
        marks.clear();
        BlockPos c = mc.player.getBlockPos();
        int r = range.getInt(), v = vRange.getInt();
        BlockPos.Mutable p = new BlockPos.Mutable(), below = new BlockPos.Mutable();
        for (int x = -r; x <= r; x++)
            for (int z = -r; z <= r; z++)
                for (int y = -v; y <= v; y++) {
                    p.set(c.getX() + x, c.getY() + y, c.getZ() + z);
                    below.set(p.getX(), p.getY() - 1, p.getZ());
                    var state = mc.world.getBlockState(p);
                    if (!state.getCollisionShape(mc.world, p).isEmpty() || !state.getFluidState().isEmpty()) continue;
                    var bs = mc.world.getBlockState(below);
                    if (!bs.isSideSolidFullSquare(mc.world, below, net.minecraft.util.math.Direction.UP)) continue;
                    if (mc.world.getLightLevel(LightType.BLOCK, p) > 0) continue;
                    boolean sky = mc.world.getLightLevel(LightType.SKY, p) > 7;
                    if (sky && !nightOnly.isOn()) continue;
                    marks.add(new long[]{p.asLong(), sky ? 0 : 1});
                }
    }

    @Override
    public void onWorldOverlay(DrawContext ctx, float td, int sw, int sh) {
        for (long[] m : marks) {
            BlockPos p = BlockPos.fromLong(m[0]);
            int c = m[1] == 1 ? 0xFFFF4040 : 0xFFFFD040;
            double y = p.getY() + 0.02, x = p.getX(), z = p.getZ();
            Projection.line3D(ctx, x + 0.2, y, z + 0.2, x + 0.8, y, z + 0.8, 1.5f, c);
            Projection.line3D(ctx, x + 0.8, y, z + 0.2, x + 0.2, y, z + 0.8, 1.5f, c);
        }
    }

    @Override protected void onDisable() { marks.clear(); }
}
