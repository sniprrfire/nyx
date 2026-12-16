package dev.nyx.util;

import net.minecraft.client.MinecraftClient;
import net.minecraft.util.math.Vec2f;
import net.minecraft.util.math.Vec3d;

/** Shared movement helpers (input direction, speeds). */
public final class MoveUtil {
    private static final MinecraftClient mc = MinecraftClient.getInstance();

    /** Steady-state ground speed (blocks/tick) per point of movement speed attribute: 0.1 walk -> 0.216, 0.13 sprint -> 0.281. */
    public static final double GROUND_FACTOR = 2.158;

    private MoveUtil() {}

    public static boolean anyMoveKey() {
        var o = mc.options;
        return o.forwardKey.isPressed() || o.backKey.isPressed() || o.leftKey.isPressed() || o.rightKey.isPressed();
    }

    public static boolean moving() {
        return mc.player.input.getMovementInput().lengthSquared() > 1e-4 || anyMoveKey();
    }

    /** Raw -1..1 input (x = left+, y = forward+), from the processed input or the keys as fallback. */
    private static Vec2f rawInput() {
        Vec2f in = mc.player.input.getMovementInput();
        if (in.lengthSquared() > 1e-4) return in;
        var o = mc.options;
        float f = (o.forwardKey.isPressed() ? 1 : 0) - (o.backKey.isPressed() ? 1 : 0);
        float s = (o.leftKey.isPressed() ? 1 : 0) - (o.rightKey.isPressed() ? 1 : 0);
        return new Vec2f(s, f);
    }

    /** How hard the player is pushing the stick, 0..1 (sneaking/using items lower it in vanilla). */
    public static double inputStrength() {
        Vec2f in = mc.player.input.getMovementInput();
        if (in.lengthSquared() > 1e-4) return Math.min(1, Math.sqrt(in.lengthSquared()));
        return anyMoveKey() ? 1 : 0;
    }

    /** World-space unit vector of the WASD input, or null with no input. */
    public static Vec3d inputDirection() { return inputDirection(mc.player.getYaw()); }

    /** Same, but relative to an arbitrary yaw (e.g. a detached camera). */
    public static Vec3d inputDirection(float yawDeg) {
        Vec2f in = rawInput();
        if (in.lengthSquared() < 1e-4) return null;
        double yaw = Math.toRadians(yawDeg);
        double fx = -Math.sin(yaw), fz = Math.cos(yaw);  // forward
        double lx = Math.cos(yaw), lz = Math.sin(yaw);   // left
        double x = fx * in.y + lx * in.x, z = fz * in.y + lz * in.x;
        double len = Math.sqrt(x * x + z * z);
        return len < 1e-6 ? null : new Vec3d(x / len, 0, z / len);
    }

    public static double horizontalSpeed() {
        Vec3d v = mc.player.getVelocity();
        return Math.sqrt(v.x * v.x + v.z * v.z);
    }

    public static void setHorizontal(Vec3d dir, double speed) {
        Vec3d v = mc.player.getVelocity();
        mc.player.setVelocity(dir.x * speed, v.y, dir.z * speed);
    }

    /** Vanilla steady-state ground speed right now (walk/sprint, Speed/Slowness effects). */
    public static double groundSpeed() {
        return mc.player.getMovementSpeed() * GROUND_FACTOR;
    }
}
