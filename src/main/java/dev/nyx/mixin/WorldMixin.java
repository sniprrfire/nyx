package dev.nyx.mixin;

import dev.nyx.Nyx;
import dev.nyx.module.render.Ambience;
import net.minecraft.client.world.ClientWorld;
import net.minecraft.world.World;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/**
 * Ambience: fake time and weather on the client world only (the integrated server's worlds are skipped).
 * require = 0 on every hook so a renamed method never stops the game from starting.
 */
@Mixin(World.class)
public abstract class WorldMixin {
    private Ambience nyx$ambience() {
        if (!((Object) this instanceof ClientWorld) || Nyx.modules() == null) return null;
        Ambience a = Nyx.modules().get(Ambience.class);
        return a != null && a.isEnabled() ? a : null;
    }

    @Inject(method = "getTimeOfDay", at = @At("HEAD"), cancellable = true, require = 0)
    private void nyx$time(CallbackInfoReturnable<Long> cir) {
        Ambience a = nyx$ambience();
        if (a == null) return;
        long t = a.timeOverride();
        if (t >= 0) cir.setReturnValue(t);
    }

    @Inject(method = "getRainGradient", at = @At("HEAD"), cancellable = true, require = 0)
    private void nyx$rain(float delta, CallbackInfoReturnable<Float> cir) {
        Ambience a = nyx$ambience();
        if (a == null) return;
        float r = a.rainOverride();
        if (r >= 0) cir.setReturnValue(r);
    }

    @Inject(method = "getThunderGradient", at = @At("HEAD"), cancellable = true, require = 0)
    private void nyx$thunder(float delta, CallbackInfoReturnable<Float> cir) {
        Ambience a = nyx$ambience();
        if (a == null) return;
        float t = a.thunderOverride();
        if (t >= 0) cir.setReturnValue(t);
    }
}
