package dev.nyx.module.world;

import dev.nyx.module.Category;
import dev.nyx.module.Module;
import dev.nyx.setting.BooleanSetting;
import dev.nyx.setting.NumberSetting;
import dev.nyx.util.TargetUtil;
import net.minecraft.block.BlockState;
import net.minecraft.block.Blocks;
import net.minecraft.block.CropBlock;
import net.minecraft.block.NetherWartBlock;
import net.minecraft.item.Item;
import net.minecraft.item.Items;
import net.minecraft.util.Hand;
import net.minecraft.util.hit.BlockHitResult;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.math.Direction;
import net.minecraft.util.math.Vec3d;

/** Harvests fully grown crops around you and replants them with seeds from your hotbar. */
public class AutoFarm extends Module {
    private final NumberSetting range = add(new NumberSetting("Range", "", 4, 1, 6, 0.5));
    private final BooleanSetting replant = add(new BooleanSetting("Replant", "", true));
    private final NumberSetting perTick = add(new NumberSetting("Actions/Tick", "", 2, 1, 8, 1));

    public AutoFarm() {
        super("AutoFarm", "Harvests and replants crops", Category.WORLD);
    }

    @Override
    public void onTick() {
        int r = (int) Math.ceil(range.get());
        double r2 = range.get() * range.get();
        var eye = mc.player.getEyePos();
        BlockPos c = mc.player.getBlockPos();
        int budget = perTick.getInt();
        for (int x = -r; x <= r && budget > 0; x++)
            for (int y = -2; y <= 2 && budget > 0; y++)
                for (int z = -r; z <= r && budget > 0; z++) {
                    BlockPos b = c.add(x, y, z);
                    if (b.toCenterPos().squaredDistanceTo(eye) > r2) continue;
                    BlockState st = mc.world.getBlockState(b);
                    if (mature(st)) {
                        mc.interactionManager.attackBlock(b, Direction.UP);
                        mc.player.swingHand(Hand.MAIN_HAND);
                        budget--;
                    } else if (replant.isOn() && st.isAir()) {
                        Item seed = seedFor(mc.world.getBlockState(b.down()));
                        if (seed == null) continue;
                        int slot = TargetUtil.findHotbar(s -> s.isOf(seed));
                        if (slot == -1) continue;
                        int prev = mc.player.getInventory().getSelectedSlot();
                        mc.player.getInventory().setSelectedSlot(slot);
                        BlockPos soil = b.down();
                        mc.interactionManager.interactBlock(mc.player, Hand.MAIN_HAND,
                                new BlockHitResult(Vec3d.ofCenter(soil).add(0, 0.5, 0), Direction.UP, soil, false));
                        mc.player.getInventory().setSelectedSlot(prev);
                        budget--;
                    }
                }
    }

    private static boolean mature(BlockState st) {
        if (st.getBlock() instanceof CropBlock crop) return crop.isMature(st);
        if (st.isOf(Blocks.NETHER_WART)) return st.get(NetherWartBlock.AGE) >= 3;
        return false;
    }

    /** Which seed to plant on this soil (first one found in the hotbar wins for farmland). */
    private Item seedFor(BlockState soil) {
        if (soil.isOf(Blocks.SOUL_SAND)) return Items.NETHER_WART;
        if (!soil.isOf(Blocks.FARMLAND)) return null;
        for (Item it : new Item[]{Items.WHEAT_SEEDS, Items.CARROT, Items.POTATO, Items.BEETROOT_SEEDS})
            if (TargetUtil.findHotbar(s -> s.isOf(it)) != -1) return it;
        return null;
    }
}
