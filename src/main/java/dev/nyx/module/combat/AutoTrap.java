package dev.nyx.module.combat;

import dev.nyx.module.Category;
import dev.nyx.module.Module;
import dev.nyx.setting.BooleanSetting;
import dev.nyx.setting.NumberSetting;
import dev.nyx.util.PlaceUtil;
import dev.nyx.util.TargetUtil;
import net.minecraft.entity.player.PlayerEntity;
import net.minecraft.item.Items;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.math.Direction;

import java.util.ArrayList;
import java.util.List;

/** Traps the closest enemy player in obsidian (head ring + roof, optionally the feet ring). */
public class AutoTrap extends Module {
    private final NumberSetting range = add(new NumberSetting("Range", "Max target distance", 4.5, 2, 6, 0.5));
    private final BooleanSetting feet = add(new BooleanSetting("Full", "Also place around their feet", true));
    private final BooleanSetting roof = add(new BooleanSetting("Roof", "Block above their head", true));
    private final NumberSetting perTick = add(new NumberSetting("Blocks/Tick", "", 2, 1, 6, 1));

    private String targetName;

    public AutoTrap() {
        super("AutoTrap", "Traps the nearest enemy in obsidian", Category.COMBAT);
    }

    @Override public String getSuffix() { return targetName; }

    @Override
    public void onTick() {
        PlayerEntity t = null;
        double best = range.get() * range.get();
        for (PlayerEntity p : mc.world.getPlayers()) {
            if (!TargetUtil.isTarget(p, true, false, false)) continue;
            double d = p.squaredDistanceTo(mc.player);
            if (d <= best) { best = d; t = p; }
        }
        targetName = t == null ? null : t.getGameProfile().name();
        if (t == null) return;

        int slot = PlaceUtil.findBlock(Items.OBSIDIAN, Items.CRYING_OBSIDIAN);
        if (slot == -1) return;
        BlockPos f = t.getBlockPos();
        List<BlockPos> todo = new ArrayList<>(9);
        if (feet.isOn()) for (Direction d : Direction.Type.HORIZONTAL) todo.add(f.offset(d));
        for (Direction d : Direction.Type.HORIZONTAL) todo.add(f.up().offset(d));
        if (roof.isOn()) todo.add(f.up(2));
        double reach2 = 5.0 * 5.0;
        todo.removeIf(p -> p.toCenterPos().squaredDistanceTo(mc.player.getEyePos()) > reach2);
        PlaceUtil.placeBatch(todo, slot, perTick.getInt(), true);
    }

    @Override protected void onDisable() { targetName = null; }
}
