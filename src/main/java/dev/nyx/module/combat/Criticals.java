package dev.nyx.module.combat;

import dev.nyx.module.Category;
import dev.nyx.module.Module;
import dev.nyx.setting.BooleanSetting;
import dev.nyx.setting.ModeSetting;
import net.minecraft.entity.Entity;
import net.minecraft.entity.LivingEntity;
import net.minecraft.entity.decoration.EndCrystalEntity;
import net.minecraft.network.packet.c2s.play.PlayerMoveC2SPacket;

/**
 * Turns ground hits into critical hits.
 * Packet: sends two tiny "in the air" position packets right before the attack (no visible jump).
 * Jump: a real mini jump; the next hit while falling crits naturally.
 */
public class Criticals extends Module {
    private final ModeSetting mode = add(new ModeSetting("Mode", "How to get the crit", "Packet", "Packet", "Jump"));
    private final BooleanSetting onlyLiving = add(new BooleanSetting("Only Living", "Skip crystals, item frames...", true));

    public Criticals() {
        super("Criticals", "Makes your hits critical hits", Category.COMBAT);
    }

    @Override public String getSuffix() { return mode.get(); }

    @Override
    public void onPreAttack(Entity target) {
        var p = mc.player;
        if (p == null || target instanceof EndCrystalEntity) return;
        if (onlyLiving.isOn() && !(target instanceof LivingEntity)) return;
        if (!p.isOnGround() || p.isTouchingWater() || p.isInLava() || p.isClimbing() || p.hasVehicle() || p.getAbilities().flying) return;

        if (mode.is("Jump")) {
            p.jump();
            return;
        }
        double x = p.getX(), y = p.getY(), z = p.getZ();
        boolean hc = p.horizontalCollision;
        var nh = mc.getNetworkHandler();
        if (nh == null) return;
        nh.sendPacket(new PlayerMoveC2SPacket.PositionAndOnGround(x, y + 0.0625, z, false, hc));
        nh.sendPacket(new PlayerMoveC2SPacket.PositionAndOnGround(x, y, z, false, hc));
    }
}
