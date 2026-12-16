package dev.nyx.module.player;

import com.google.gson.*;
import dev.nyx.Nyx;
import dev.nyx.module.Category;
import dev.nyx.module.Module;
import dev.nyx.setting.NumberSetting;
import net.fabricmc.loader.api.FabricLoader;
import org.lwjgl.glfw.GLFW;

import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.LinkedHashMap;
import java.util.Map;

/**
 * Hotkeys that send a chat message or command you set up yourself:
 * ".autotext add F6 /home base", ".autotext remove F6", ".autotext list". Saved in config/nyx/autotext.json.
 */
public class AutoText extends Module {
    private final NumberSetting cooldown = add(new NumberSetting("Cooldown", "Seconds between messages (anti-spam)", 2, 0.5, 10, 0.5));

    private final Map<Integer, String> binds = new LinkedHashMap<>();
    private final Map<Integer, Boolean> down = new LinkedHashMap<>();
    private long last;
    private boolean loaded;

    public AutoText() {
        super("AutoText", "Hotkeys for chat messages/commands (.autotext)", Category.PLAYER);
    }

    private static Path file() { return FabricLoader.getInstance().getConfigDir().resolve("nyx").resolve("autotext.json"); }

    private void load() {
        if (loaded) return;
        loaded = true;
        try {
            if (!Files.exists(file())) return;
            JsonObject o = JsonParser.parseString(Files.readString(file(), StandardCharsets.UTF_8)).getAsJsonObject();
            for (var e : o.entrySet()) binds.put(Integer.parseInt(e.getKey()), e.getValue().getAsString());
        } catch (Exception e) { Nyx.LOGGER.warn("autotext.json", e); }
    }

    private void save() {
        JsonObject o = new JsonObject();
        binds.forEach((k, v) -> o.addProperty(String.valueOf(k), v));
        try {
            Files.createDirectories(file().getParent());
            Files.writeString(file(), new GsonBuilder().setPrettyPrinting().create().toJson(o), StandardCharsets.UTF_8);
        } catch (Exception e) { Nyx.LOGGER.warn("autotext.json", e); }
    }

    public void bind(int key, String text) { load(); binds.put(key, text); save(); }
    public boolean unbind(int key) { load(); boolean r = binds.remove(key) != null; save(); return r; }
    public Map<Integer, String> all() { load(); return binds; }

    @Override
    public void onTick() {
        load();
        if (mc.currentScreen != null) return;
        long h = mc.getWindow().getHandle();
        for (var e : binds.entrySet()) {
            boolean now = GLFW.glfwGetKey(h, e.getKey()) == GLFW.GLFW_PRESS;
            boolean was = down.getOrDefault(e.getKey(), false);
            down.put(e.getKey(), now);
            if (!now || was || System.currentTimeMillis() - last < cooldown.get() * 1000) continue;
            last = System.currentTimeMillis();
            String msg = e.getValue();
            if (msg.startsWith("/")) mc.player.networkHandler.sendChatCommand(msg.substring(1));
            else mc.player.networkHandler.sendChatMessage(msg);
        }
    }

    /** "F6", "G", "7", "NUM1" -> GLFW key code, or -1. */
    public static int parseKey(String s) {
        s = s.toUpperCase();
        if (s.length() == 1) {
            char c = s.charAt(0);
            if (c >= 'A' && c <= 'Z') return GLFW.GLFW_KEY_A + (c - 'A');
            if (c >= '0' && c <= '9') return GLFW.GLFW_KEY_0 + (c - '0');
        }
        if (s.matches("F([1-9]|1[0-2])")) return GLFW.GLFW_KEY_F1 + Integer.parseInt(s.substring(1)) - 1;
        if (s.matches("NUM[0-9]")) return GLFW.GLFW_KEY_KP_0 + (s.charAt(3) - '0');
        return -1;
    }
}
