package dev.nyx.module.movement;

import dev.nyx.Nyx;
import dev.nyx.module.Category;
import dev.nyx.module.Module;
import dev.nyx.module.render.Freecam;
import dev.nyx.setting.BooleanSetting;
import dev.nyx.setting.ModeSetting;
import dev.nyx.setting.NumberSetting;
import net.minecraft.util.math.Vec3d;

/**
 * Sprint + optional bhop.
 * Omni: keeps sprinting in every direction (ClientPlayerEntityMixin stops vanilla from cancelling it).
 * Bhop: jumps automatically and launches you in the direction you are *moving* (not where you look),
 * at a speed you choose – so strafing and backwards bhops keep full sprint speed.
 */
public class Sprint extends Module {
    private final ModeSetting mode = add(new ModeSetting("Mode", "Legit = only forward, Omni = all directions", "Omni", "Legit", "Omni"));
    private final BooleanSetting bhop = add(new BooleanSetting("Bhop", "Jump automatically while moving", false));
    private final ModeSetting bhopSpeedMode = add(new ModeSetting("Bhop Speed", "Vanilla = normal sprint jump, Custom = set it yourself", "Custom", "Vanilla", "Custom"))
            .visibleWhen(bhop::isOn);
    private final NumberSetting speed = add(new NumberSetting("Speed", "Bhop speed (1.0 = vanilla sprint jump)", 1.0, 0.5, 3.0, 0.05))
            .visibleWhen(() -> bhop.isOn() && bhopSpeedMode.is("Custom"));
    private final BooleanSetting airStrafe = add(new BooleanSetting("Air Strafe", "Steer freely mid-air, keeps your speed", true))
            .visibleWhen(bhop::isOn);
    // new name on purpose: old configs saved "Bhop Forward Only" = true, which blocked back/left/right hops
    private final ModeSetting bhopDirs = add(new ModeSetting("Bhop Directions", "Which inputs trigger bhop", "All", "All", "Forward"))
            .visibleWhen(bhop::isOn);
    private final BooleanSetting bhopNoLiquid = add(new BooleanSetting("Bhop Not In Water", "Pause bhop in water/lava", true))
            .visibleWhen(bhop::isOn);

    /** Horizontal speed (blocks/tick) of a vanilla sprint jump at base movement speed. */
    private static final double VANILLA_JUMP_SPEED = 0.6125;
    private static final double BASE_SPRINT_ATTR = 0.13;

    public Sprint() {
        super("Sprint", "Sprints automatically", Category.MOVEMENT);
    }

    @Override
    public String getSuffix() {
        if (!bhop.isOn()) return mode.get();
        return mode.get() + " Bhop" + (bhopSpeedMode.is("Custom") ? " " + speed.display() : "");
    }

    /** Used by ClientPlayerEntityMixin: true while vanilla should NOT cancel sideways/backwards sprint. */
    public boolean omniActive() {
        if (!isEnabled() || !mode.is("Omni") || mc.player == null) return false;
        var p = mc.player;
        return moving() && !p.isSneaking() && p.getHungerManager().getFoodLevel() > 6 && !p.isTouchingWater() && !frozen();
    }

    private boolean frozen() {
        Freecam fc = Nyx.modules().get(Freecam.class);
        return fc != null && fc.isEnabled();
    }

    private boolean moving() { return dev.nyx.util.MoveUtil.moving(); }

    @Override
    public void onTick() {
        var p = mc.player;
        if (frozen()) return;

        boolean forward = mc.options.forwardKey.isPressed();
        boolean canSprint = !p.isSneaking() && !p.horizontalCollision && p.getHungerManager().getFoodLevel() > 6;
        if (canSprint && (mode.is("Omni") ? moving() : forward)) p.setSprinting(true);

        if (!bhop.isOn()) return;
        boolean wantHop = (bhopDirs.is("Forward") ? forward : moving())
                && !(bhopNoLiquid.isOn() && (p.isTouchingWater() || p.isInLava()))
                && !p.isSneaking() && !p.isClimbing() && !p.getAbilities().flying && !p.isGliding();
        if (!wantHop) return;

        if (p.isOnGround()) {
            if (!mc.options.jumpKey.isPressed()) p.jump();
            Vec3d dir = inputDirection();
            if (dir != null) {
                double s = bhopSpeedMode.is("Custom") ? targetSpeed() : Math.max(horizontalSpeed(), targetVanilla());
                setHorizontal(dir, s);
            }
        } else if (airStrafe.isOn()) {
            Vec3d dir = inputDirection();
            if (dir != null) setHorizontal(dir, horizontalSpeed()); // redirect, keep magnitude
        }
    }

    /** Vanilla-equivalent jump speed scaled by speed effects / attributes. */
    private double targetVanilla() {
        double attr = mc.player.getMovementSpeed();
        double scale = attr / BASE_SPRINT_ATTR;
        return VANILLA_JUMP_SPEED * 0.5 * Math.max(1, scale); // ~0.31 b/t start speed, grows with Speed potions
    }

    private double targetSpeed() { return targetVanilla() * speed.get(); }

    private double horizontalSpeed() { return dev.nyx.util.MoveUtil.horizontalSpeed(); }

    private Vec3d inputDirection() { return dev.nyx.util.MoveUtil.inputDirection(); }

    private void setHorizontal(Vec3d dir, double s) { dev.nyx.util.MoveUtil.setHorizontal(dir, s); }

    @Override
    protected void onDisable() {
        if (mc.player != null && !mc.options.sprintKey.isPressed()) mc.player.setSprinting(false);
    }
}
