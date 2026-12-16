package dev.nyx.module.movement;

import dev.nyx.module.Category;
import dev.nyx.module.Module;
import dev.nyx.setting.NumberSetting;
import net.minecraft.util.math.Vec3d;

/** Pulls you down off ledges instantly instead of falling slowly (opposite of Step). */
public class ReverseStep extends Module {
    private final NumberSetting height = add(new NumberSetting("Height", "Max drop it pulls you down", 3, 1, 10, 0.5));
    private final NumberSetting speed = add(new NumberSetting("Speed", "Downward speed", 1.0, 0.2, 3.0, 0.1));

    private boolean wasOnGround;

    public ReverseStep() {
        super("ReverseStep", "Snap down ledges", Category.MOVEMENT);
    }

    @Override
    public void onTick() {
        var p = mc.player;
        boolean ground = p.isOnGround();
        if (wasOnGround && !ground && p.getVelocity().y <= 0 && !mc.options.jumpKey.isPressed()
                && !p.isTouchingWater() && !p.isInLava() && !p.isClimbing() && !p.getAbilities().flying && !p.isGliding()) {
            // only if there is ground within range below us
            var box = p.getBoundingBox().offset(0, -height.get(), 0).stretch(0, height.get(), 0);
            if (mc.world.getBlockCollisions(p, box).iterator().hasNext()) {
                Vec3d v = p.getVelocity();
                p.setVelocity(v.x, -speed.get(), v.z);
            }
        }
        wasOnGround = ground;
    }
}
