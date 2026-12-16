package dev.nyx.module.movement;

import dev.nyx.module.Category;
import dev.nyx.module.Module;
import dev.nyx.setting.NumberSetting;
import dev.nyx.util.MoveUtil;

/** Climb walls by walking into them. */
public class Spider extends Module {
    private final NumberSetting speed = add(new NumberSetting("Speed", "Climb speed (blocks/tick)", 0.2, 0.05, 1.0, 0.05));

    public Spider() {
        super("Spider", "Climb up walls", Category.MOVEMENT);
    }

    @Override
    public void onTick() {
        var p = mc.player;
        if (!p.horizontalCollision || !MoveUtil.moving() || p.isSneaking()) return;
        var v = p.getVelocity();
        if (v.y < speed.get()) p.setVelocity(v.x, speed.get(), v.z);
        p.fallDistance = 0;
    }
}
