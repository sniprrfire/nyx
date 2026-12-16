package dev.nyx.module.client;

import dev.nyx.module.Category;
import dev.nyx.module.Module;
import dev.nyx.setting.BooleanSetting;
import dev.nyx.setting.ModeSetting;
import dev.nyx.setting.NumberSetting;

/** Glass toast notifications (module toggles and other client events). */
public class Notifications extends Module {
    private final BooleanSetting toggles = add(new BooleanSetting("Module Toggles", "A toast when you turn a module on/off", true));
    private final BooleanSetting clientMods = add(new BooleanSetting("Client Modules", "Also for ClickGUI, HUD...", false));
    private final NumberSetting duration = add(new NumberSetting("Duration", "Seconds a toast stays", 2.0, 0.5, 8.0, 0.25));
    private final NumberSetting max = add(new NumberSetting("Max Toasts", "", 5, 1, 10, 1));
    private final ModeSetting position = add(new ModeSetting("Position", "", "Bottom Right", "Bottom Right", "Top Right"));

    public Notifications() {
        super("Notifications", "Glass toasts for module toggles", Category.CLIENT);
        enabledByDefault();
    }

    public boolean toggles() { return toggles.isOn(); }
    public boolean clientModules() { return clientMods.isOn(); }
    public long durationMs() { return (long) (duration.get() * 1000); }
    public int max() { return max.getInt(); }
    public boolean top() { return position.is("Top Right"); }
}
