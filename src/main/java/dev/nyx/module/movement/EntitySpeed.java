package dev.nyx.module.movement;

import dev.nyx.module.Category;
import dev.nyx.module.Module;
import dev.nyx.setting.BooleanSetting;
import dev.nyx.setting.NumberSetting;
import dev.nyx.util.MoveUtil;
import net.minecraft.entity.Entity;
import net.minecraft.entity.vehicle.AbstractBoatEntity;

/** Makes ridden animals (horses, pigs, striders, camels...) move at a set speed in the direction you steer. */
public class EntitySpeed extends Module {
    private final NumberSetting speed = add(new NumberSetting("Speed", "Blocks per tick", 0.6, 0.1, 3.0, 0.05));
    private final BooleanSetting onlyGround = add(new BooleanSetting("Only On Ground", "", false));

    public EntitySpeed() {
        super("EntitySpeed", "Faster mounts", Category.MOVEMENT);
    }

    @Override
    public void onTick() {
        Entity v = mc.player.getVehicle();
        if (v == null || v instanceof AbstractBoatEntity) return; // boats: use BoatFly
        if (onlyGround.isOn() && !v.isOnGround()) return;
        var dir = MoveUtil.inputDirection();
        if (dir == null) return;
        var vel = v.getVelocity();
        v.setVelocity(dir.x * speed.get(), vel.y, dir.z * speed.get());
    }
}
