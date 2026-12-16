package dev.nyx.mixin;

import dev.nyx.Nyx;
import dev.nyx.module.movement.Sprint;
import net.minecraft.client.network.ClientPlayerEntity;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/**
 * Omni sprint: vanilla only allows sprinting with forward input and cancels it otherwise.
 * require = 0: if Mojang renames these in a future build the game still starts; only Omni falls back
 * to re-applying sprint every tick from the Sprint module.
 */
@Mixin(ClientPlayerEntity.class)
public abstract class ClientPlayerEntityMixin {
    private static boolean nyx$omni() {
        if (Nyx.modules() == null) return false;
        Sprint s = Nyx.modules().get(Sprint.class);
        return s != null && s.omniActive();
    }

    /** "Is the player moving forward enough to (keep) sprinting?" */
    @Inject(method = "isWalking", at = @At("HEAD"), cancellable = true, require = 0)
    private void nyx$isWalking(CallbackInfoReturnable<Boolean> cir) {
        if (nyx$omni()) cir.setReturnValue(true);
    }

    private static boolean nyx$noSlow() {
        return Nyx.modules() != null && Nyx.modules().get(dev.nyx.module.movement.NoSlow.class).isEnabled();
    }

    /**
     * NoSlow: vanilla's item-use slowdown asks isUsingItem() inside these methods. Two targets because the
     * check moved between 1.21 builds; require = 0 so whichever exists is used and the other is skipped.
     */
    @org.spongepowered.asm.mixin.injection.Redirect(method = "tickMovement", require = 0,
            at = @At(value = "INVOKE", target = "Lnet/minecraft/client/network/ClientPlayerEntity;isUsingItem()Z"))
    private boolean nyx$noSlowTick(ClientPlayerEntity self) {
        return !nyx$noSlow() && self.isUsingItem();
    }

    @org.spongepowered.asm.mixin.injection.Redirect(method = "applyMovementSpeedFactors", require = 0,
            at = @At(value = "INVOKE", target = "Lnet/minecraft/client/network/ClientPlayerEntity;isUsingItem()Z"))
    private boolean nyx$noSlowFactors(ClientPlayerEntity self) {
        return !nyx$noSlow() && self.isUsingItem();
    }

    @Inject(method = "shouldStopSprinting", at = @At("HEAD"), cancellable = true, require = 0)
    private void nyx$shouldStopSprinting(CallbackInfoReturnable<Boolean> cir) {
        if (nyx$omni()) cir.setReturnValue(false);
    }
}
