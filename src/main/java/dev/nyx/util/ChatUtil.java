package dev.nyx.util;

import net.minecraft.client.MinecraftClient;
import net.minecraft.text.Text;

public final class ChatUtil {
    private ChatUtil() {}

    /** Client-side only message, never sent to the server. */
    public static void info(String msg) {
        var p = MinecraftClient.getInstance().player;
        if (p != null) p.sendMessage(Text.literal("§5[Nyx] §7" + msg), false);
    }
}
