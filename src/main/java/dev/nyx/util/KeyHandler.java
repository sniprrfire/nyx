package dev.nyx.util;

import dev.nyx.Nyx;
import dev.nyx.module.Module;
import net.minecraft.client.MinecraftClient;
import org.lwjgl.glfw.GLFW;

import java.util.List;

/**
 * Polls module keybinds once per tick with edge detection.
 * No KeyBinding objects are registered, so binds do not show up in vanilla Controls.
 */
public final class KeyHandler {
    private static final boolean[] wasDown = new boolean[GLFW.GLFW_KEY_LAST + 1];

    private KeyHandler() {}

    public static void tick(MinecraftClient mc) {
        if (mc.currentScreen != null || mc.getWindow() == null) return;
        long handle = mc.getWindow().getHandle();
        List<Module> modules = Nyx.modules().all();
        for (int i = 0, n = modules.size(); i < n; i++) {
            Module m = modules.get(i);
            int key = m.getKey();
            if (key <= 0 || key > GLFW.GLFW_KEY_LAST) continue;
            boolean down = GLFW.glfwGetKey(handle, key) == GLFW.GLFW_PRESS;
            if (down && !wasDown[key]) m.toggle();
            wasDown[key] = down;
        }
    }

    public static String name(int key) {
        if (key <= 0) return "None";
        String n = GLFW.glfwGetKeyName(key, 0);
        if (n != null) return n.toUpperCase();
        return switch (key) {
            case GLFW.GLFW_KEY_RIGHT_SHIFT -> "RShift";
            case GLFW.GLFW_KEY_LEFT_SHIFT -> "LShift";
            case GLFW.GLFW_KEY_RIGHT_CONTROL -> "RCtrl";
            case GLFW.GLFW_KEY_LEFT_CONTROL -> "LCtrl";
            case GLFW.GLFW_KEY_RIGHT_ALT -> "RAlt";
            case GLFW.GLFW_KEY_LEFT_ALT -> "LAlt";
            case GLFW.GLFW_KEY_INSERT -> "Insert";
            case GLFW.GLFW_KEY_HOME -> "Home";
            case GLFW.GLFW_KEY_END -> "End";
            case GLFW.GLFW_KEY_PAGE_UP -> "PgUp";
            case GLFW.GLFW_KEY_PAGE_DOWN -> "PgDn";
            case GLFW.GLFW_KEY_TAB -> "Tab";
            case GLFW.GLFW_KEY_CAPS_LOCK -> "Caps";
            case GLFW.GLFW_KEY_UP -> "Up";
            case GLFW.GLFW_KEY_DOWN -> "Down";
            case GLFW.GLFW_KEY_LEFT -> "Left";
            case GLFW.GLFW_KEY_RIGHT -> "Right";
            default -> (key >= GLFW.GLFW_KEY_F1 && key <= GLFW.GLFW_KEY_F25) ? "F" + (key - GLFW.GLFW_KEY_F1 + 1) : "#" + key;
        };
    }
}
