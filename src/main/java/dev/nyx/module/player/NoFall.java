package dev.nyx.module.player;

import dev.nyx.module.Category;
import dev.nyx.module.Module;
import dev.nyx.setting.NumberSetting;
import net.minecraft.network.packet.c2s.play.PlayerMoveC2SPacket;

/** Cancels fall damage by telling the server you're on the ground while falling. */
public class NoFall extends Module {
    private final NumberSetting minFall = add(new NumberSetting("Min Fall", "Start after falling this far", 2.5, 1.5, 10, 0.5));

    public NoFall() {
        super("NoFall", "No fall damage", Category.PLAYER);
    }

    @Override
    public void onTick() {
        var p = mc.player;
        if (p.isCreative() || p.isGliding() || p.getAbilities().flying || p.isTouchingWater()) return;
        if (p.getVelocity().y >= 0 || p.fallDistance < minFall.get()) return;
        var nh = mc.getNetworkHandler();
        if (nh == null) return;
        nh.sendPacket(new PlayerMoveC2SPacket.OnGroundOnly(true, p.horizontalCollision));
        p.fallDistance = 0;
    }
}
