package dev.nyx.module.combat;

import dev.nyx.module.Category;
import dev.nyx.module.Module;
import dev.nyx.setting.BooleanSetting;
import dev.nyx.setting.ModeSetting;
import dev.nyx.setting.NumberSetting;
import dev.nyx.util.TargetUtil;
import net.minecraft.entity.Entity;
import net.minecraft.entity.LivingEntity;
import net.minecraft.util.math.MathHelper;
import net.minecraft.util.math.Vec3d;

import java.util.concurrent.ThreadLocalRandom;

/**
 * Smoothly pulls your crosshair toward the closest target inside an FOV cone.
 * Runs per frame (not per tick) so the motion is smooth at any frame rate.
 */
public class AimAssist extends Module {
    private final NumberSetting range = add(new NumberSetting("Range", "Max target distance", 4.5, 1, 8, 0.1));
    private final NumberSetting fov = add(new NumberSetting("FOV", "Only targets within this cone (degrees)", 60, 10, 180, 1));
    private final NumberSetting speed = add(new NumberSetting("Speed", "How strongly aim is pulled", 3, 0.5, 15, 0.5));
    private final NumberSetting randomness = add(new NumberSetting("Randomness", "Speed jitter (0 = none)", 0.3, 0, 1, 0.05));
    private final BooleanSetting vertical = add(new BooleanSetting("Vertical", "Also adjust pitch", false));
    private final ModeSetting aimAt = add(new ModeSetting("Aim At", "Point on the target", "Chest", "Head", "Chest", "Feet"));
    private final BooleanSetting onlyClicking = add(new BooleanSetting("Only Clicking", "Only while attack is held", true));
    private final BooleanSetting stopOnTarget = add(new BooleanSetting("Stop On Target", "Pause while already on the hitbox", true));
    private final BooleanSetting throughWalls = add(new BooleanSetting("Through Walls", "Target entities you can't see", false));
    private final BooleanSetting players = add(new BooleanSetting("Players", "", true));
    private final BooleanSetting hostiles = add(new BooleanSetting("Hostiles", "", false));
    private final BooleanSetting passives = add(new BooleanSetting("Passives", "", false));

    private long lastNanos;

    public AimAssist() {
        super("AimAssist", "Smoothly helps your aim onto targets", Category.COMBAT);
    }

    @Override
    public String getSuffix() { return String.format("%.1f", range.get()); }

    @Override
    public void onFrame(float td) {
        long now = System.nanoTime();
        float dt = lastNanos == 0 ? 0 : Math.min(0.1f, (now - lastNanos) / 1e9f);
        lastNanos = now;
        if (dt == 0 || mc.currentScreen != null) return;
        if (onlyClicking.isOn() && !mc.options.attackKey.isPressed()) return;
        if (stopOnTarget.isOn() && mc.crosshairTarget instanceof net.minecraft.util.hit.EntityHitResult ehr
                && TargetUtil.isTarget(ehr.getEntity(), players.isOn(), hostiles.isOn(), passives.isOn())) return;

        var p = mc.player;
        Vec3d eye = p.getCameraPosVec(td);
        float yaw = p.getYaw(), pitch = p.getPitch();
        double maxSq = range.get() * range.get();

        float[] best = null;
        float bestAngle = fov.getFloat() / 2f;
        for (Entity e : mc.world.getEntities()) {
            if (!TargetUtil.isTarget(e, players.isOn(), hostiles.isOn(), passives.isOn())) continue;
            if (p.squaredDistanceTo(e) > maxSq) continue;
            if (!throughWalls.isOn() && !p.canSee(e)) continue;
            Vec3d pos = e.getLerpedPos(td);
            double y = switch (aimAt.get()) {
                case "Head" -> pos.y + ((LivingEntity) e).getStandingEyeHeight();
                case "Feet" -> pos.y + 0.2;
                default -> pos.y + e.getHeight() * 0.6;
            };
            float[] rot = TargetUtil.rotationsTo(eye, pos.x, y, pos.z);
            float angle = TargetUtil.angleTo(yaw, pitch, rot);
            if (angle < bestAngle) { bestAngle = angle; best = rot; }
        }
        if (best == null) return;

        double jitter = randomness.get() > 0 ? 1 + ThreadLocalRandom.current().nextDouble(-randomness.get(), randomness.get()) : 1;
        // exponential smoothing -> frame-rate independent
        float k = (float) (1 - Math.exp(-speed.get() * jitter * dt));
        p.setYaw(yaw + MathHelper.wrapDegrees(best[0] - yaw) * k);
        if (vertical.isOn()) p.setPitch(MathHelper.clamp(pitch + (best[1] - pitch) * k, -90f, 90f));
    }

    @Override
    protected void onDisable() { lastNanos = 0; }
}
