package dev.nyx.module.movement;

import dev.nyx.module.Category;
import dev.nyx.module.Module;
import dev.nyx.setting.NumberSetting;
import net.minecraft.util.math.Vec3d;

/** Climbs ladders, vines and scaffolding faster. */
public class FastClimb extends Module {
    private final NumberSetting speed = add(new NumberSetting("Speed", "Climb speed (vanilla ≈ 0.12)", 0.3, 0.12, 1.0, 0.02));

    public FastClimb() {
        super("FastClimb", "Climb ladders faster", Category.MOVEMENT);
    }

    @Override
    public void onTick() {
        var p = mc.player;
        if (!p.isClimbing() || p.isSneaking()) return;
        if (!p.horizontalCollision && !mc.options.jumpKey.isPressed()) return;
        Vec3d v = p.getVelocity();
        p.setVelocity(v.x, speed.get(), v.z);
    }
}
