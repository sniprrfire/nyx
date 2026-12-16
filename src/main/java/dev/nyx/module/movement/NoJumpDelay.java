package dev.nyx.module.movement;

import dev.nyx.mixin.LivingEntityAccessor;
import dev.nyx.module.Category;
import dev.nyx.module.Module;

/** Removes the 10-tick cooldown between jumps while holding space. */
public class NoJumpDelay extends Module {
    public NoJumpDelay() {
        super("NoJumpDelay", "Removes the delay between jumps", Category.MOVEMENT);
    }

    @Override
    public void onTick() {
        ((LivingEntityAccessor) mc.player).nyx$setJumpingCooldown(0);
    }
}
