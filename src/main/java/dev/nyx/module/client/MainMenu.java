package dev.nyx.module.client;

import dev.nyx.gui.menu.NyxMainMenu;
import dev.nyx.module.Category;
import dev.nyx.module.Module;
import dev.nyx.setting.BooleanSetting;

/** Replaces the vanilla title screen and themes the loading/connecting screens. */
public class MainMenu extends Module {
    public final BooleanSetting customMenu = add(new BooleanSetting("Custom Main Menu", "Nyx title screen instead of the vanilla one", true));
    public final BooleanSetting loadingScreen = add(new BooleanSetting("Loading Screen", "Nyx style startup loading screen with progress bar", true));
    public final BooleanSetting menuBackgrounds = add(new BooleanSetting("Menu Backgrounds", "Nyx background behind world/server lists, options and connecting screens", true));

    /** Set by the "Vanilla Menu" button: keep the vanilla title screen for the rest of this session. */
    public static boolean skipOnce;

    public MainMenu() {
        super("MainMenu", "Custom main menu and loading screens", Category.CLIENT);
        enabledByDefault();
    }

    /** Called from the tick hook even outside a world. */
    public void checkScreen() {
        if (!isEnabled() || !customMenu.isOn()) return;
        if (skipOnce) return;
        if (mc.currentScreen != null && mc.currentScreen.getClass() == net.minecraft.client.gui.screen.TitleScreen.class)
            mc.setScreen(new NyxMainMenu());
    }
}
