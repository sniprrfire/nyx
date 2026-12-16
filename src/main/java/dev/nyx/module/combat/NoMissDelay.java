package dev.nyx.module.combat;

import dev.nyx.mixin.MinecraftClientAccessor;
import dev.nyx.module.Category;
import dev.nyx.module.Module;

/** Removes the 10-tick lockout vanilla applies after you swing at air. */
public class NoMissDelay extends Module {
    public NoMissDelay() {
        super("NoMissDelay", "No attack delay after missing", Category.COMBAT);
    }

    @Override
    public void onTick() {
        MinecraftClientAccessor acc = (MinecraftClientAccessor) mc;
        if (acc.nyx$getAttackCooldown() > 0) acc.nyx$setAttackCooldown(0);
    }
}
