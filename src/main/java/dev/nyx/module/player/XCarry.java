package dev.nyx.module.player;

import dev.nyx.module.Category;
import dev.nyx.module.Module;
import net.minecraft.network.packet.Packet;
import net.minecraft.network.packet.c2s.play.CloseHandledScreenC2SPacket;

/**
 * Lets you keep items in the 2×2 crafting grid as extra storage: the "inventory closed" packet is never sent,
 * so the server doesn't drop them back into your inventory. Turning it off sends the close and returns them.
 */
public class XCarry extends Module {
    public XCarry() {
        super("XCarry", "Store items in your crafting grid", Category.PLAYER);
    }

    public boolean shouldCancel(Packet<?> packet) {
        return packet instanceof CloseHandledScreenC2SPacket c && mc.player != null && c.getSyncId() == mc.player.playerScreenHandler.syncId;
    }

    @Override
    protected void onDisable() {
        var nh = mc.getNetworkHandler();
        if (nh != null && mc.player != null) nh.sendPacket(new CloseHandledScreenC2SPacket(mc.player.playerScreenHandler.syncId));
    }
}
