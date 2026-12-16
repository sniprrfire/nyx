package dev.nyx.module.combat;

import dev.nyx.module.Category;
import dev.nyx.module.Module;
import dev.nyx.setting.BooleanSetting;
import dev.nyx.setting.NumberSetting;
import dev.nyx.util.MoveUtil;
import dev.nyx.util.Projection;
import dev.nyx.util.TargetUtil;
import net.minecraft.client.gui.DrawContext;
import net.minecraft.entity.player.PlayerEntity;

/** Circles around the nearest enemy while you hold forward. A/D (or bumping a wall) flips the direction. */
public class TargetStrafe extends Module {
    private final NumberSetting radius = add(new NumberSetting("Radius", "", 2.5, 1, 6, 0.25));
    private final NumberSetting range = add(new NumberSetting("Range", "Max target distance", 6, 3, 12, 0.5));
    private final NumberSetting speed = add(new NumberSetting("Speed", "1 = normal ground speed", 1.0, 0.5, 2.0, 0.05));
    private final BooleanSetting onlyJump = add(new BooleanSetting("Only Jumping", "Only while holding jump", false));
    private final BooleanSetting render = add(new BooleanSetting("Show Circle", "", true));

    private PlayerEntity target;
    private int dir = 1;

    public TargetStrafe() {
        super("TargetStrafe", "Strafes in circles around enemies", Category.COMBAT);
    }

    @Override public boolean rendersWorld() { return render.isOn(); }

    @Override
    public void onTick() {
        var p = mc.player;
        target = null;
        double best = range.get() * range.get();
        for (PlayerEntity o : mc.world.getPlayers()) {
            if (!TargetUtil.isTarget(o, true, false, false)) continue;
            double d = o.squaredDistanceTo(p);
            if (d < best) { best = d; target = o; }
        }
        if (target == null || !mc.options.forwardKey.isPressed()) return;
        if (onlyJump.isOn() && !mc.options.jumpKey.isPressed()) return;
        if (mc.options.leftKey.isPressed()) dir = 1;
        else if (mc.options.rightKey.isPressed()) dir = -1;
        if (p.horizontalCollision) dir = -dir;

        double dx = p.getX() - target.getX(), dz = p.getZ() - target.getZ();
        double dist = Math.max(0.01, Math.sqrt(dx * dx + dz * dz));
        // tangent around the target + pull towards the wanted radius
        double tx = -dz / dist * dir, tz = dx / dist * dir;
        double pull = (radius.get() - dist) * 0.5;
        double mx = tx + dx / dist * pull, mz = tz + dz / dist * pull;
        double len = Math.sqrt(mx * mx + mz * mz);
        double sp = MoveUtil.groundSpeed() * speed.get();
        p.setVelocity(mx / len * sp, p.getVelocity().y, mz / len * sp);
    }

    @Override
    public void onWorldOverlay(DrawContext ctx, float td, int sw, int sh) {
        if (target == null) return;
        var pos = target.getLerpedPos(td);
        int seg = 40;
        double r = radius.get();
        for (int i = 0; i < seg; i++) {
            double a0 = Math.PI * 2 * i / seg, a1 = Math.PI * 2 * (i + 1) / seg;
            Projection.line3D(ctx, pos.x + Math.cos(a0) * r, pos.y + 0.05, pos.z + Math.sin(a0) * r,
                    pos.x + Math.cos(a1) * r, pos.y + 0.05, pos.z + Math.sin(a1) * r, 1.5f, dev.nyx.gui.Theme.accent(i * 10));
        }
    }
}
