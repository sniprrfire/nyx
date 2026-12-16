package dev.nyx.module.movement;

import dev.nyx.module.Category;
import dev.nyx.module.Module;
import dev.nyx.util.MoveUtil;

/** Jumps automatically at the very edge of a block – perfect parkour jumps. */
public class Parkour extends Module {
    public Parkour() {
        super("Parkour", "Auto-jump at block edges", Category.MOVEMENT);
    }

    @Override
    public void onTick() {
        var p = mc.player;
        if (!p.isOnGround() || p.isSneaking() || mc.options.jumpKey.isPressed() || !MoveUtil.moving()) return;
        // nothing under a slightly shrunk box half a block down = we are about to walk off the edge
        var box = p.getBoundingBox().offset(0, -0.5, 0).expand(-0.001, 0, -0.001);
        if (mc.world.isSpaceEmpty(p, box)) p.jump();
    }
}
