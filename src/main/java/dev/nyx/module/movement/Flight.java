package dev.nyx.module.movement;

import dev.nyx.module.Category;
import dev.nyx.module.Module;
import dev.nyx.setting.ModeSetting;
import dev.nyx.setting.NumberSetting;
import dev.nyx.util.MoveUtil;
import net.minecraft.util.math.Vec3d;

/**
 * Client flight. Vanilla = creative-style flying, Velocity = hover and move with WASD/Space/Shift.
 * Servers without allow-flight will kick you for flying – meant for singleplayer / your own servers.
 */
public class Flight extends Module {
    private final ModeSetting mode = add(new ModeSetting("Mode", "", "Velocity", "Velocity", "Vanilla"));
    private final NumberSetting speed = add(new NumberSetting("Speed", "Horizontal speed (blocks/tick)", 1.0, 0.1, 5.0, 0.1));
    private final NumberSetting vSpeed = add(new NumberSetting("Vertical Speed", "Up/down speed (blocks/tick)", 0.6, 0.1, 3.0, 0.1))
            .visibleWhen(() -> mode.is("Velocity"));

    public Flight() {
        super("Flight", "Fly around", Category.MOVEMENT);
    }

    @Override
    public String getSuffix() { return mode.get(); }

    @Override
    public void onTick() {
        var p = mc.player;
        if (mode.is("Vanilla")) {
            p.getAbilities().allowFlying = true;
            p.getAbilities().flying = true;
            p.getAbilities().setFlySpeed(speed.getFloat() * 0.05f);
            return;
        }
        double y = 0;
        if (mc.options.jumpKey.isPressed()) y += vSpeed.get();
        if (mc.options.sneakKey.isPressed()) y -= vSpeed.get();
        Vec3d dir = MoveUtil.inputDirection();
        double s = dir == null ? 0 : speed.get();
        p.setVelocity(dir == null ? 0 : dir.x * s, y, dir == null ? 0 : dir.z * s);
        p.fallDistance = 0;
    }

    @Override
    protected void onDisable() {
        if (mc.player == null) return;
        var a = mc.player.getAbilities();
        boolean canFly = mc.player.isCreative() || mc.player.isSpectator();
        a.setFlySpeed(0.05f);
        if (!canFly) { a.flying = false; a.allowFlying = false; }
        mc.player.setVelocity(0, 0, 0);
    }
}
