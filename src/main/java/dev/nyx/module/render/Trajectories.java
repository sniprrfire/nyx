package dev.nyx.module.render;

import dev.nyx.module.Category;
import dev.nyx.module.Module;
import dev.nyx.setting.BooleanSetting;
import dev.nyx.setting.ColorSetting;
import dev.nyx.util.Projection;
import net.minecraft.client.gui.DrawContext;
import net.minecraft.entity.Entity;
import net.minecraft.entity.LivingEntity;
import net.minecraft.item.*;
import net.minecraft.util.hit.HitResult;
import net.minecraft.util.math.Box;
import net.minecraft.util.math.Vec3d;
import net.minecraft.world.RaycastContext;

/** Predicts where your bow, crossbow, trident, pearl, snowball, potion, XP bottle or wind charge will land. */
public class Trajectories extends Module {
    private final BooleanSetting bowWhenDrawn = add(new BooleanSetting("Bow Only Drawn", "Only show the bow path while drawing", true));
    private final BooleanSetting entities = add(new BooleanSetting("Entity Hits", "Stop at and mark entities in the path", true));
    private final ColorSetting color = add(new ColorSetting("Color", "", 0xFFB070FF));
    private final ColorSetting hitColor = add(new ColorSetting("Hit Color", "Color when an entity is hit", 0xFFFF4040));

    /** speed, gravity, drag, pitch offset */
    private record Ballistics(double speed, double gravity, double drag, float pitchOffset) {}

    public Trajectories() {
        super("Trajectories", "Shows where projectiles will land", Category.RENDER);
    }

    @Override public boolean rendersWorld() { return true; }

    private Ballistics ballistics(ItemStack s) {
        Item it = s.getItem();
        var p = mc.player;
        if (it instanceof BowItem) {
            if (!p.isUsingItem() && bowWhenDrawn.isOn()) return null;
            float pull = p.isUsingItem() ? BowItem.getPullProgress(p.getItemUseTime()) : 1f;
            if (pull < 0.1f) return null;
            return new Ballistics(pull * 3.0, 0.05, 0.99, 0);
        }
        if (it instanceof CrossbowItem) return CrossbowItem.isCharged(s) ? new Ballistics(3.15, 0.05, 0.99, 0) : null;
        if (it instanceof TridentItem) return p.isUsingItem() ? new Ballistics(2.5, 0.05, 0.99, 0) : null;
        if (s.isOf(Items.ENDER_PEARL) || s.isOf(Items.SNOWBALL) || s.isOf(Items.EGG)) return new Ballistics(1.5, 0.03, 0.99, 0);
        if (s.isOf(Items.SPLASH_POTION) || s.isOf(Items.LINGERING_POTION)) return new Ballistics(0.5, 0.05, 0.99, -20f);
        if (s.isOf(Items.EXPERIENCE_BOTTLE)) return new Ballistics(0.7, 0.07, 0.99, -20f);
        if (s.isOf(Items.WIND_CHARGE)) return new Ballistics(1.5, 0.0, 1.0, 0);
        return null;
    }

    @Override
    public void onWorldOverlay(DrawContext ctx, float td, int sw, int sh) {
        var p = mc.player;
        Ballistics b = ballistics(p.getMainHandStack());
        if (b == null) b = ballistics(p.getOffHandStack());
        if (b == null) return;

        float yaw = p.getYaw(td), pitch = p.getPitch(td);
        double ry = Math.toRadians(yaw), rp = Math.toRadians(pitch), rpo = Math.toRadians(pitch + b.pitchOffset());
        double vx = -Math.sin(ry) * Math.cos(rp);
        double vy = -Math.sin(rpo);
        double vz = Math.cos(ry) * Math.cos(rp);
        double len = Math.sqrt(vx * vx + vy * vy + vz * vz);
        vx = vx / len * b.speed(); vy = vy / len * b.speed(); vz = vz / len * b.speed();
        Vec3d pv = p.getVelocity();
        vx += pv.x; vz += pv.z;
        if (!p.isOnGround()) vy += pv.y;

        Vec3d eye = p.getCameraPosVec(td);
        Vec3d pos = new Vec3d(eye.x, eye.y - 0.1, eye.z);
        int col = color.get();
        Entity hitEntity = null;
        Vec3d end = null;

        for (int i = 0; i < 300; i++) {
            Vec3d next = pos.add(vx, vy, vz);
            var hit = mc.world.raycast(new RaycastContext(pos, next, RaycastContext.ShapeType.COLLIDER, RaycastContext.FluidHandling.NONE, p));
            if (hit.getType() != HitResult.Type.MISS) next = hit.getPos();

            if (entities.isOn()) {
                Box sweep = new Box(pos, next).expand(1.0);
                double best = Double.MAX_VALUE;
                for (Entity e : mc.world.getOtherEntities(p, sweep, e -> e instanceof LivingEntity && e.isAlive() && !e.isSpectator())) {
                    var r = e.getBoundingBox().expand(0.3).raycast(pos, next);
                    if (r.isPresent()) {
                        double d = r.get().squaredDistanceTo(pos);
                        if (d < best) { best = d; hitEntity = e; next = r.get(); }
                    }
                }
            }
            Projection.line3D(ctx, pos.x, pos.y, pos.z, next.x, next.y, next.z, 1.5f, hitEntity != null ? hitColor.get() : col);
            pos = next;
            if (hitEntity != null || hit.getType() != HitResult.Type.MISS) { end = pos; break; }
            vx *= b.drag(); vy *= b.drag(); vz *= b.drag();
            vy -= b.gravity();
            if (pos.y < mc.world.getBottomY() - 64) break;
        }

        if (hitEntity != null) {
            Vec3d l = hitEntity.getLerpedPos(td);
            Box bb = hitEntity.getBoundingBox().offset(l.x - hitEntity.getX(), l.y - hitEntity.getY(), l.z - hitEntity.getZ());
            Projection.box3D(ctx, bb, 1.5f, hitColor.get());
        } else if (end != null) {
            double s = 0.25;
            Projection.box3D(ctx, end.x - s, end.y - s, end.z - s, end.x + s, end.y + s, end.z + s, 1.5f, col);
        }
    }

}
