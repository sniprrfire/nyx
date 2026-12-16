package dev.nyx.mixin;

import dev.nyx.Nyx;
import dev.nyx.module.render.ESP;
import dev.nyx.module.render.Freecam;
import net.minecraft.client.MinecraftClient;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import net.minecraft.entity.Entity;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

@Mixin(Entity.class)
public abstract class EntityMixin {
    /** Custom outline colors per entity type for ESP. */
    @Inject(method = "getTeamColorValue", at = @At("HEAD"), cancellable = true)
    private void nyx$teamColor(CallbackInfoReturnable<Integer> cir) {
        ESP esp = Nyx.modules() == null ? null : Nyx.modules().get(ESP.class);
        if (esp == null || !esp.isEnabled()) return;
        Entity self = (Entity) (Object) this;
        if (!esp.shouldOutline(self)) return;
        int c = esp.colorFor(self);
        if (c != -1) cir.setReturnValue(c & 0xFFFFFF);
    }

    /** Hitbox: grows the margin the client crosshair raycast adds around entity boxes. */
    @Inject(method = "getTargetingMargin", at = @At("HEAD"), cancellable = true)
    private void nyx$hitbox(CallbackInfoReturnable<Float> cir) {
        if (Nyx.modules() == null) return;
        dev.nyx.module.combat.Hitbox hb = Nyx.modules().get(dev.nyx.module.combat.Hitbox.class);
        if (hb == null || !hb.isEnabled()) return;
        Entity self = (Entity) (Object) this;
        if (hb.applies(self)) cir.setReturnValue(hb.margin());
    }

    /** While freecam is on, the mouse rotates the camera instead of the player. */
    @Inject(method = "changeLookDirection", at = @At("HEAD"), cancellable = true)
    private void nyx$freecamLook(double dx, double dy, CallbackInfo ci) {
        if ((Object) this != MinecraftClient.getInstance().player || Nyx.modules() == null) return;
        Freecam fc = Nyx.modules().get(Freecam.class);
        if (fc != null && fc.isEnabled()) {
            fc.look(dx, dy);
            ci.cancel();
            return;
        }
        if (dev.nyx.util.CameraOverride.active()) {
            dev.nyx.util.CameraOverride.look(dx, dy);
            ci.cancel();
        }
    }

    /** NoWeb: skip the "stuck in a block" slowdown for the local player. */
    @Inject(method = "slowMovement", at = @At("HEAD"), cancellable = true, require = 0)
    private void nyx$noWeb(net.minecraft.block.BlockState state, net.minecraft.util.math.Vec3d multiplier, CallbackInfo ci) {
        if ((Object) this != MinecraftClient.getInstance().player || Nyx.modules() == null) return;
        dev.nyx.module.movement.NoWeb nw = Nyx.modules().get(dev.nyx.module.movement.NoWeb.class);
        if (nw != null && nw.isEnabled() && nw.ignores(state)) ci.cancel();
    }
}
