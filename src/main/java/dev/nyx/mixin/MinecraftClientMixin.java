package dev.nyx.mixin;

import dev.nyx.Nyx;
import dev.nyx.module.render.ESP;
import net.minecraft.client.MinecraftClient;
import net.minecraft.entity.Entity;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

@Mixin(MinecraftClient.class)
public abstract class MinecraftClientMixin {
    /** Gives ESP targets the vanilla glowing outline. */
    @Inject(method = "hasOutline", at = @At("HEAD"), cancellable = true)
    private void nyx$hasOutline(Entity entity, CallbackInfoReturnable<Boolean> cir) {
        ESP esp = Nyx.modules() == null ? null : Nyx.modules().get(ESP.class);
        if (esp != null && esp.isEnabled() && esp.shouldOutline(entity)) cir.setReturnValue(true);
    }
}
