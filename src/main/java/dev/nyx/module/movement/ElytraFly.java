package dev.nyx.module.movement;

import dev.nyx.module.Category;
import dev.nyx.module.Module;
import dev.nyx.setting.BooleanSetting;
import dev.nyx.setting.NumberSetting;
import net.minecraft.util.math.Vec3d;

/** Firework-free elytra boost: accelerates you where you look while gliding. */
public class ElytraFly extends Module {
    private final NumberSetting maxSpeed = add(new NumberSetting("Max Speed", "Top speed (blocks/tick, 1 = 20 b/s)", 1.8, 0.5, 5.0, 0.1));
    private final NumberSetting accel = add(new NumberSetting("Acceleration", "Speed added per tick", 0.08, 0.01, 0.5, 0.01));
    private final BooleanSetting keysVertical = add(new BooleanSetting("Space/Shift", "Space = up, Shift = down while gliding", true));
    private final BooleanSetting hover = add(new BooleanSetting("No Drop", "Cancel gravity while not pressing anything", false));

    public ElytraFly() {
        super("ElytraFly", "Boosts elytra flight without fireworks", Category.MOVEMENT);
    }

    @Override
    public String getSuffix() { return maxSpeed.display(); }

    @Override
    public void onTick() {
        var p = mc.player;
        if (!p.isGliding()) return;
        Vec3d look = p.getRotationVector();
        Vec3d v = p.getVelocity();
        boolean forward = mc.options.forwardKey.isPressed();
        if (forward) v = v.add(look.multiply(accel.get()));

        if (keysVertical.isOn()) {
            if (mc.options.jumpKey.isPressed()) v = new Vec3d(v.x, Math.max(v.y, 0) + accel.get(), v.z);
            else if (mc.options.sneakKey.isPressed()) v = new Vec3d(v.x, v.y - accel.get(), v.z);
        }
        if (hover.isOn() && !mc.options.jumpKey.isPressed() && !mc.options.sneakKey.isPressed() && v.y < 0)
            v = new Vec3d(v.x, 0, v.z);

        double len = v.length();
        if (len > maxSpeed.get()) v = v.multiply(maxSpeed.get() / len);
        p.setVelocity(v);
    }
}
