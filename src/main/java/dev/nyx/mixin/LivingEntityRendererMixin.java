package dev.nyx.mixin;

import dev.nyx.Nyx;
import dev.nyx.module.render.Nametags;
import net.minecraft.client.render.entity.LivingEntityRenderer;
import net.minecraft.entity.LivingEntity;
import net.minecraft.entity.player.PlayerEntity;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/** Nametags "Hide Vanilla": no vanilla name above players while Nyx draws its own. Optional (require = 0). */
@Mixin(LivingEntityRenderer.class)
public abstract class LivingEntityRendererMixin {
    @Inject(method = "hasLabel", at = @At("HEAD"), cancellable = true, require = 0)
    private void nyx$hideLabel(LivingEntity entity, double squaredDistance, CallbackInfoReturnable<Boolean> cir) {
        if (!(entity instanceof PlayerEntity) || Nyx.modules() == null) return;
        Nametags n = Nyx.modules().get(Nametags.class);
        if (n != null && n.isEnabled() && n.hideVanilla.isOn()) cir.setReturnValue(false);
    }
}
