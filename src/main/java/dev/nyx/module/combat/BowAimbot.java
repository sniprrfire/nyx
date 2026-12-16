package dev.nyx.module.combat;

import dev.nyx.module.Category;
import dev.nyx.module.Module;
import dev.nyx.setting.BooleanSetting;
import dev.nyx.setting.NumberSetting;
import dev.nyx.util.TargetUtil;
import net.minecraft.entity.Entity;
import net.minecraft.entity.LivingEntity;
import net.minecraft.item.BowItem;
import net.minecraft.util.math.MathHelper;
import net.minecraft.util.math.Vec3d;

/** While drawing a bow, aims at the best target with arrow-drop and movement prediction. */
public class BowAimbot extends Module {
    private static final double GRAVITY = 0.05;

    private final NumberSetting range = add(new NumberSetting("Range", "", 60, 10, 120, 5));
    private final NumberSetting fov = add(new NumberSetting("FOV", "Only targets inside this cone", 90, 10, 360, 5));
    private final NumberSetting smooth = add(new NumberSetting("Smoothness", "1 = snap, higher = softer", 3, 1, 15, 1));
    private final BooleanSetting players = add(new BooleanSetting("Players", "", true));
    private final BooleanSetting hostiles = add(new BooleanSetting("Hostiles", "", true));
    private final BooleanSetting passives = add(new BooleanSetting("Passives", "", false));
    private final BooleanSetting predict = add(new BooleanSetting("Predict", "Lead moving targets", true));

    public BowAimbot() {
        super("BowAimbot", "Aims your bow with drop compensation", Category.COMBAT);
    }

    @Override
    public void onFrame(float td) {
        var p = mc.player;
        if (mc.currentScreen != null || !p.isUsingItem() || !(p.getActiveItem().getItem() instanceof BowItem)) return;
        float pull = Math.max(0.1f, BowItem.getPullProgress(p.getItemUseTime()));
        double v = pull * 3.0;
        Vec3d eye = p.getEyePos();

        Entity best = null;
        float bestAngle = Float.MAX_VALUE;
        for (Entity e : mc.world.getEntities()) {
            if (!(e instanceof LivingEntity) || !TargetUtil.isTarget(e, players.isOn(), hostiles.isOn(), passives.isOn())) continue;
            if (e.squaredDistanceTo(p) > range.get() * range.get() || !p.canSee(e)) continue;
            float a = TargetUtil.angleTo(p.getYaw(), p.getPitch(), TargetUtil.rotationsTo(eye, e.getX(), e.getY() + e.getHeight() / 2, e.getZ()));
            if (a > fov.get() / 2 || a >= bestAngle) continue;
            bestAngle = a; best = e;
        }
        if (best == null) return;

        double tx = best.getX(), ty = best.getY() + best.getHeight() * 0.5, tz = best.getZ();
        if (predict.isOn()) {
            double flight = eye.distanceTo(new Vec3d(tx, ty, tz)) / v;
            Vec3d vel = best.getVelocity();
            tx += vel.x * flight; tz += vel.z * flight;
        }
        double dx = tx - eye.x, dy = ty - eye.y, dz = tz - eye.z;
        double h = Math.sqrt(dx * dx + dz * dz);
        float yaw = (float) Math.toDegrees(Math.atan2(dz, dx)) - 90f;
        double v2 = v * v, root = v2 * v2 - GRAVITY * (GRAVITY * h * h + 2 * dy * v2);
        if (root < 0) return; // out of reach for this draw strength
        float pitch = (float) -Math.toDegrees(Math.atan((v2 - Math.sqrt(root)) / (GRAVITY * h)));

        float k = 1f / smooth.getFloat();
        p.setYaw(p.getYaw() + MathHelper.wrapDegrees(yaw - p.getYaw()) * k);
        p.setPitch(MathHelper.clamp(p.getPitch() + (pitch - p.getPitch()) * k, -90f, 90f));
    }
}
