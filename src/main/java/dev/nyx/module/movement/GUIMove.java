package dev.nyx.module.movement;

import dev.nyx.module.Category;
import dev.nyx.module.Module;
import dev.nyx.setting.BooleanSetting;
import dev.nyx.util.InputUtil2;
import net.minecraft.client.gui.screen.ChatScreen;
import net.minecraft.client.gui.screen.ingame.AbstractSignEditScreen;
import net.minecraft.client.gui.screen.ingame.AnvilScreen;
import net.minecraft.client.gui.screen.ingame.BookEditScreen;
import net.minecraft.client.gui.screen.ingame.CreativeInventoryScreen;
import net.minecraft.client.option.KeyBinding;

/** Keeps walking, jumping and sprinting working while inventories / the ClickGUI are open. */
public class GUIMove extends Module {
    private final BooleanSetting jump = add(new BooleanSetting("Jump", "", true));
    private final BooleanSetting sneak = add(new BooleanSetting("Sneak", "", false));
    private final BooleanSetting sprint = add(new BooleanSetting("Sprint", "", true));
    private final BooleanSetting arrows = add(new BooleanSetting("Arrow Look", "Arrow keys turn your view", true));

    public GUIMove() {
        super("GUIMove", "Walk while menus are open", Category.MOVEMENT);
    }

    private boolean blocked() {
        var s = mc.currentScreen;
        // screens where you type text
        return s == null || s instanceof ChatScreen || s instanceof AbstractSignEditScreen || s instanceof BookEditScreen
                || s instanceof AnvilScreen || s instanceof CreativeInventoryScreen;
    }

    @Override
    public void onTick() {
        if (blocked()) return;
        var o = mc.options;
        sync(o.forwardKey); sync(o.backKey); sync(o.leftKey); sync(o.rightKey);
        if (jump.isOn()) sync(o.jumpKey);
        if (sneak.isOn()) sync(o.sneakKey);
        if (sprint.isOn()) sync(o.sprintKey);
    }

    @Override
    public void onFrame(float td) {
        if (!arrows.isOn() || blocked()) return;
        long h = mc.getWindow().getHandle();
        float step = 4f;
        var p = mc.player;
        if (org.lwjgl.glfw.GLFW.glfwGetKey(h, org.lwjgl.glfw.GLFW.GLFW_KEY_LEFT) == 1) p.setYaw(p.getYaw() - step);
        if (org.lwjgl.glfw.GLFW.glfwGetKey(h, org.lwjgl.glfw.GLFW.GLFW_KEY_RIGHT) == 1) p.setYaw(p.getYaw() + step);
        if (org.lwjgl.glfw.GLFW.glfwGetKey(h, org.lwjgl.glfw.GLFW.GLFW_KEY_UP) == 1) p.setPitch(Math.max(-90, p.getPitch() - step));
        if (org.lwjgl.glfw.GLFW.glfwGetKey(h, org.lwjgl.glfw.GLFW.GLFW_KEY_DOWN) == 1) p.setPitch(Math.min(90, p.getPitch() + step));
    }

    private static void sync(KeyBinding kb) { kb.setPressed(InputUtil2.isPhysicallyDown(kb)); }
}
