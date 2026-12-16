package dev.nyx.mixin;

import dev.nyx.Nyx;
import dev.nyx.module.movement.SafeWalk;
import net.minecraft.client.MinecraftClient;
import net.minecraft.entity.player.PlayerEntity;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

@Mixin(PlayerEntity.class)
public abstract class PlayerEntityMixin {
    /** Vanilla uses this for sneaking-at-edges; returning true makes you stop at ledges. */
    @Inject(method = "clipAtLedge", at = @At("HEAD"), cancellable = true)
    private void nyx$safeWalk(CallbackInfoReturnable<Boolean> cir) {
        if ((Object) this != MinecraftClient.getInstance().player || Nyx.modules() == null) return;
        if (Nyx.modules().get(SafeWalk.class).isEnabled()
                || Nyx.modules().get(dev.nyx.module.movement.Scaffold.class).safeWalkActive()) cir.setReturnValue(true);
    }
}
