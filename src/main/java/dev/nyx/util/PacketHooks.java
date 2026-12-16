package dev.nyx.util;

import dev.nyx.Nyx;
import dev.nyx.module.movement.Blink;
import dev.nyx.module.player.XCarry;
import net.minecraft.network.packet.Packet;

/** Outgoing packet filter, called from ClientCommonNetworkHandlerMixin before a packet is sent. */
public final class PacketHooks {
    /** True while modules re-send queued packets, so they are not caught again. */
    public static boolean bypass;

    private PacketHooks() {}

    /** @return true to cancel the packet */
    public static boolean onSend(Packet<?> packet) {
        if (bypass || Nyx.modules() == null) return false;
        Blink blink = Nyx.modules().get(Blink.class);
        if (blink != null && blink.isEnabled() && blink.capture(packet)) return true;
        dev.nyx.module.player.AntiHunger ah = Nyx.modules().get(dev.nyx.module.player.AntiHunger.class);
        if (ah != null && ah.isEnabled() && ah.shouldCancel(packet)) return true;
        XCarry xc = Nyx.modules().get(XCarry.class);
        return xc != null && xc.isEnabled() && xc.shouldCancel(packet);
    }
}
