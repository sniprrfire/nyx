package dev.nyx.module.render;

import dev.nyx.module.Category;
import dev.nyx.module.Module;
import dev.nyx.setting.BooleanSetting;
import dev.nyx.setting.ColorSetting;
import dev.nyx.util.Projection;
import net.minecraft.client.gui.DrawContext;
import net.minecraft.entity.Entity;
import net.minecraft.entity.player.PlayerEntity;
import net.minecraft.entity.projectile.thrown.EnderPearlEntity;
import net.minecraft.util.hit.HitResult;
import net.minecraft.util.math.Vec3d;
import net.minecraft.world.RaycastContext;

/** Shows where every flying ender pearl will land, with the thrower's name. */
public class PearlTracker extends Module {
    private final BooleanSetting own = add(new BooleanSetting("Own Pearls", "Also track your own", true));
    private final BooleanSetting names = add(new BooleanSetting("Names", "Thrower name at the landing spot", true));
    private final ColorSetting color = add(new ColorSetting("Color", "", 0xFFB070FF));

    public PearlTracker() {
        super("PearlTracker", "Predicts where pearls land", Category.RENDER);
    }

    @Override public boolean rendersWorld() { return true; }

    @Override
    public void onWorldOverlay(DrawContext ctx, float td, int sw, int sh) {
        for (Entity e : mc.world.getEntities()) {
            if (!(e instanceof EnderPearlEntity pearl)) continue;
            Entity owner = pearl.getOwner();
            if (!own.isOn() && owner == mc.player) continue;
            Vec3d pos = pearl.getLerpedPos(td);
            Vec3d v = pearl.getVelocity();
            int col = color.get();
            Vec3d end = null;
            for (int i = 0; i < 200; i++) {
                Vec3d next = pos.add(v);
                var hit = mc.world.raycast(new RaycastContext(pos, next, RaycastContext.ShapeType.COLLIDER, RaycastContext.FluidHandling.ANY, pearl));
                if (hit.getType() != HitResult.Type.MISS) next = hit.getPos();
                Projection.line3D(ctx, pos.x, pos.y, pos.z, next.x, next.y, next.z, 1.5f, col);
                pos = next;
                if (hit.getType() != HitResult.Type.MISS) { end = pos; break; }
                v = v.multiply(0.99).add(0, -0.03, 0);
                if (pos.y < mc.world.getBottomY() - 64) break;
            }
            if (end == null) continue;
            double s = 0.3;
            Projection.box3D(ctx, end.x - s, end.y - s, end.z - s, end.x + s, end.y + s, end.z + s, 1.5f, col);
            if (names.isOn()) {
                String who = owner instanceof PlayerEntity p ? p.getGameProfile().name() : "Pearl";
                int dist = (int) Math.sqrt(mc.player.squaredDistanceTo(end));
                Projection.label(ctx, who + " §7" + dist + "m", end.x, end.y + 0.8, end.z, col);
            }
        }
    }
}
