package dev.nyx.mixin;

import dev.nyx.Nyx;
import dev.nyx.cosmetics.SkinPatcher;
import dev.nyx.module.render.Cape;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.network.AbstractClientPlayerEntity;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/** Nyx cape on your own player (and the FakePlayer). Two names because the method was renamed between versions. */
@Mixin(AbstractClientPlayerEntity.class)
public abstract class AbstractClientPlayerEntityMixin {
    @Inject(method = "getSkinTextures", at = @At("RETURN"), cancellable = true, require = 0)
    private void nyx$capeOld(CallbackInfoReturnable<Object> cir) { nyx$apply(cir); }

    @Inject(method = "getSkin", at = @At("RETURN"), cancellable = true, require = 0)
    private void nyx$capeNew(CallbackInfoReturnable<Object> cir) { nyx$apply(cir); }

    private void nyx$apply(CallbackInfoReturnable<Object> cir) {
        if (Nyx.modules() == null) return;
        Cape cape = Nyx.modules().get(Cape.class);
        if (cape == null || !cape.isEnabled()) return;
        Object self = this;
        var mc = MinecraftClient.getInstance();
        boolean mine = self == mc.player || (cape.onFakePlayer() && ((AbstractClientPlayerEntity) self).getId() == -133742);
        if (!mine) return;
        var id = cape.texture();
        if (id != null) cir.setReturnValue(SkinPatcher.withCape(cir.getReturnValue(), id, cape.elytra()));
    }
}
