package dev.nyx.module.combat;

import dev.nyx.module.Category;
import dev.nyx.module.Module;
import dev.nyx.setting.ModeSetting;
import dev.nyx.setting.NumberSetting;
import net.minecraft.util.math.Vec3d;

/**
 * Knockback control.
 * Reduce: scales the knockback you receive. Jump Reset: jumps the moment you get hit (legit technique,
 * cancels part of the knockback without touching your velocity).
 */
public class Velocity extends Module {
    private final ModeSetting mode = add(new ModeSetting("Mode", "", "Reduce", "Reduce", "Jump Reset"));
    private final NumberSetting horizontal = add(new NumberSetting("Horizontal", "% of horizontal knockback kept", 60, 0, 100, 5))
            .visibleWhen(() -> mode.is("Reduce"));
    private final NumberSetting vertical = add(new NumberSetting("Vertical", "% of vertical knockback kept", 100, 0, 100, 5))
            .visibleWhen(() -> mode.is("Reduce"));
    private final NumberSetting chance = add(new NumberSetting("Chance", "% of hits affected", 100, 0, 100, 5));

    private int lastHurt, window;
    private Vec3d lastVel = Vec3d.ZERO;

    public Velocity() {
        super("Velocity", "Reduces or resets knockback", Category.COMBAT);
    }

    @Override
    public String getSuffix() { return mode.is("Reduce") ? horizontal.getInt() + "% " + vertical.getInt() + "%" : "Jump"; }

    @Override
    public void onTick() {
        var p = mc.player;
        boolean hit = p.hurtTime > lastHurt; // hurtTime jumps up when damage arrives
        lastHurt = p.hurtTime;
        if (hit && Math.random() * 100 < chance.get()) window = 2; // velocity packet may land this or next tick

        if (window > 0) {
            window--;
            if (mode.is("Jump Reset")) {
                if (p.isOnGround()) { p.jump(); window = 0; }
            } else {
                Vec3d v = p.getVelocity();
                double h0 = Math.hypot(lastVel.x, lastVel.z), h1 = Math.hypot(v.x, v.z);
                if (h1 > h0 + 0.05 || v.y > lastVel.y + 0.1) { // knockback just landed
                    double h = horizontal.get() / 100, vy = vertical.get() / 100;
                    p.setVelocity(v.x * h, v.y > 0 ? v.y * vy : v.y, v.z * h);
                    window = 0;
                }
            }
        }
        lastVel = p.getVelocity();
    }

    @Override
    protected void onEnable() { lastHurt = 0; window = 0; lastVel = Vec3d.ZERO; }
}
