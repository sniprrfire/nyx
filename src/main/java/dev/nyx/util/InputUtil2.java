package dev.nyx.util;

import net.fabricmc.fabric.api.client.keybinding.v1.KeyBindingHelper;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.option.KeyBinding;
import net.minecraft.client.util.InputUtil;
import org.lwjgl.glfw.GLFW;

/** Reads the *physical* state of a keybinding straight from GLFW, independent of what Minecraft thinks. */
public final class InputUtil2 {
    private InputUtil2() {}

    public static boolean isPhysicallyDown(KeyBinding kb) {
        InputUtil.Key key = KeyBindingHelper.getBoundKeyOf(kb);
        long h = MinecraftClient.getInstance().getWindow().getHandle();
        int code = key.getCode();
        if (code == InputUtil.UNKNOWN_KEY.getCode()) return false;
        if (key.getCategory() == InputUtil.Type.MOUSE) return GLFW.glfwGetMouseButton(h, code) == GLFW.GLFW_PRESS;
        return GLFW.glfwGetKey(h, code) == GLFW.GLFW_PRESS;
    }
}
