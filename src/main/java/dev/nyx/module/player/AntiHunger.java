package dev.nyx.module.player;

import dev.nyx.module.Category;
import dev.nyx.module.Module;
import net.minecraft.network.packet.Packet;
import net.minecraft.network.packet.c2s.play.ClientCommandC2SPacket;

/**
 * Saves hunger: the server is never told you started sprinting, so it bills you for walking instead.
 * You still sprint client-side. Hooked through PacketHooks.
 */
public class AntiHunger extends Module {
    public AntiHunger() {
        super("AntiHunger", "Sprint without the extra hunger", Category.PLAYER);
    }

    public boolean shouldCancel(Packet<?> packet) {
        return packet instanceof ClientCommandC2SPacket c && c.getMode() == ClientCommandC2SPacket.Mode.START_SPRINTING;
    }

    @Override
    protected void onDisable() {
        // re-sync: tell the server the real sprint state again
        var nh = mc.getNetworkHandler();
        if (nh != null && mc.player != null && mc.player.isSprinting())
            nh.sendPacket(new ClientCommandC2SPacket(mc.player, ClientCommandC2SPacket.Mode.START_SPRINTING));
    }
}
