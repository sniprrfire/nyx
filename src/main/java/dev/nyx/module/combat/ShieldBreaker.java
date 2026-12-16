package dev.nyx.module.combat;

import dev.nyx.module.Category;
import dev.nyx.module.Module;
import dev.nyx.setting.BooleanSetting;
import dev.nyx.setting.NumberSetting;
import dev.nyx.util.Friends;
import dev.nyx.util.TargetUtil;
import net.minecraft.entity.player.PlayerEntity;
import net.minecraft.util.Hand;
import net.minecraft.util.hit.EntityHitResult;

/** When the player under your crosshair is blocking, swaps to an axe, hits to disable the shield, swaps back. */
public class ShieldBreaker extends Module {
    private final NumberSetting delay = add(new NumberSetting("Delay", "Ticks blocking before swapping", 1, 0, 10, 1));
    private final BooleanSetting switchBack = add(new BooleanSetting("Switch Back", "Return to the previous slot", true));
    private final BooleanSetting onlyClicking = add(new BooleanSetting("Only Clicking", "Only while attack is held", false));

    private int blockingTicks, previous = -1, restoreIn;

    public ShieldBreaker() {
        super("ShieldBreaker", "Axes blocking players' shields", Category.COMBAT);
    }

    @Override
    public void onTick() {
        if (restoreIn > 0 && --restoreIn == 0 && previous != -1) {
            mc.player.getInventory().setSelectedSlot(previous);
            previous = -1;
        }
        if (mc.currentScreen != null || (onlyClicking.isOn() && !mc.options.attackKey.isPressed())) return;
        if (!(mc.crosshairTarget instanceof EntityHitResult hit) || !(hit.getEntity() instanceof PlayerEntity target)
                || !target.isBlocking() || Friends.is(target)) { blockingTicks = 0; return; }
        if (++blockingTicks <= delay.getInt()) return;

        int axe = TargetUtil.findHotbar(s -> TargetUtil.itemId(s).endsWith("_axe"));
        if (axe == -1) return;
        var inv = mc.player.getInventory();
        if (inv.getSelectedSlot() != axe) {
            if (previous == -1) previous = inv.getSelectedSlot();
            inv.setSelectedSlot(axe);
        }
        mc.interactionManager.attackEntity(mc.player, target);
        mc.player.swingHand(Hand.MAIN_HAND);
        blockingTicks = 0;
        if (switchBack.isOn() && previous != -1) restoreIn = 2; else previous = -1;
    }

    @Override
    protected void onDisable() {
        if (previous != -1 && mc.player != null) mc.player.getInventory().setSelectedSlot(previous);
        previous = -1; restoreIn = 0; blockingTicks = 0;
    }
}
