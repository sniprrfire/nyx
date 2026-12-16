package dev.nyx.module.movement;

import dev.nyx.module.Category;
import dev.nyx.module.Module;
import dev.nyx.setting.BooleanSetting;
import dev.nyx.setting.NumberSetting;
import net.minecraft.util.math.Vec3d;

/** Lets you jump again while in the air (each new press of the jump key). */
public class AirJump extends Module {
    private final NumberSetting maxJumps = add(new NumberSetting("Max Jumps", "Air jumps before landing (0 = unlimited)", 0, 0, 10, 1));
    private final BooleanSetting hold = add(new BooleanSetting("Hold", "Holding jump keeps going up (like Flight)", false));

    private boolean wasPressed;
    private int used;

    public AirJump() {
        super("AirJump", "Jump in mid air", Category.MOVEMENT);
    }

    @Override
    public void onTick() {
        var p = mc.player;
        boolean pressed = mc.options.jumpKey.isPressed();
        if (p.isOnGround()) used = 0;
        boolean trigger = hold.isOn() ? pressed : (pressed && !wasPressed);
        wasPressed = pressed;
        if (!trigger || p.isOnGround() || p.isTouchingWater() || p.isInLava() || p.getAbilities().flying || p.isGliding()) return;
        if (maxJumps.getInt() > 0 && used >= maxJumps.getInt()) return;
        if (hold.isOn() && p.getVelocity().y > 0.2) return;
        Vec3d v = p.getVelocity();
        p.setVelocity(v.x, 0.42, v.z);
        p.fallDistance = 0;
        used++;
    }
}
