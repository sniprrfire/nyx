package dev.nyx.module.client;

import dev.nyx.guard.GuardMode;
import dev.nyx.guard.ServerGuard;
import dev.nyx.module.Category;
import dev.nyx.module.Module;
import dev.nyx.setting.BooleanSetting;
import dev.nyx.setting.ModeSetting;

/**
 * Server Guard settings. Per server you choose Safe / Info / Open (".guard ..."), the rest uses these defaults.
 */
public class ServerGuardModule extends Module {
    private final ModeSetting defaultMode = add(new ModeSetting("New Servers", "Mode for servers you haven't set yet", "Safe", "Safe", "Info", "Open"));
    private final ModeSetting singleplayer = add(new ModeSetting("Singleplayer", "Mode in your own worlds", "Open", "Open", "Info", "Safe"));
    public final BooleanSetting badge = add(new BooleanSetting("HUD Badge", "Shows the mode next to the watermark", true));
    public final BooleanSetting riskDots = add(new BooleanSetting("Risk Dots", "Green / yellow / red dot on every module in the ClickGUI", true));
    private final BooleanSetting hint = add(new BooleanSetting("Join Hint", "Chat tip the first time you join a server", true));

    public ServerGuardModule() {
        super("ServerGuard", "Pauses risky modules on servers that don't allow them", Category.CLIENT);
        enabledByDefault();
    }

    public GuardMode defaultMode() { return GuardMode.parse(defaultMode.get()); }
    public GuardMode singleplayerMode() { return GuardMode.parse(singleplayer.get()); }
    public boolean hint() { return hint.isOn(); }

    @Override protected void onEnable() { ServerGuard.onToggle(true); }
    @Override protected void onDisable() { ServerGuard.onToggle(false); }
}
