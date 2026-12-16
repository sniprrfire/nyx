package dev.nyx.module.client;

import dev.nyx.module.Category;
import dev.nyx.module.Module;

/** Bind a key to this to open the HUD editor. It switches itself off right away. */
public class HudEditorModule extends Module {
    public HudEditorModule() {
        super("HUDEditor", "Drag, snap and scale your HUD elements", Category.CLIENT);
    }

    @Override
    protected void onEnable() {
        dev.nyx.gui.hud.HudEditor.open();
        setEnabled(false);
    }
}
