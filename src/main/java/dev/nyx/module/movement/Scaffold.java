package dev.nyx.module.movement;

import dev.nyx.module.Category;
import dev.nyx.module.Module;
import dev.nyx.setting.BooleanSetting;
import dev.nyx.setting.NumberSetting;
import dev.nyx.util.PlaceUtil;
import net.minecraft.block.BlockEntityProvider;
import net.minecraft.block.FallingBlock;
import net.minecraft.item.BlockItem;
import net.minecraft.util.Hand;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.math.Vec3d;

/** Places blocks under you as you walk; Tower lets you build straight up by holding jump. */
public class Scaffold extends Module {
    private final BooleanSetting tower = add(new BooleanSetting("Tower", "Hold jump to pillar up", true));
    private final NumberSetting extend = add(new NumberSetting("Extend", "Place ahead in your walking direction", 0, 0, 3, 1));
    private final BooleanSetting switchBack = add(new BooleanSetting("Switch Back", "", true));
    private final BooleanSetting safeWalk = add(new BooleanSetting("Safe Walk", "Don't walk off edges while nothing is placed", true));

    public Scaffold() {
        super("Scaffold", "Places blocks under your feet", Category.MOVEMENT);
    }

    public boolean safeWalkActive() { return isEnabled() && safeWalk.isOn(); }

    @Override
    public void onTick() {
        var p = mc.player;
        int slot = findSlot();
        if (slot == -1) return;
        var inv = p.getInventory();
        int prev = inv.getSelectedSlot();

        BlockPos below = BlockPos.ofFloored(p.getX(), p.getY() - 0.5, p.getZ());
        boolean placed = tryPlace(below, slot);

        Vec3d v = p.getVelocity();
        double len = Math.sqrt(v.x * v.x + v.z * v.z);
        if (extend.getInt() > 0 && len > 0.05) {
            for (int i = 1; i <= extend.getInt(); i++) {
                BlockPos ahead = BlockPos.ofFloored(p.getX() + v.x / len * i, p.getY() - 0.5, p.getZ() + v.z / len * i);
                placed |= tryPlace(ahead, slot);
            }
        }
        if (placed && tower.isOn() && mc.options.jumpKey.isPressed() && !dev.nyx.util.MoveUtil.anyMoveKey()) {
            p.setVelocity(0, 0.42, 0);
        }
        if (switchBack.isOn()) inv.setSelectedSlot(prev);
    }

    private boolean tryPlace(BlockPos pos, int slot) {
        var item = (BlockItem) mc.player.getInventory().getStack(slot).getItem();
        if (!PlaceUtil.canPlace(pos, item.getBlock().getDefaultState())) return false;
        mc.player.getInventory().setSelectedSlot(slot);
        return PlaceUtil.place(pos, Hand.MAIN_HAND, true);
    }

    /** Held block first, then any full, non-falling block without a block entity. */
    private int findSlot() {
        var inv = mc.player.getInventory();
        int sel = inv.getSelectedSlot();
        if (good(sel)) return sel;
        for (int i = 0; i < 9; i++) if (good(i)) return i;
        return -1;
    }

    private boolean good(int i) {
        var s = mc.player.getInventory().getStack(i);
        if (!(s.getItem() instanceof BlockItem bi)) return false;
        var b = bi.getBlock();
        if (b instanceof FallingBlock || b instanceof BlockEntityProvider) return false;
        return b.getDefaultState().isFullCube(mc.world, BlockPos.ORIGIN);
    }
}
