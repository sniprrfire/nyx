package dev.nyx.module.movement;

import dev.nyx.module.Category;
import dev.nyx.module.Module;
import dev.nyx.setting.NumberSetting;
import dev.nyx.util.HoleUtil;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.math.Vec3d;

/** Pulls you into a safe hole when you walk over one (crystal PvP). */
public class Anchor extends Module {
    private final NumberSetting depth = add(new NumberSetting("Max Height", "How far above a hole it still pulls", 4, 1, 10, 1));
    private final NumberSetting pull = add(new NumberSetting("Pull Speed", "", 0.4, 0.1, 1.5, 0.05));

    public Anchor() {
        super("Anchor", "Pulls you into holes", Category.MOVEMENT);
    }

    @Override
    public void onTick() {
        var p = mc.player;
        if (p.isOnGround() || p.getAbilities().flying || p.isGliding() || mc.options.jumpKey.isPressed()) return;
        BlockPos base = p.getBlockPos();
        for (int i = 0; i <= depth.getInt(); i++) {
            BlockPos hole = base.down(i);
            if (i > 0 && !mc.world.getBlockState(hole.up()).isAir()) return; // something solid in between
            if (HoleUtil.holeType(hole, false) == 0) continue;
            double cx = hole.getX() + 0.5, cz = hole.getZ() + 0.5;
            Vec3d v = p.getVelocity();
            double dx = cx - p.getX(), dz = cz - p.getZ();
            p.setVelocity(Math.abs(dx) < 0.05 ? 0 : dx * 0.5, Math.min(v.y, -pull.get()), Math.abs(dz) < 0.05 ? 0 : dz * 0.5);
            return;
        }
    }
}
