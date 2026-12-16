package dev.nyx.module.combat;

import dev.nyx.module.Category;
import dev.nyx.module.Module;
import dev.nyx.setting.BooleanSetting;
import dev.nyx.setting.NumberSetting;
import dev.nyx.util.ChatUtil;
import dev.nyx.util.PlaceUtil;
import net.minecraft.block.Blocks;
import net.minecraft.item.Items;
import net.minecraft.util.Hand;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.math.Direction;

import java.util.ArrayList;
import java.util.List;

/** Surrounds your feet with obsidian (crystal PvP protection). Turns off when you jump or walk away. */
public class Surround extends Module {
    private final NumberSetting perTick = add(new NumberSetting("Blocks/Tick", "Placements per tick", 2, 1, 6, 1));
    private final BooleanSetting center = add(new BooleanSetting("Center", "Snap to the middle of the block first", true));
    private final BooleanSetting floor = add(new BooleanSetting("Floor", "Also place under your feet if missing", false));
    private final BooleanSetting enderChests = add(new BooleanSetting("Ender Chests", "Use ender chests if no obsidian", true));
    private final BooleanSetting disableOnJump = add(new BooleanSetting("Disable On Jump", "", true));
    private final BooleanSetting disableOnMove = add(new BooleanSetting("Disable On Move", "Off when you leave the block", true));
    private final BooleanSetting switchBack = add(new BooleanSetting("Switch Back", "", true));

    private BlockPos start;

    public Surround() {
        super("Surround", "Places obsidian around your feet", Category.COMBAT);
    }

    @Override
    protected void onEnable() {
        if (!inGame()) return;
        start = mc.player.getBlockPos();
        if (center.isOn()) {
            mc.player.setPosition(start.getX() + 0.5, mc.player.getY(), start.getZ() + 0.5);
            mc.player.setVelocity(0, mc.player.getVelocity().y, 0);
        }
    }

    @Override
    public void onTick() {
        var p = mc.player;
        BlockPos feet = p.getBlockPos();
        if (start == null) start = feet;
        if (disableOnJump.isOn() && mc.options.jumpKey.isPressed()) { setEnabled(false); return; }
        if (disableOnMove.isOn() && (feet.getX() != start.getX() || feet.getZ() != start.getZ())) { setEnabled(false); return; }
        if (feet.getY() != start.getY()) start = feet;

        List<BlockPos> todo = new ArrayList<>(5);
        if (floor.isOn()) todo.add(feet.down());
        for (Direction d : Direction.Type.HORIZONTAL) todo.add(feet.offset(d));

        int slot = PlaceUtil.findBlock(Items.OBSIDIAN, Items.CRYING_OBSIDIAN);
        if (slot == -1 && enderChests.isOn()) slot = PlaceUtil.findBlock(Items.ENDER_CHEST);
        if (slot == -1) { ChatUtil.info("§cSurround: no obsidian in hotbar"); setEnabled(false); return; }

        var inv = p.getInventory();
        int prev = inv.getSelectedSlot();
        boolean switched = false;
        int placed = 0;
        var obby = Blocks.OBSIDIAN.getDefaultState();
        for (BlockPos pos : todo) {
            if (placed >= perTick.getInt()) break;
            if (!PlaceUtil.canPlace(pos, obby)) continue;
            if (!switched) { inv.setSelectedSlot(slot); switched = true; }
            if (PlaceUtil.place(pos, Hand.MAIN_HAND, true)) placed++;
        }
        if (switched && switchBack.isOn()) inv.setSelectedSlot(prev);
    }

    @Override protected void onDisable() { start = null; }
}
