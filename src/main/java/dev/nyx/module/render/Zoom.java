package dev.nyx.module.render;

import dev.nyx.module.Category;
import dev.nyx.module.Module;
import dev.nyx.setting.BooleanSetting;
import dev.nyx.setting.NumberSetting;

/** Lowers the FOV while enabled (bind it to a key). Restores your settings when turned off. */
public class Zoom extends Module {
    private final NumberSetting fov = add(new NumberSetting("FOV", "Zoomed field of view", 30, 30, 70, 1));
    private final BooleanSetting smoothMouse = add(new BooleanSetting("Lower Sensitivity", "Halve mouse sensitivity while zoomed", true));

    private int savedFov = -1;
    private double savedSens = -1;

    public Zoom() {
        super("Zoom", "Zooms in like OptiFine zoom", Category.RENDER);
    }

    @Override
    protected void onEnable() {
        savedFov = mc.options.getFov().getValue();
        mc.options.getFov().setValue(fov.getInt());
        if (smoothMouse.isOn()) {
            savedSens = mc.options.getMouseSensitivity().getValue();
            mc.options.getMouseSensitivity().setValue(savedSens / 2);
        }
    }

    @Override
    protected void onDisable() {
        if (savedFov != -1) mc.options.getFov().setValue(savedFov);
        if (savedSens >= 0) mc.options.getMouseSensitivity().setValue(savedSens);
        savedFov = -1;
        savedSens = -1;
    }
}
