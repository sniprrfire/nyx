package dev.nyx.module.render;

import dev.nyx.module.Category;
import dev.nyx.module.Module;
import dev.nyx.setting.BooleanSetting;
import dev.nyx.setting.NumberSetting;
import dev.nyx.util.TpsTracker;
import net.minecraft.client.gui.DrawContext;

/** Server address, ping, players online, server brand and estimated TPS. */
public class ServerInfo extends Module {
    private final NumberSetting xPos = add(new NumberSetting("X", "", 4, 0, 800, 1));
    private final NumberSetting yPos = add(new NumberSetting("Y", "", 100, 0, 500, 1));
    private final BooleanSetting address = add(new BooleanSetting("Address", "", true));
    private final BooleanSetting brand = add(new BooleanSetting("Brand", "Server software (Paper, Fabric...)", true));
    private final BooleanSetting tps = add(new BooleanSetting("TPS", "Estimated server ticks per second", true));
    private final BooleanSetting background = add(new BooleanSetting("Background", "", true));

    public ServerInfo() {
        super("ServerInfo", "Server, ping, players and TPS", Category.RENDER);
    }

    private String[] cached;
    private long nextUpdate;

    @Override
    public void onHud(DrawContext ctx, float td) {
        var nh = mc.getNetworkHandler();
        if (nh == null) return;
        long now = System.currentTimeMillis();
        if (cached != null && now < nextUpdate) {
            HudText.box(ctx, xPos.getInt(), yPos.getInt(), background.isOn(), cached);
            return;
        }
        nextUpdate = now + 250;
        String addr = mc.getCurrentServerEntry() != null ? mc.getCurrentServerEntry().address : "Singleplayer";
        var me = nh.getPlayerListEntry(mc.player.getUuid());
        String ping = me != null ? "Ping " + me.getLatency() + "ms" : null;
        String players = "Players " + nh.getPlayerList().size();
        float t = TpsTracker.tps();
        String tpsLine = tps.isOn() ? "TPS " + (t < 0 ? "..." : String.format("%.1f", t)) : null;
        String b = brand.isOn() && nh.getBrand() != null ? "Brand " + nh.getBrand() : null;
        cached = new String[]{address.isOn() ? "Server " + addr : null, ping, players, tpsLine, b};
        HudText.box(ctx, xPos.getInt(), yPos.getInt(), background.isOn(), cached);
    }
}
