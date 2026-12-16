package dev.nyx.module.movement;

import dev.nyx.module.Category;
import dev.nyx.module.Module;
import dev.nyx.setting.BooleanSetting;
import dev.nyx.setting.NumberSetting;
import dev.nyx.util.PacketHooks;
import dev.nyx.util.Projection;
import net.minecraft.client.gui.DrawContext;
import net.minecraft.network.packet.Packet;
import net.minecraft.network.packet.c2s.play.PlayerMoveC2SPacket;
import net.minecraft.util.math.Box;

import java.util.ArrayList;
import java.util.List;

/**
 * Holds back your movement packets: to the server you stand still, then you "teleport" when you turn it off.
 * Shows a box where the server still thinks you are.
 */
public class Blink extends Module {
    private final BooleanSetting allPackets = add(new BooleanSetting("All Packets", "Hold every packet, not just movement", false));
    private final NumberSetting maxPackets = add(new NumberSetting("Auto Release", "Release after this many packets (0 = never)", 0, 0, 500, 10));
    private final BooleanSetting cancel = add(new BooleanSetting("Cancel On Off", "Throw the packets away instead (rubberband back)", false));

    private final List<Packet<?>> queue = new ArrayList<>();
    private Box ghost;

    public Blink() {
        super("Blink", "Delays your movement packets", Category.MOVEMENT);
    }

    @Override public String getSuffix() { return String.valueOf(queue.size()); }
    @Override public boolean rendersWorld() { return true; }

    @Override
    protected void onEnable() {
        queue.clear();
        ghost = inGame() ? mc.player.getBoundingBox() : null;
    }

    /** Called from PacketHooks (render/main thread). @return true if the packet was queued. */
    public boolean capture(Packet<?> packet) {
        if (!allPackets.isOn() && !(packet instanceof PlayerMoveC2SPacket)) return false;
        queue.add(packet);
        return true;
    }

    @Override
    public void onTick() {
        if (maxPackets.getInt() > 0 && queue.size() >= maxPackets.getInt()) {
            flush();
            ghost = mc.player.getBoundingBox();
        }
    }

    private void flush() {
        var nh = mc.getNetworkHandler();
        if (nh != null) {
            PacketHooks.bypass = true;
            try { for (Packet<?> p : queue) nh.sendPacket(p); }
            finally { PacketHooks.bypass = false; }
        }
        queue.clear();
    }

    @Override
    protected void onDisable() {
        if (cancel.isOn() || !inGame()) queue.clear(); else flush();
        ghost = null;
    }

    @Override
    public void onWorldOverlay(DrawContext ctx, float td, int sw, int sh) {
        if (ghost != null) Projection.box3D(ctx, ghost, 1.5f, 0xFF66CCFF);
    }
}
