package dev.nyx.module.combat;

import dev.nyx.module.Category;
import dev.nyx.module.Module;
import dev.nyx.setting.BooleanSetting;
import dev.nyx.setting.NumberSetting;
import dev.nyx.util.HoleUtil;
import dev.nyx.util.PlaceUtil;
import dev.nyx.util.TargetUtil;
import net.minecraft.entity.player.PlayerEntity;
import net.minecraft.item.Items;
import net.minecraft.util.math.BlockPos;

import java.util.ArrayList;
import java.util.List;

/** Fills safe holes near enemies so they can't hide in them during crystal PvP. */
public class HoleFiller extends Module {
    private final NumberSetting range = add(new NumberSetting("Range", "Place range around you", 4.5, 2, 6, 0.5));
    private final NumberSetting enemyRange = add(new NumberSetting("Enemy Range", "Only holes this close to an enemy (0 = all)", 3, 0, 8, 0.5));
    private final BooleanSetting webs = add(new BooleanSetting("Use Webs", "Fill with cobwebs instead of obsidian", false));
    private final BooleanSetting notOwn = add(new BooleanSetting("Skip Own Hole", "Never fill the hole you stand in", true));
    private final NumberSetting perTick = add(new NumberSetting("Blocks/Tick", "", 1, 1, 4, 1));

    public HoleFiller() {
        super("HoleFiller", "Fills holes near enemies", Category.COMBAT);
    }

    @Override
    public void onTick() {
        int slot = webs.isOn() ? PlaceUtil.findBlock(Items.COBWEB) : PlaceUtil.findBlock(Items.OBSIDIAN, Items.CRYING_OBSIDIAN);
        if (slot == -1) return;
        List<PlayerEntity> enemies = new ArrayList<>();
        for (PlayerEntity p : mc.world.getPlayers()) if (TargetUtil.isTarget(p, true, false, false)) enemies.add(p);
        if (enemyRange.get() > 0 && enemies.isEmpty()) return;

        int r = (int) Math.ceil(range.get());
        double r2 = range.get() * range.get(), e2 = enemyRange.get() * enemyRange.get();
        BlockPos c = mc.player.getBlockPos();
        List<BlockPos> holes = new ArrayList<>();
        for (int x = -r; x <= r; x++)
            for (int y = -r; y <= r; y++)
                for (int z = -r; z <= r; z++) {
                    BlockPos p = c.add(x, y, z);
                    if (p.toCenterPos().squaredDistanceTo(mc.player.getEyePos()) > r2) continue;
                    if (notOwn.isOn() && p.equals(c)) continue;
                    if (HoleUtil.holeType(p, false) == 0) continue;
                    if (enemyRange.get() > 0) {
                        boolean near = false;
                        for (PlayerEntity en : enemies) if (en.squaredDistanceTo(p.toCenterPos()) <= e2 && !en.getBlockPos().equals(p)) { near = true; break; }
                        if (!near) continue;
                    }
                    holes.add(p);
                }
        PlaceUtil.placeBatch(holes, slot, perTick.getInt(), true);
    }
}
