package dev.nyx.module.movement;

import dev.nyx.module.Category;
import dev.nyx.module.Module;
import dev.nyx.setting.NumberSetting;
import net.minecraft.util.math.Vec3d;

/** Multiplies your jump height. */
public class HighJump extends Module {
    private final NumberSetting multiplier = add(new NumberSetting("Multiplier", "Jump velocity multiplier", 1.5, 1.1, 5.0, 0.1));

    private boolean wasOnGround;

    public HighJump() {
        super("HighJump", "Jump higher", Category.MOVEMENT);
    }

    @Override public String getSuffix() { return String.format("%.1fx", multiplier.get()); }

    @Override
    public void onTick() {
        var p = mc.player;
        Vec3d v = p.getVelocity();
        // the tick you leave the ground with upward speed = you just jumped
        if (wasOnGround && !p.isOnGround() && v.y > 0.3 && mc.options.jumpKey.isPressed())
            p.setVelocity(v.x, v.y * multiplier.get(), v.z);
        wasOnGround = p.isOnGround();
    }
}
