package dev.nyx.module.movement;

import dev.nyx.module.Category;
import dev.nyx.module.Module;
import dev.nyx.setting.BooleanSetting;
import dev.nyx.setting.NumberSetting;
import dev.nyx.util.MoveUtil;
import net.minecraft.util.math.Vec3d;

/**
 * Instant direction changes: your velocity always points where your keys point,
 * at your normal walk/sprint speed – no sliding while vanilla momentum turns you around.
 * Plays nice with Sprint bhop (it never touches the jump tick or bhop air speed).
 */
public class Strafe extends Module {
    private final BooleanSetting instantStop = add(new BooleanSetting("Instant Stop", "Stop dead when you let go of the keys", true));
    private final BooleanSetting air = add(new BooleanSetting("In Air", "Also steer instantly mid-air (keeps current air speed)", true));
    private final NumberSetting speed = add(new NumberSetting("Speed", "Ground speed multiplier (1.0 = vanilla)", 1.0, 0.5, 2.0, 0.05));
    private final BooleanSetting noIce = add(new BooleanSetting("Pause On Ice", "Keep vanilla sliding on ice/slime", true));

    public Strafe() {
        super("Strafe", "Instant direction changes, no momentum", Category.MOVEMENT);
    }

    @Override
    public void onTick() {
        var p = mc.player;
        if (p.getAbilities().flying || p.isGliding() || p.isTouchingWater() || p.isInLava() || p.isClimbing()
                || p.hasVehicle() || mc.currentScreen != null) return;
        if (noIce.isOn() && slippery()) return;

        Vec3d dir = MoveUtil.inputDirection();
        if (p.isOnGround()) {
            if (p.getVelocity().y > 0.1) return; // a jump (bhop or manual) started this tick: leave its launch speed alone
            if (dir == null) {
                if (instantStop.isOn()) MoveUtil.setHorizontal(Vec3d.ZERO, 0);
                return;
            }
            MoveUtil.setHorizontal(dir, MoveUtil.groundSpeed() * MoveUtil.inputStrength() * speed.get());
        } else if (air.isOn() && dir != null) {
            // redirect only: the magnitude stays what vanilla (or bhop) gave you
            MoveUtil.setHorizontal(dir, Math.max(MoveUtil.horizontalSpeed(), 0.2));
        }
    }

    private boolean slippery() {
        var below = mc.world.getBlockState(mc.player.getBlockPos().down()).getBlock();
        return below.getSlipperiness() > 0.6f + 1e-3f;
    }
}
