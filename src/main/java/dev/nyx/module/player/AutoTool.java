package dev.nyx.module.player;

import dev.nyx.module.Category;
import dev.nyx.module.Module;
import dev.nyx.setting.BooleanSetting;
import net.minecraft.util.hit.BlockHitResult;
import net.minecraft.util.hit.HitResult;

/** Switches to the fastest hotbar tool while mining. */
public class AutoTool extends Module {
    private final BooleanSetting switchBack = add(new BooleanSetting("Switch Back", "Return to the previous slot after mining", true));
    private final BooleanSetting antiBreak = add(new BooleanSetting("Anti Break", "Skip tools with < 10 durability", true));

    private int previous = -1;

    public AutoTool() {
        super("AutoTool", "Picks the best tool for the block", Category.PLAYER);
    }

    @Override
    public void onTick() {
        var inv = mc.player.getInventory();
        boolean mining = mc.options.attackKey.isPressed()
                && mc.crosshairTarget != null && mc.crosshairTarget.getType() == HitResult.Type.BLOCK;

        if (!mining) {
            if (switchBack.isOn() && previous != -1) { inv.setSelectedSlot(previous); previous = -1; }
            return;
        }

        var state = mc.world.getBlockState(((BlockHitResult) mc.crosshairTarget).getBlockPos());
        int best = -1;
        float bestSpeed = inv.getStack(inv.getSelectedSlot()).getMiningSpeedMultiplier(state);
        for (int i = 0; i < 9; i++) {
            var stack = inv.getStack(i);
            if (antiBreak.isOn() && stack.isDamageable() && stack.getMaxDamage() - stack.getDamage() < 10) continue;
            float speed = stack.getMiningSpeedMultiplier(state);
            if (speed > bestSpeed) { bestSpeed = speed; best = i; }
        }
        if (best != -1 && best != inv.getSelectedSlot()) {
            if (previous == -1) previous = inv.getSelectedSlot();
            inv.setSelectedSlot(best);
        }
    }
}
