package dev.nyx.module.render;

import dev.nyx.module.Category;
import dev.nyx.module.Module;
import dev.nyx.setting.BooleanSetting;
import dev.nyx.setting.NumberSetting;
import dev.nyx.util.InputUtil2;
import net.minecraft.client.option.KeyBinding;
import net.minecraft.util.math.MathHelper;
import net.minecraft.util.math.Vec3d;

/**
 * Detaches the camera from the player. The player stands still (movement keys are swallowed),
 * mouse and WASD/Space/Shift only move the camera. Purely client-side.
 * Hooks: CameraMixin (position/rotation + third-person render), EntityMixin (mouse look).
 */
public class Freecam extends Module {
    private final NumberSetting speed = add(new NumberSetting("Speed", "Blocks per tick", 1.0, 0.1, 5.0, 0.1));
    private final NumberSetting sprintMulti = add(new NumberSetting("Sprint Multi", "Speed multiplier while holding sprint", 2.5, 1.0, 5.0, 0.5));
    private final BooleanSetting resetOnEnable = add(new BooleanSetting("Reset On Enable", "Start at your eye position every time", true));

    public double x, y, z, prevX, prevY, prevZ;
    public float yaw, pitch;
    private boolean initialized;
    private Object lastWorld;

    public Freecam() {
        super("Freecam", "Fly the camera freely, the player stays still", Category.RENDER);
    }

    @Override
    protected void onEnable() {
        if (mc.player == null) { setEnabled(false); return; }
        if (resetOnEnable.isOn() || !initialized) {
            Vec3d eye = mc.player.getCameraPosVec(1f);
            x = prevX = eye.x; y = prevY = eye.y; z = prevZ = eye.z;
            yaw = mc.player.getYaw();
            pitch = mc.player.getPitch();
            initialized = true;
            lastWorld = mc.world;
        }
        releaseMovementKeys();
    }

    @Override
    protected void onDisable() {
        // give movement keys back their real state so you don't have to re-press them
        for (KeyBinding kb : movementKeys()) kb.setPressed(InputUtil2.isPhysicallyDown(kb));
    }

    @Override
    public void onTick() {
        if (lastWorld != mc.world) { // joined another world/server: don't fly from stale coordinates
            lastWorld = mc.world;
            Vec3d eye = mc.player.getCameraPosVec(1f);
            x = eye.x; y = eye.y; z = eye.z;
        }
        prevX = x; prevY = y; prevZ = z;
        if (mc.currentScreen == null) {
            boolean fwd = InputUtil2.isPhysicallyDown(mc.options.forwardKey);
            boolean back = InputUtil2.isPhysicallyDown(mc.options.backKey);
            boolean left = InputUtil2.isPhysicallyDown(mc.options.leftKey);
            boolean right = InputUtil2.isPhysicallyDown(mc.options.rightKey);
            boolean up = InputUtil2.isPhysicallyDown(mc.options.jumpKey);
            boolean down = InputUtil2.isPhysicallyDown(mc.options.sneakKey);
            boolean fast = InputUtil2.isPhysicallyDown(mc.options.sprintKey);

            double f = (fwd ? 1 : 0) - (back ? 1 : 0);
            double s = (left ? 1 : 0) - (right ? 1 : 0);
            double v = (up ? 1 : 0) - (down ? 1 : 0);
            double spd = speed.get() * (fast ? sprintMulti.get() : 1);

            double rad = Math.toRadians(yaw);
            double sin = Math.sin(rad), cos = Math.cos(rad);
            double len = Math.sqrt(f * f + s * s);
            if (len > 0) { f /= len; s /= len; }
            // forward = (-sin, cos), left = (cos, sin) in MC's yaw convention
            x += (-sin * f + cos * s) * spd;
            z += (cos * f + sin * s) * spd;
            y += v * spd;
        }
        releaseMovementKeys();
    }

    /** Called from the mouse-look mixin instead of rotating the player. */
    public void look(double dx, double dy) {
        yaw += (float) dx * 0.15f;
        pitch = MathHelper.clamp(pitch + (float) dy * 0.15f, -90f, 90f);
    }

    public double lerpX(float td) { return MathHelper.lerp(td, prevX, x); }
    public double lerpY(float td) { return MathHelper.lerp(td, prevY, y); }
    public double lerpZ(float td) { return MathHelper.lerp(td, prevZ, z); }

    private KeyBinding[] movementKeys() {
        var o = mc.options;
        return new KeyBinding[]{o.forwardKey, o.backKey, o.leftKey, o.rightKey, o.jumpKey, o.sneakKey, o.sprintKey};
    }

    /** Minecraft only re-presses a key on a new key event, so un-pressing it here freezes the player. */
    private void releaseMovementKeys() {
        for (KeyBinding kb : movementKeys()) kb.setPressed(false);
    }
}
