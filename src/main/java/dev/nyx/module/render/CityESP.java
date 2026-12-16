package dev.nyx.module.render;

import dev.nyx.module.Category;
import dev.nyx.module.Module;
import dev.nyx.setting.ColorSetting;
import dev.nyx.setting.NumberSetting;
import dev.nyx.util.Projection;
import dev.nyx.util.TargetUtil;
import net.minecraft.block.Blocks;
import net.minecraft.client.gui.DrawContext;
import net.minecraft.entity.player.PlayerEntity;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.math.Direction;

import java.util.ArrayList;
import java.util.List;

/** Marks the surround blocks of nearby enemies that you can mine to get a crystal next to them ("city" them). */
public class CityESP extends Module {
    private final NumberSetting range = add(new NumberSetting("Range", "Enemy distance", 10, 3, 24, 1));
    private final ColorSetting color = add(new ColorSetting("Color", "", 0xFFFF5070));

    private List<BlockPos> marks = new ArrayList<>();

    public CityESP() {
        super("CityESP", "Shows minable surround blocks of enemies", Category.RENDER);
    }

    @Override public boolean rendersWorld() { return true; }
    @Override public String getSuffix() { return String.valueOf(marks.size()); }

    @Override
    public void onTick() {
        List<BlockPos> out = new ArrayList<>();
        double r2 = range.get() * range.get();
        for (PlayerEntity p : mc.world.getPlayers()) {
            if (!TargetUtil.isTarget(p, true, false, false) || p.squaredDistanceTo(mc.player) > r2) continue;
            BlockPos f = p.getBlockPos();
            for (Direction d : Direction.Type.HORIZONTAL) {
                BlockPos b = f.offset(d);
                var st = mc.world.getBlockState(b);
                if (!st.isOf(Blocks.OBSIDIAN) && !st.isOf(Blocks.CRYING_OBSIDIAN) && !st.isOf(Blocks.ENDER_CHEST)) continue;
                // after mining, a crystal must fit: the block behind/below must hold one
                BlockPos below = b.down();
                var bs = mc.world.getBlockState(below);
                if (bs.isOf(Blocks.OBSIDIAN) || bs.isOf(Blocks.BEDROCK) || mc.world.getBlockState(b.offset(d)).isAir()) out.add(b);
            }
        }
        marks = out;
    }

    @Override
    public void onWorldOverlay(DrawContext ctx, float td, int sw, int sh) {
        int c = color.get();
        for (BlockPos b : marks) Projection.box3D(ctx, b.getX(), b.getY(), b.getZ(), b.getX() + 1, b.getY() + 1, b.getZ() + 1, 1.5f, c);
    }

    @Override protected void onDisable() { marks = new ArrayList<>(); }
}
