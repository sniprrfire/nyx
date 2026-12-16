package dev.nyx.config;

import com.google.gson.*;
import dev.nyx.Nyx;
import dev.nyx.gui.ClickGui;
import dev.nyx.module.Module;
import dev.nyx.setting.Setting;
import net.fabricmc.loader.api.FabricLoader;

import java.io.IOException;
import java.io.Reader;
import java.io.Writer;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.StandardCopyOption;

/** Saves module states, binds, settings and GUI panel positions to config/nyx/config.json */
public class ConfigManager {
    private static final Gson GSON = new GsonBuilder().setPrettyPrinting().create();
    private final Path dir = FabricLoader.getInstance().getConfigDir().resolve("nyx");
    private final Path file = dir.resolve("config.json");

    // ---- profiles: named copies of config.json in config/nyx/profiles ----

    private Path profileDir() { return dir.resolve("profiles"); }

    private static String clean(String name) { return name.replaceAll("[^A-Za-z0-9_-]", ""); }

    /** Saves the current setup as a profile. Returns false on a bad name or IO error. */
    public boolean saveProfile(String name) {
        name = clean(name);
        if (name.isEmpty()) return false;
        try {
            save();
            java.nio.file.Files.createDirectories(profileDir());
            java.nio.file.Files.copy(file, profileDir().resolve(name + ".json"), java.nio.file.StandardCopyOption.REPLACE_EXISTING);
            return true;
        } catch (Exception e) { return false; }
    }

    /** Loads a profile over the current config (and keeps it as the active config). */
    public boolean loadProfile(String name) {
        Path src = profileDir().resolve(clean(name) + ".json");
        if (clean(name).isEmpty() || !java.nio.file.Files.exists(src)) return false;
        try {
            java.nio.file.Files.copy(src, file, java.nio.file.StandardCopyOption.REPLACE_EXISTING);
            dev.nyx.gui.Toasts.muted = true;
            try { load(); } finally { dev.nyx.gui.Toasts.muted = false; }
            return true;
        } catch (Exception e) { return false; }
    }

    public boolean deleteProfile(String name) {
        try { return !clean(name).isEmpty() && java.nio.file.Files.deleteIfExists(profileDir().resolve(clean(name) + ".json")); }
        catch (Exception e) { return false; }
    }

    public java.util.List<String> profiles() {
        java.util.List<String> out = new java.util.ArrayList<>();
        try (var s = java.nio.file.Files.list(profileDir())) {
            s.forEach(f -> { String n = f.getFileName().toString(); if (n.endsWith(".json")) out.add(n.substring(0, n.length() - 5)); });
        } catch (Exception ignored) {}
        java.util.Collections.sort(out);
        return out;
    }

    /** Built-in presets in assets/nyx/presets (file name, shown name). */
    public static final String[][] PRESETS = {{"pvp", "PvP"}, {"visuals", "Visuals"}, {"survival", "Survival"}, {"minimal", "Minimal"}};

    public String presetDescription(String id) {
        JsonObject o = readPreset(id);
        try { return o.getAsJsonObject("preset").get("description").getAsString(); } catch (Exception e) { return ""; }
    }

    private JsonObject readPreset(String id) {
        try (var in = ConfigManager.class.getResourceAsStream("/assets/nyx/presets/" + id + ".json")) {
            if (in == null) return null;
            return JsonParser.parseReader(new java.io.InputStreamReader(in, StandardCharsets.UTF_8)).getAsJsonObject();
        } catch (Exception e) { return null; }
    }

    /** Applies a built-in preset: "exclusive" presets turn every other non-client module off first. Keybinds are kept. */
    public boolean applyPreset(String id) {
        JsonObject root = readPreset(id);
        if (root == null) return false;
        dev.nyx.gui.Toasts.muted = true;
        try {
            boolean exclusive = root.has("preset") && root.getAsJsonObject("preset").has("exclusive")
                    && root.getAsJsonObject("preset").get("exclusive").getAsBoolean();
            if (exclusive) for (Module m : Nyx.modules().all())
                if (m.getCategory() != dev.nyx.module.Category.CLIENT && m.isEnabled()) m.setEnabled(false);
            loadRoot(root);
        } finally { dev.nyx.gui.Toasts.muted = false; }
        save();
        return true;
    }

    public void load() {
        if (!Files.exists(file)) return;
        try (Reader r = Files.newBufferedReader(file, StandardCharsets.UTF_8)) {
            loadRoot(JsonParser.parseReader(r).getAsJsonObject());
        } catch (Exception e) {
            Nyx.LOGGER.error("Failed to load config, using defaults", e);
        }
    }

    private void loadRoot(JsonObject root) {
        {
            JsonObject mods = root.has("modules") ? root.getAsJsonObject("modules") : new JsonObject();
            for (Module m : Nyx.modules().all()) {
                if (!mods.has(m.getName())) continue;
                JsonObject o = mods.getAsJsonObject(m.getName());
                if (o.has("key")) m.setKey(o.get("key").getAsInt());
                if (o.has("settings")) {
                    JsonObject s = o.getAsJsonObject("settings");
                    for (Setting<?> setting : m.getSettings())
                        if (s.has(setting.getName())) setting.fromJson(s.get(setting.getName()));
                }
                if (o.has("enabled")) m.setEnabled(o.get("enabled").getAsBoolean());
            }
            if (root.has("gui")) ClickGui.loadLayout(root.getAsJsonObject("gui"));
            if (root.has("hud")) dev.nyx.gui.hud.HudElement.load(root.getAsJsonObject("hud"));
        }
    }

    public void save() {
        // a locked / expired client has everything forced off: don't overwrite the user's real setup with that
        if (!dev.nyx.license.License.valid()) return;
        JsonObject root = new JsonObject();
        JsonObject mods = new JsonObject();
        for (Module m : Nyx.modules().all()) {
            JsonObject o = new JsonObject();
            o.addProperty("enabled", m.isEnabled() || dev.nyx.guard.ServerGuard.isPaused(m)); // paused = still yours
            o.addProperty("key", m.getKey());
            JsonObject s = new JsonObject();
            for (Setting<?> setting : m.getSettings()) s.add(setting.getName(), setting.toJson());
            o.add("settings", s);
            mods.add(m.getName(), o);
        }
        root.add("modules", mods);
        root.add("gui", ClickGui.saveLayout());
        root.add("hud", dev.nyx.gui.hud.HudElement.save());

        try {
            Files.createDirectories(dir);
            // write to temp file then move, so a crash mid-write never corrupts the config
            Path tmp = dir.resolve("config.json.tmp");
            try (Writer w = Files.newBufferedWriter(tmp, StandardCharsets.UTF_8)) { GSON.toJson(root, w); }
            Files.move(tmp, file, StandardCopyOption.REPLACE_EXISTING, StandardCopyOption.ATOMIC_MOVE);
        } catch (IOException e) {
            Nyx.LOGGER.error("Failed to save config", e);
        }
    }
}
