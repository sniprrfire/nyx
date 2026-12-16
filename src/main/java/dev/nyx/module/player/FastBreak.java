package dev.nyx.module.player;

import dev.nyx.mixin.ClientPlayerInteractionManagerAccessor;
import dev.nyx.module.Category;
import dev.nyx.module.Module;
import dev.nyx.setting.NumberSetting;

/** Removes/lowers the 5-tick pause vanilla adds between breaking one block and starting the next. */
public class FastBreak extends Module {
    private final NumberSetting delay = add(new NumberSetting("Delay", "Ticks between blocks (vanilla 5)", 0, 0, 4, 1));

    public FastBreak() {
        super("FastBreak", "No delay between mined blocks", Category.PLAYER);
    }

    @Override
    public void onTick() {
        var acc = (ClientPlayerInteractionManagerAccessor) mc.interactionManager;
        if (acc.nyx$getBlockBreakingCooldown() > delay.getInt()) acc.nyx$setBlockBreakingCooldown(delay.getInt());
    }
}
