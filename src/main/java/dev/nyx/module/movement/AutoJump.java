package dev.nyx.module.movement;

import dev.nyx.module.Category;
import dev.nyx.module.Module;
import dev.nyx.setting.BooleanSetting;
import dev.nyx.util.MoveUtil;

/** Jumps automatically whenever you're on the ground (and moving, if set). */
public class AutoJump extends Module {
    private final BooleanSetting onlyMoving = add(new BooleanSetting("Only Moving", "", true));
    private final BooleanSetting onlySprinting = add(new BooleanSetting("Only Sprinting", "", false));

    public AutoJump() {
        super("AutoJump", "Jumps for you", Category.MOVEMENT);
    }

    @Override
    public void onTick() {
        var p = mc.player;
        if (!p.isOnGround() || p.isSneaking() || mc.currentScreen != null) return;
        if (onlyMoving.isOn() && !MoveUtil.moving()) return;
        if (onlySprinting.isOn() && !p.isSprinting()) return;
        p.jump();
    }
}
