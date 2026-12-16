package dev.nyx.module.movement;

import dev.nyx.module.Category;
import dev.nyx.module.Module;
import dev.nyx.setting.NumberSetting;
import dev.nyx.util.MoveUtil;
import net.minecraft.entity.Entity;
import net.minecraft.entity.vehicle.AbstractBoatEntity;
import net.minecraft.util.math.Vec3d;

/** Fly with a boat (or any ridden entity): WASD to move, Space up, Ctrl/Sprint down. Most servers kick for this. */
public class BoatFly extends Module {
    private final NumberSetting speed = add(new NumberSetting("Speed", "Horizontal speed", 1.0, 0.1, 5.0, 0.1));
    private final NumberSetting vSpeed = add(new NumberSetting("Vertical", "Up/down speed", 0.5, 0.1, 3.0, 0.1));
    private final NumberSetting fall = add(new NumberSetting("Glide", "Downward drift when idle", 0.0, 0.0, 0.2, 0.01));

    public BoatFly() {
        super("BoatFly", "Fly with boats", Category.MOVEMENT);
    }

    @Override
    public void onTick() {
        Entity v = mc.player.getVehicle();
        if (!(v instanceof AbstractBoatEntity)) return;
        v.setYaw(mc.player.getYaw());
        Vec3d dir = MoveUtil.inputDirection();
        double x = 0, z = 0;
        if (dir != null) { x = dir.x * speed.get(); z = dir.z * speed.get(); }
        double y = -fall.get();
        if (mc.options.jumpKey.isPressed()) y = vSpeed.get();
        else if (mc.options.sprintKey.isPressed()) y = -vSpeed.get();
        v.setVelocity(x, y, z);
    }
}
