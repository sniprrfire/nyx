package dev.nyx.module.player;

import dev.nyx.module.Category;
import dev.nyx.module.Module;
import dev.nyx.setting.NumberSetting;
import net.minecraft.client.gui.screen.DisconnectedScreen;
import net.minecraft.client.gui.screen.TitleScreen;
import net.minecraft.client.gui.screen.multiplayer.ConnectScreen;
import net.minecraft.client.gui.screen.multiplayer.MultiplayerScreen;
import net.minecraft.client.network.ServerAddress;
import net.minecraft.client.network.ServerInfo;

/** Rejoins the last server automatically a few seconds after you get disconnected. */
public class AutoReconnect extends Module {
    private final NumberSetting delay = add(new NumberSetting("Delay", "Seconds before reconnecting", 5, 1, 60, 1));
    private final NumberSetting maxTries = add(new NumberSetting("Max Tries", "0 = unlimited", 0, 0, 50, 1));

    private ServerInfo last;
    private int timer = -1, tries;

    public AutoReconnect() {
        super("AutoReconnect", "Reconnects after a disconnect", Category.PLAYER);
    }

    @Override public String getSuffix() { return timer > 0 ? String.valueOf(timer / 20 + 1) : null; }

    @Override
    public void onClientTick() {
        if (mc.world != null) {
            ServerInfo cur = mc.getCurrentServerEntry();
            if (cur != null) last = cur;
            timer = -1;
            if (mc.player != null && mc.player.age > 200) tries = 0; // stayed connected: reset the counter
            return;
        }
        if (!(mc.currentScreen instanceof DisconnectedScreen) || last == null) { timer = -1; return; }
        if (maxTries.getInt() > 0 && tries >= maxTries.getInt()) return;
        if (timer < 0) { timer = delay.getInt() * 20; return; }
        if (--timer > 0) return;
        timer = -1;
        tries++;
        ConnectScreen.connect(new MultiplayerScreen(new TitleScreen()), mc, ServerAddress.parse(last.address), last, false, null);
    }
}
