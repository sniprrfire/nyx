package dev.nyx.mixin;

import dev.nyx.Nyx;
import net.minecraft.client.network.ClientPlayerInteractionManager;
import net.minecraft.entity.Entity;
import net.minecraft.entity.player.PlayerEntity;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(ClientPlayerInteractionManager.class)
public abstract class ClientPlayerInteractionManagerMixin {
    /**
     * Fires before the attack packet. Slot changes made here are still synced by
     * vanilla's syncSelectedSlot() inside attackEntity, so the hit uses the new item.
     */
    @Inject(method = "attackEntity", at = @At("HEAD"))
    private void nyx$preAttack(PlayerEntity player, Entity target, CallbackInfo ci) {
        if (Nyx.modules() != null) Nyx.modules().onPreAttack(target);
    }
}
