package dev.nyx.mixin;

import dev.nyx.Nyx;
import dev.nyx.module.render.Freecam;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.render.Camera;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

@Mixin(Camera.class)
public abstract class CameraMixin {
    @Shadow protected abstract void setPos(double x, double y, double z);
    @Shadow protected abstract void setRotation(float yaw, float pitch);

    private static Freecam nyx$freecam() {
        return Nyx.modules() == null ? null : Nyx.modules().get(Freecam.class);
    }

    /** After vanilla positioned the camera, move it to the freecam position. */
    @Inject(method = "update", at = @At("TAIL"))
    private void nyx$freecamUpdate(CallbackInfo ci) {
        Freecam fc = nyx$freecam();
        if (fc == null || !fc.isEnabled()) { nyx$auraCamera(); return; }
        float td = MinecraftClient.getInstance().getRenderTickCounter().getTickProgress(false);
        setRotation(fc.yaw, fc.pitch);
        setPos(fc.lerpX(td), fc.lerpY(td), fc.lerpZ(td));
    }

    /**
     * Freelook / KillAura free camera: vanilla just placed the third-person camera behind the player's rotation.
     * Re-place it behind the mouse-controlled camera rotation instead, clipped against blocks like vanilla.
     */
    private void nyx$auraCamera() {
        if (Nyx.modules() == null || !dev.nyx.util.CameraOverride.active()) return;
        MinecraftClient mc = MinecraftClient.getInstance();
        if (mc.player == null || mc.world == null) return;

        float td = mc.getRenderTickCounter().getTickProgress(false);
        float cy = dev.nyx.util.CameraOverride.yaw(), cp = dev.nyx.util.CameraOverride.pitch();
        if (mc.options.getPerspective().isFirstPerson()) { setRotation(cy, cp); return; } // freelook in first person
        boolean front = mc.options.getPerspective().isFrontView();
        float yaw = front ? cy + 180f : cy;
        float pitch = front ? -cp : cp;
        setRotation(yaw, pitch);

        net.minecraft.util.math.Vec3d eye = mc.player.getCameraPosVec(td);
        double ry = Math.toRadians(yaw), rp = Math.toRadians(pitch);
        // look vector in MC convention
        net.minecraft.util.math.Vec3d look = new net.minecraft.util.math.Vec3d(
                -Math.sin(ry) * Math.cos(rp), -Math.sin(rp), Math.cos(ry) * Math.cos(rp));
        double dist = 4.0;
        net.minecraft.util.math.Vec3d wanted = eye.subtract(look.multiply(dist));
        var hit = mc.world.raycast(new net.minecraft.world.RaycastContext(eye, wanted,
                net.minecraft.world.RaycastContext.ShapeType.VISUAL, net.minecraft.world.RaycastContext.FluidHandling.NONE, mc.player));
        if (hit.getType() != net.minecraft.util.hit.HitResult.Type.MISS)
            dist = Math.max(0.2, hit.getPos().distanceTo(eye) - 0.2);
        net.minecraft.util.math.Vec3d pos = eye.subtract(look.multiply(dist));
        setPos(pos.x, pos.y, pos.z);
    }

    /** Treat freecam as third person so your own player model is rendered. */
    @Inject(method = "isThirdPerson", at = @At("HEAD"), cancellable = true)
    private void nyx$thirdPerson(CallbackInfoReturnable<Boolean> cir) {
        Freecam fc = nyx$freecam();
        if (fc != null && fc.isEnabled()) cir.setReturnValue(true);
    }
}
