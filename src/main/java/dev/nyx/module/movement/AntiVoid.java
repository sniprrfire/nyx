package dev.nyx.module.movement;

import dev.nyx.module.Category;
import dev.nyx.module.Module;
import dev.nyx.setting.ModeSetting;
import net.minecraft.util.math.Vec3d;

/** Stops you from falling into the void (End islands, Skyblock...). */
public class AntiVoid extends Module {
    private final ModeSetting mode = add(new ModeSetting("Mode", "Hover = stop and float, Bounce = jump back up", "Hover", "Hover", "Bounce"));

    public AntiVoid() {
        super("AntiVoid", "Prevents falling into the void", Category.MOVEMENT);
    }

    @Override public String getSuffix() { return mode.get(); }

    @Override
    public void onTick() {
        var p = mc.player;
        int bottom = mc.world.getBottomY();
        if (p.getY() > bottom || p.getAbilities().flying) return;
        Vec3d v = p.getVelocity();
        if (mode.is("Hover")) {
            p.setVelocity(v.x, 0, v.z);
            p.fallDistance = 0;
            if (mc.options.jumpKey.isPressed()) p.setVelocity(v.x, 0.42, v.z);
        } else {
            p.setVelocity(v.x, 1.2, v.z);
            p.fallDistance = 0;
        }
    }
}
