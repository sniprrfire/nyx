package dev.nyx.module.player;

import dev.nyx.module.Category;
import dev.nyx.module.Module;
import dev.nyx.setting.BooleanSetting;
import dev.nyx.setting.NumberSetting;
import dev.nyx.util.TargetUtil;
import net.minecraft.item.Items;
import net.minecraft.util.Hand;

/**
 * Reels in when a fish bites (listens for the bobber splash sound near your hook) and casts again.
 * The sound hook lives in ClientPlayNetworkHandlerMixin.
 */
public class AutoFish extends Module {
    private final NumberSetting reelDelay = add(new NumberSetting("Reel Delay", "Ticks after the bite", 2, 0, 10, 1));
    private final NumberSetting castDelay = add(new NumberSetting("Cast Delay", "Ticks before casting again", 10, 2, 60, 1));
    private final BooleanSetting autoCast = add(new BooleanSetting("Auto Cast", "Cast again after reeling in", true));
    private final BooleanSetting autoSwitch = add(new BooleanSetting("Auto Switch", "Switch to a rod in the hotbar", true));

    private int reelTimer = -1, castTimer = -1;
    private int caught;

    public AutoFish() {
        super("AutoFish", "Fishes for you", Category.PLAYER);
    }

    @Override public String getSuffix() { return String.valueOf(caught); }

    @Override protected void onEnable() { reelTimer = castTimer = -1; caught = 0; }

    /** Called from the sound packet handler (main thread). */
    public void onSound(double x, double y, double z) {
        if (mc.player == null) return;
        var hook = mc.player.fishHook;
        if (hook == null || reelTimer >= 0) return;
        double dx = hook.getX() - x, dz = hook.getZ() - z;
        if (dx * dx + dz * dz > 2.25) return; // someone else's bobber
        reelTimer = reelDelay.getInt();
    }

    @Override
    public void onTick() {
        if (mc.currentScreen != null) return;
        if (!mc.player.getMainHandStack().isOf(Items.FISHING_ROD)) {
            if (!autoSwitch.isOn()) return;
            int slot = TargetUtil.findHotbar(s -> s.isOf(Items.FISHING_ROD));
            if (slot == -1) return;
            mc.player.getInventory().setSelectedSlot(slot);
        }
        if (reelTimer >= 0 && reelTimer-- == 0) {
            use();
            caught++;
            reelTimer = -1;
            if (autoCast.isOn()) castTimer = castDelay.getInt();
            return;
        }
        if (castTimer >= 0 && castTimer-- == 0) {
            castTimer = -1;
            if (mc.player.fishHook == null) use();
        }
    }

    private void use() {
        mc.interactionManager.interactItem(mc.player, Hand.MAIN_HAND);
        mc.player.swingHand(Hand.MAIN_HAND);
    }
}
