package dev.nyx.mixin;

import dev.nyx.module.render.NoRender;
import net.minecraft.client.gui.hud.InGameOverlayRenderer;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/** Fire overlay is drawn by InGameOverlayRenderer (static method). require = 0 everywhere = fail-safe. */
@Mixin(InGameOverlayRenderer.class)
public abstract class NoRenderMixins {
    @Inject(method = "renderFireOverlay", at = @At("HEAD"), cancellable = true, require = 0)
    private static void nyx$fire(CallbackInfo ci) {
        if (NoRender.on(n -> n.fire)) ci.cancel();
    }
}
