package dev.nyx.module.combat;

import dev.nyx.module.Category;
import dev.nyx.module.Module;
import dev.nyx.setting.BooleanSetting;
import dev.nyx.setting.NumberSetting;
import dev.nyx.util.ChatUtil;
import dev.nyx.util.PlaceUtil;
import net.minecraft.item.Items;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.math.Direction;

import java.util.ArrayList;
import java.util.List;

/** Encases your upper body in obsidian (head ring + roof). Combine with Surround for a full box. */
public class SelfTrap extends Module {
    private final BooleanSetting roof = add(new BooleanSetting("Roof", "Block above your head", true));
    private final BooleanSetting feet = add(new BooleanSetting("Feet", "Also place the ring at your feet", false));
    private final NumberSetting perTick = add(new NumberSetting("Blocks/Tick", "", 2, 1, 6, 1));
    private final BooleanSetting toggle = add(new BooleanSetting("Auto Disable", "Turn off once everything is placed", true));

    public SelfTrap() {
        super("SelfTrap", "Traps yourself in obsidian", Category.COMBAT);
    }

    @Override
    public void onTick() {
        BlockPos f = mc.player.getBlockPos();
        List<BlockPos> todo = new ArrayList<>(9);
        for (Direction d : Direction.Type.HORIZONTAL) if (feet.isOn()) todo.add(f.offset(d));
        for (Direction d : Direction.Type.HORIZONTAL) todo.add(f.up().offset(d));
        if (roof.isOn()) todo.add(f.up(2));

        int slot = PlaceUtil.findBlock(Items.OBSIDIAN, Items.CRYING_OBSIDIAN);
        if (slot == -1) { ChatUtil.info("§cSelfTrap: no obsidian in hotbar"); setEnabled(false); return; }
        int placed = PlaceUtil.placeBatch(todo, slot, perTick.getInt(), true);
        if (placed == 0 && toggle.isOn() && done(todo)) setEnabled(false);
    }

    private boolean done(List<BlockPos> list) {
        for (BlockPos p : list) if (mc.world.getBlockState(p).isReplaceable()) return false;
        return true;
    }
}
