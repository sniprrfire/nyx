package dev.nyx.module.render;

import dev.nyx.module.Category;
import dev.nyx.module.Module;
import dev.nyx.setting.BooleanSetting;
import dev.nyx.setting.ModeSetting;
import net.minecraft.client.option.Perspective;
import net.minecraft.util.math.MathHelper;
import org.lwjgl.glfw.GLFW;

/**
 * Look around freely while your player keeps facing and walking the same way. Bind it to a key:
 * Hold = active while the key is held, Toggle = press once on / once off.
 */
public class Freelook extends Module {
    private final ModeSetting mode = add(new ModeSetting("Mode", "Hold the key or toggle with it", "Hold", "Hold", "Toggle"));
    private final BooleanSetting thirdPerson = add(new BooleanSetting("Third Person", "Switch to third person while active", true));
    private final BooleanSetting snapBack = add(new BooleanSetting("Snap Back", "Camera returns to your view when released", true));
    private final BooleanSetting invertPitch = add(new BooleanSetting("Invert Pitch", "", false));

    public float camYaw, camPitch;
    private Perspective previous;

    public Freelook() {
        super("Freelook", "Look around without turning your player", Category.RENDER, GLFW.GLFW_KEY_LEFT_ALT);
    }

    @Override
    protected void onEnable() {
        if (!inGame()) { setEnabled(false); return; }
        camYaw = mc.player.getYaw();
        camPitch = mc.player.getPitch();
        previous = mc.options.getPerspective();
        if (thirdPerson.isOn() && previous.isFirstPerson()) mc.options.setPerspective(Perspective.THIRD_PERSON_BACK);
    }

    @Override
    protected void onDisable() {
        if (previous != null) mc.options.setPerspective(previous);
        previous = null;
        if (!snapBack.isOn() && mc.player != null) { mc.player.setYaw(camYaw); mc.player.setPitch(camPitch); }
    }

    @Override
    public void onTick() {
        if (mode.is("Hold") && getKey() > 0 && mc.currentScreen == null
                && GLFW.glfwGetKey(mc.getWindow().getHandle(), getKey()) != GLFW.GLFW_PRESS) setEnabled(false);
    }

    public void look(double dx, double dy) {
        camYaw += (float) dx * 0.15f;
        camPitch = MathHelper.clamp(camPitch + (float) (invertPitch.isOn() ? -dy : dy) * 0.15f, -90f, 90f);
    }
}
