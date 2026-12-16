package dev.nyx.module.world;

import dev.nyx.module.Category;
import dev.nyx.module.Module;
import dev.nyx.setting.ModeSetting;
import dev.nyx.setting.NumberSetting;
import dev.nyx.util.PlaceUtil;
import net.minecraft.fluid.Fluids;
import net.minecraft.item.Items;
import net.minecraft.util.math.BlockPos;

import java.util.ArrayList;
import java.util.List;

/** Fills lava and/or water source blocks around you with cheap blocks (cobble, netherrack, dirt...). */
public class LiquidFiller extends Module {
    private final ModeSetting liquid = add(new ModeSetting("Liquid", "", "Lava", "Lava", "Water", "Both"));
    private final NumberSetting range = add(new NumberSetting("Range", "", 4, 1, 6, 0.5));
    private final NumberSetting perTick = add(new NumberSetting("Blocks/Tick", "", 1, 1, 6, 1));

    public LiquidFiller() {
        super("LiquidFiller", "Fills lava/water sources with blocks", Category.WORLD);
    }

    @Override public String getSuffix() { return liquid.get(); }

    @Override
    public void onTick() {
        int slot = PlaceUtil.findBlock(Items.COBBLESTONE, Items.NETHERRACK, Items.COBBLED_DEEPSLATE, Items.DIRT,
                Items.STONE, Items.ANDESITE, Items.DIORITE, Items.GRANITE, Items.TUFF, Items.BLACKSTONE);
        if (slot == -1) return;
        int r = (int) Math.ceil(range.get());
        double r2 = range.get() * range.get();
        BlockPos c = mc.player.getBlockPos();
        var eye = mc.player.getEyePos();
        List<BlockPos> todo = new ArrayList<>();
        for (int x = -r; x <= r; x++)
            for (int y = -r; y <= r; y++)
                for (int z = -r; z <= r; z++) {
                    BlockPos b = c.add(x, y, z);
                    if (b.toCenterPos().squaredDistanceTo(eye) > r2) continue;
                    var fs = mc.world.getFluidState(b);
                    if (fs.isEmpty() || !fs.isStill()) continue;
                    boolean lava = fs.getFluid() == Fluids.LAVA, water = fs.getFluid() == Fluids.WATER;
                    if (liquid.is("Lava") && !lava || liquid.is("Water") && !water) continue;
                    if (b.equals(c) || b.equals(c.up())) continue; // don't suffocate yourself
                    todo.add(b);
                }
        todo.sort(java.util.Comparator.comparingDouble(b -> b.toCenterPos().squaredDistanceTo(eye)));
        PlaceUtil.placeBatch(todo, slot, perTick.getInt(), true);
    }
}
