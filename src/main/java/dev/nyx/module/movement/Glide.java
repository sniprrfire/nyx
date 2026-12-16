package dev.nyx.module.movement;

import dev.nyx.module.Category;
import dev.nyx.module.Module;
import dev.nyx.setting.BooleanSetting;
import dev.nyx.setting.NumberSetting;
import net.minecraft.util.math.Vec3d;

/** Caps your fall speed so you float down slowly. */
public class Glide extends Module {
    private final NumberSetting fallSpeed = add(new NumberSetting("Fall Speed", "Max blocks per tick downward", 0.12, 0.01, 0.6, 0.01));
    private final BooleanSetting holdJump = add(new BooleanSetting("Hold Jump", "Only while holding jump", false));

    public Glide() {
        super("Glide", "Fall slowly", Category.MOVEMENT);
    }

    @Override
    public void onTick() {
        var p = mc.player;
        if (p.isOnGround() || p.isTouchingWater() || p.isInLava() || p.isGliding() || p.getAbilities().flying || p.isClimbing()) return;
        if (holdJump.isOn() && !mc.options.jumpKey.isPressed()) return;
        Vec3d v = p.getVelocity();
        if (v.y < -fallSpeed.get()) { p.setVelocity(v.x, -fallSpeed.get(), v.z); p.fallDistance = 0; }
    }
}
