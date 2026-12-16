package dev.nyx.module.client;

import dev.nyx.module.Category;
import dev.nyx.module.Module;
import dev.nyx.setting.BooleanSetting;
import dev.nyx.setting.ModeSetting;

public class HudModule extends Module {
    public final BooleanSetting watermark = add(new BooleanSetting("Watermark", "Client name in the corner", true));
    public final BooleanSetting arrayList = add(new BooleanSetting("ArrayList", "List of enabled modules", true));
    public final ModeSetting sort = add(new ModeSetting("Sort", "ArrayList order", "Length", "Length", "Alphabet"))
            .visibleWhen(arrayList::isOn);
    public final BooleanSetting suffixes = add(new BooleanSetting("Suffixes", "Show module info (mode etc.)", true))
            .visibleWhen(arrayList::isOn);
    public final BooleanSetting background = add(new BooleanSetting("Background", "Dark box behind the ArrayList", true))
            .visibleWhen(arrayList::isOn);
    public final BooleanSetting coords = add(new BooleanSetting("Coords", "XYZ + nether coords", true));
    public final BooleanSetting fps = add(new BooleanSetting("FPS", "Frames per second", true));
    public final BooleanSetting ping = add(new BooleanSetting("Ping", "Your latency", true));

    public HudModule() {
        super("HUD", "On-screen overlay", Category.CLIENT);
        setEnabled(true);
    }
}
