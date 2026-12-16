package dev.nyx.module.movement;

import dev.nyx.module.Category;
import dev.nyx.module.Module;
import dev.nyx.setting.BooleanSetting;
import dev.nyx.setting.NumberSetting;
import dev.nyx.util.MoveUtil;
import net.minecraft.util.math.Vec3d;

/** Boosts your jumps forward. Optionally turns itself off after one jump. */
public class LongJump extends Module {
    private final NumberSetting boost = add(new NumberSetting("Boost", "Horizontal speed at take-off (blocks/tick)", 0.8, 0.3, 3.0, 0.05));
    private final NumberSetting glide = add(new NumberSetting("Glide", "Slower fall while airborne (0 = off)", 0.0, 0.0, 0.9, 0.05));
    private final BooleanSetting once = add(new BooleanSetting("Disable After", "Turn off after one jump", false));

    private boolean wasOnGround, jumped;

    public LongJump() {
        super("LongJump", "Jump further", Category.MOVEMENT);
    }

    @Override
    public void onTick() {
        var p = mc.player;
        Vec3d v = p.getVelocity();
        if (wasOnGround && !p.isOnGround() && v.y > 0.3 && mc.options.jumpKey.isPressed()) {
            Vec3d dir = MoveUtil.inputDirection();
            if (dir != null) MoveUtil.setHorizontal(dir, boost.get());
            jumped = true;
        } else if (jumped && !p.isOnGround() && glide.get() > 0 && v.y < 0) {
            p.setVelocity(v.x, v.y * (1 - glide.get()), v.z);
        }
        if (jumped && p.isOnGround() && !wasOnGround) {
            jumped = false;
            if (once.isOn()) setEnabled(false);
        }
        wasOnGround = p.isOnGround();
    }
}
