package dev.nyx.module.combat;

import dev.nyx.module.Category;
import dev.nyx.module.Module;
import dev.nyx.setting.BooleanSetting;
import dev.nyx.setting.ModeSetting;
import dev.nyx.setting.NumberSetting;
import dev.nyx.util.TargetUtil;
import net.minecraft.entity.Entity;
import net.minecraft.entity.LivingEntity;
import net.minecraft.util.Hand;
import net.minecraft.util.math.Box;
import net.minecraft.util.math.MathHelper;
import net.minecraft.util.math.Vec3d;

import java.util.concurrent.ThreadLocalRandom;

/**
 * Attacks the best target around you without needing the crosshair on it.
 * Feature set modelled on the auras of common open clients: range + wall range, priority, FOV,
 * rotations (none / snap / smooth), attack by cooldown or CPS, weapon/eating checks.
 */
public class KillAura extends Module {
    // targeting
    private final NumberSetting range = add(new NumberSetting("Range", "Attack range to the hitbox", 3.0, 1.0, 6.0, 0.05));
    private final NumberSetting wallRange = add(new NumberSetting("Wall Range", "Range when the target is behind blocks (0 = never)", 0.0, 0.0, 6.0, 0.05));
    private final NumberSetting fov = add(new NumberSetting("FOV", "Only targets within this cone", 360, 30, 360, 5));
    private final ModeSetting priority = add(new ModeSetting("Priority", "Which target to pick", "Distance", "Distance", "Health", "Angle"));
    private final BooleanSetting players = add(new BooleanSetting("Players", "", true));
    private final BooleanSetting hostiles = add(new BooleanSetting("Hostiles", "", true));
    private final BooleanSetting passives = add(new BooleanSetting("Passives", "", false));

    // rotations
    private final ModeSetting rotate = add(new ModeSetting("Rotate", "Turn your head toward the target", "Smooth", "None", "Snap", "Smooth"));
    private final NumberSetting rotSpeed = add(new NumberSetting("Rotation Speed", "Smooth rotation strength", 12, 2, 40, 1))
            .visibleWhen(() -> rotate.is("Smooth"));
    private final NumberSetting hitAngle = add(new NumberSetting("Hit Angle", "Only attack when aim is within this many degrees", 35, 5, 180, 1))
            .visibleWhen(() -> !rotate.is("None"));

    // attacking
    private final ModeSetting attackMode = add(new ModeSetting("Attack", "Cooldown = 1.9+ charged hits, CPS = clicks/second", "Cooldown", "Cooldown", "CPS"));
    private final NumberSetting cooldown = add(new NumberSetting("Charge", "Attack charge needed (1.0 = full)", 0.95, 0.5, 1.0, 0.01))
            .visibleWhen(() -> attackMode.is("Cooldown"));
    private final NumberSetting minCps = add(new NumberSetting("Min CPS", "", 9, 1, 20, 1)).visibleWhen(() -> attackMode.is("CPS"));
    private final NumberSetting maxCps = add(new NumberSetting("Max CPS", "", 12, 1, 20, 1)).visibleWhen(() -> attackMode.is("CPS"));
    private final BooleanSetting onlyWeapon = add(new BooleanSetting("Only Weapon", "Only with sword/axe/mace/trident", true));
    private final BooleanSetting pauseEating = add(new BooleanSetting("Pause Eating", "Don't attack while using items", true));
    private final BooleanSetting onlyClicking = add(new BooleanSetting("Only Clicking", "Only while attack is held", false));
    private final BooleanSetting critWait = add(new BooleanSetting("Crit Timing", "When airborne, wait until falling for a crit", false));

    // third-person free camera
    private final BooleanSetting freeCam = add(new BooleanSetting("Free Camera", "3rd person: aura turns your player, your mouse keeps the camera", true))
            .visibleWhen(() -> !rotate.is("None"));
    private final BooleanSetting moveFix = add(new BooleanSetting("Move Fix", "WASD stays relative to the camera, not the player", true))
            .visibleWhen(() -> !rotate.is("None") && freeCam.isOn());

    /** Camera rotation while the free camera is active (driven by the mouse). */
    public float camYaw, camPitch;
    private boolean camActive;
    private long lastTargetMs;

    private LivingEntity target;
    private double cpsBudget;
    private long lastNanos;

    public KillAura() {
        super("KillAura", "Attacks targets around you", Category.COMBAT);
    }

    @Override
    public String getSuffix() { return String.format("%.1f %s", range.get(), priority.get()); }

    public LivingEntity getTarget() { return target; }

    @Override
    public void onTick() {
        target = findTarget();
        if (target != null) lastTargetMs = System.currentTimeMillis();
        updateCamState();
        if (camActive && moveFix.isOn()) moveFix();
        if (target == null) { cpsBudget = 0; return; }
        if (mc.currentScreen != null) return;
        if (onlyClicking.isOn() && !mc.options.attackKey.isPressed()) return;
        if (pauseEating.isOn() && mc.player.isUsingItem()) return;
        if (onlyWeapon.isOn() && !holdingWeapon()) return;

        if (rotate.is("Snap")) face(target, 1f);
        if (!rotate.is("None") && angleTo(target) > hitAngle.get()) return;

        if (critWait.isOn() && !mc.player.isOnGround() && mc.player.getVelocity().y > -0.08
                && !mc.player.isTouchingWater() && !mc.player.isClimbing()) return;

        if (attackMode.is("Cooldown")) {
            if (mc.player.getAttackCooldownProgress(0.5f) < cooldown.getFloat()) return;
            attack(target);
        } else {
            int lo = minCps.getInt(), hi = Math.max(lo, maxCps.getInt());
            cpsBudget += (lo == hi ? lo : ThreadLocalRandom.current().nextDouble(lo, hi)) / 20.0;
            if (cpsBudget >= 1) { attack(target); cpsBudget = Math.min(cpsBudget - 1, 1); }
        }
    }

    @Override
    public void onFrame(float td) {
        long now = System.nanoTime();
        float dt = lastNanos == 0 ? 0 : Math.min(0.1f, (now - lastNanos) / 1e9f);
        lastNanos = now;
        updateCamState();
        if (!rotate.is("Smooth") || target == null || dt == 0 || mc.currentScreen != null) return;
        face(target, (float) (1 - Math.exp(-rotSpeed.get() * dt)));
    }

    // ------------------------------------------------------------------ free camera

    /** True while the camera is decoupled from the player (3rd person + aura is aiming). */
    public boolean cameraDetached() { return camActive; }

    private boolean wantCam() {
        return isEnabled() && freeCam.isOn() && !rotate.is("None") && mc.player != null
                && !mc.options.getPerspective().isFirstPerson()
                && System.currentTimeMillis() - lastTargetMs < 600; // short hold so it doesn't flicker between targets
    }

    private void updateCamState() {
        boolean want = wantCam();
        if (want && !camActive) {           // start: camera takes over from the player's current view
            camYaw = mc.player.getYaw();
            camPitch = mc.player.getPitch();
        } else if (!want && camActive && mc.player != null) { // stop: hand the view back without a jump
            mc.player.setYaw(camYaw);
            mc.player.setPitch(camPitch);
        }
        camActive = want;
    }

    /** Mouse input while detached (called from EntityMixin instead of rotating the player). */
    public void look(double dx, double dy) {
        camYaw += (float) dx * 0.15f;
        camPitch = MathHelper.clamp(camPitch + (float) dy * 0.15f, -90f, 90f);
    }

    /** Re-aims the player's horizontal velocity so WASD follows the camera, not the aura's rotation. */
    private void moveFix() {
        var p = mc.player;
        if (p.getAbilities().flying || p.isGliding()) return;
        Vec3d dir = dev.nyx.util.MoveUtil.inputDirection(camYaw);
        if (dir == null) return;
        dev.nyx.util.MoveUtil.setHorizontal(dir, dev.nyx.util.MoveUtil.horizontalSpeed());
    }

    private void attack(LivingEntity e) {
        mc.interactionManager.attackEntity(mc.player, e);
        mc.player.swingHand(Hand.MAIN_HAND);
    }

    private LivingEntity findTarget() {
        Vec3d eye = mc.player.getEyePos();
        double maxRange = Math.max(range.get(), wallRange.get());
        LivingEntity best = null;
        double bestScore = Double.MAX_VALUE;
        for (Entity e : mc.world.getEntities()) {
            if (!TargetUtil.isTarget(e, players.isOn(), hostiles.isOn(), passives.isOn())) continue;
            if (mc.player.squaredDistanceTo(e) > (maxRange + 3) * (maxRange + 3)) continue; // cheap pre-filter
            double d = hitboxDistance(eye, e.getBoundingBox());
            boolean visible = mc.player.canSee(e);
            if (d > (visible ? range.get() : wallRange.get())) continue;
            float angle = angleTo(e);
            if (fov.get() < 360 && angle > fov.get() / 2) continue;
            LivingEntity l = (LivingEntity) e;
            double score = switch (priority.get()) {
                case "Health" -> l.getHealth() + l.getAbsorptionAmount();
                case "Angle" -> angle;
                default -> d;
            };
            if (score < bestScore) { bestScore = score; best = l; }
        }
        return best;
    }

    /** Distance from the eye to the closest point of the box (what the server checks against). */
    private static double hitboxDistance(Vec3d eye, Box b) {
        double x = MathHelper.clamp(eye.x, b.minX, b.maxX);
        double y = MathHelper.clamp(eye.y, b.minY, b.maxY);
        double z = MathHelper.clamp(eye.z, b.minZ, b.maxZ);
        return eye.distanceTo(new Vec3d(x, y, z));
    }

    private float[] aimPoint(Entity e) {
        Box b = e.getBoundingBox();
        Vec3d eye = mc.player.getEyePos();
        // aim at the point of the box closest to eye height -> natural looking, always on the hitbox
        double y = MathHelper.clamp(eye.y, b.minY + 0.1, b.maxY - 0.1);
        return TargetUtil.rotationsTo(eye, (b.minX + b.maxX) / 2, y, (b.minZ + b.maxZ) / 2);
    }

    private float angleTo(Entity e) {
        return TargetUtil.angleTo(mc.player.getYaw(), mc.player.getPitch(), aimPoint(e));
    }

    private void face(Entity e, float k) {
        float[] r = aimPoint(e);
        float yaw = mc.player.getYaw(), pitch = mc.player.getPitch();
        mc.player.setYaw(yaw + MathHelper.wrapDegrees(r[0] - yaw) * k);
        mc.player.setPitch(MathHelper.clamp(pitch + (r[1] - pitch) * k, -90f, 90f));
    }

    private boolean holdingWeapon() {
        String id = TargetUtil.itemId(mc.player.getMainHandStack());
        return id.endsWith("_sword") || id.endsWith("_axe") || id.equals("mace") || id.equals("trident");
    }

    @Override
    protected void onDisable() {
        if (camActive && mc.player != null) { mc.player.setYaw(camYaw); mc.player.setPitch(camPitch); }
        camActive = false;
        target = null; cpsBudget = 0; lastNanos = 0;
    }
}
