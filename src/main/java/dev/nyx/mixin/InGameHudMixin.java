package dev.nyx.mixin;

import dev.nyx.Nyx;
import dev.nyx.module.render.Crosshair;
import net.minecraft.client.gui.hud.InGameHud;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(InGameHud.class)
public abstract class InGameHudMixin {
    /** Hide the vanilla crosshair while the custom one is on. require = 0: if the method is renamed the game still starts. */
    @Inject(method = "renderCrosshair", at = @At("HEAD"), cancellable = true, require = 0)
    private void nyx$hideCrosshair(CallbackInfo ci) {
        if (Nyx.modules() == null) return;
        Crosshair c = Nyx.modules().get(Crosshair.class);
        if (c != null && c.isEnabled()) ci.cancel();
    }

    @Inject(method = "renderVignetteOverlay", at = @At("HEAD"), cancellable = true, require = 0)
    private void nyx$vignette(CallbackInfo ci) {
        if (dev.nyx.module.render.NoRender.on(n -> n.vignette)) ci.cancel();
    }

    @Inject(method = "renderPortalOverlay", at = @At("HEAD"), cancellable = true, require = 0)
    private void nyx$portal(CallbackInfo ci) {
        if (dev.nyx.module.render.NoRender.on(n -> n.portal)) ci.cancel();
    }
}
