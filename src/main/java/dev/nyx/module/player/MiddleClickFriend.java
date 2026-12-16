package dev.nyx.module.player;

import dev.nyx.module.Category;
import dev.nyx.module.Module;
import dev.nyx.util.Friends;
import net.minecraft.entity.player.PlayerEntity;
import net.minecraft.text.Text;
import net.minecraft.util.hit.EntityHitResult;
import org.lwjgl.glfw.GLFW;

public class MiddleClickFriend extends Module {
    private boolean wasDown;

    public MiddleClickFriend() {
        super("MiddleClickFriend", "Middle-click a player to add/remove them as friend", Category.PLAYER);
        setEnabled(true);
    }

    @Override
    public void onTick() {
        boolean down = mc.currentScreen == null
                && GLFW.glfwGetMouseButton(mc.getWindow().getHandle(), GLFW.GLFW_MOUSE_BUTTON_MIDDLE) == GLFW.GLFW_PRESS;
        if (down && !wasDown && mc.crosshairTarget instanceof EntityHitResult hit && hit.getEntity() instanceof PlayerEntity p) {
            String name = p.getGameProfile().name();
            boolean added = Friends.toggle(name);
            mc.player.sendMessage(Text.literal("§5[Nyx] §7" + name + (added ? " §aadded to" : " §cremoved from") + "§7 friends"), false);
        }
        wasDown = down;
    }
}
