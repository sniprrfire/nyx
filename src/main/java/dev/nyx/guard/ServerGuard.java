package dev.nyx.guard;

import com.google.gson.Gson;
import com.google.gson.GsonBuilder;
import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import dev.nyx.Nyx;
import dev.nyx.gui.Toasts;
import dev.nyx.module.Module;
import dev.nyx.module.client.ServerGuardModule;
import net.fabricmc.loader.api.FabricLoader;
import net.minecraft.client.MinecraftClient;

import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.HashSet;
import java.util.LinkedHashMap;
import java.util.Map;
import java.util.Set;

/**
 * Server Guard: remembers per server what is allowed (Safe / Info / Open) and which config to load.
 * On join it pauses every module the server's mode doesn't allow (they come back on servers that do),
 * and blocks turning them on. Paused modules still count as "on" in your saved config.
 */
public final class ServerGuard {
    private static final MinecraftClient mc = MinecraftClient.getInstance();
    private static final Path FILE = FabricLoader.getInstance().getConfigDir().resolve("nyx").resolve("servers.json");
    private static final Gson GSON = new GsonBuilder().setPrettyPrinting().create();

    public record Entry(GuardMode mode, String profile) {}

    private static final Map<String, Entry> servers = new LinkedHashMap<>();
    private static final Set<Module> paused = new HashSet<>();
    private static String current;   // server key while in a world, else null
    private static long blockedMsgAt;

    private ServerGuard() {}

    private static ServerGuardModule module() { return Nyx.modules() == null ? null : Nyx.modules().get(ServerGuardModule.class); }

    public static boolean active() { ServerGuardModule g = module(); return g != null && g.isEnabled(); }

    /** "singleplayer" or the lower-case server address (port :25565 removed). */
    private static String keyNow() {
        if (mc.world == null || mc.player == null) return null;
        var e = mc.getCurrentServerEntry();
        if (e == null || mc.isInSingleplayer()) return "singleplayer";
        String a = e.address.trim().toLowerCase();
        if (a.endsWith(":25565")) a = a.substring(0, a.length() - 6);
        return a;
    }

    public static String currentServer() { return current; }

    /** The mode for the server you're on (or OPEN when not in a world / guard off). */
    public static GuardMode mode() {
        if (current == null || !active()) return GuardMode.OPEN;
        Entry e = servers.get(current);
        if (e != null && e.mode() != null) return e.mode();
        ServerGuardModule g = module();
        return current.equals("singleplayer") ? g.singleplayerMode() : g.defaultMode();
    }

    public static boolean known(String server) { return servers.containsKey(server); }

    public static boolean allows(Module m) { return Risk.of(m).allowedIn(mode()); }

    public static boolean isPaused(Module m) { return paused.contains(m); }

    public static int pausedCount() { return paused.size(); }

    /** The user switched a paused module off on purpose (e.g. from the ClickGUI): forget it. */
    public static void unpause(Module m) { paused.remove(m); }

    // ---------------- hooks ----------------

    /** From Module.setEnabled: returns true if the guard blocks turning this module on. */
    public static boolean blocks(Module m) {
        if (!active() || current == null || allows(m)) return false;
        if (Toasts.muted) {
            // a config / profile is loading: remember the module as wanted, it comes back where allowed
            paused.add(m);
        } else {
            long now = System.currentTimeMillis();
            if (now - blockedMsgAt > 600) {
                blockedMsgAt = now;
                Toasts.pushForced("Blocked by Server Guard", m.getName() + " · " + Risk.of(m).label + " on a " + mode().label + " server", Risk.of(m).color);
            }
        }
        return true;
    }

    /** Every client tick: notices joining / leaving / switching servers. */
    public static void tick() {
        String key = keyNow();
        if (key == null) {
            if (current != null) onLeave();
            return;
        }
        if (!key.equals(current)) onJoin(key);
        else if (active()) enforce(false); // mode might have been changed with .guard / the GUI
    }

    private static void onJoin(String key) {
        if (current != null) onLeave();
        current = key;
        if (!active()) return;
        Entry e = servers.get(key);
        // linked config for this server
        if (e != null && e.profile() != null && !e.profile().isEmpty()) {
            if (Nyx.config().loadProfile(e.profile()))
                Toasts.pushForced("Config loaded", e.profile() + " for " + key, 0xFF6AE8FF);
        }
        int n = enforce(true);
        GuardMode mode = mode();
        String sub = mode.label + " mode" + (n > 0 ? " · " + n + " paused" : "")
                + (e == null && !key.equals("singleplayer") ? " · new server" : "");
        Toasts.pushForced("Server Guard · " + key, sub, mode.color);
        if (e == null && !key.equals("singleplayer") && module().hint())
            dev.nyx.util.ChatUtil.info("§7New server: §f" + mode.label + "§7 mode. Change it with §f.guard safe/info/open§7, link a config with §f.guard config <name>");
    }

    private static void onLeave() {
        // put paused modules back so the config keeps your real setup
        Toasts.muted = true;
        try { for (Module m : paused) m.setEnabledUnchecked(true); }
        finally { Toasts.muted = false; }
        paused.clear();
        current = null;
    }

    /** Pauses what the current mode doesn't allow, un-pauses what it now allows. Returns how many got paused. */
    private static int enforce(boolean fresh) {
        int n = 0;
        Toasts.muted = true;
        try {
            for (Module m : Nyx.modules().all()) {
                boolean ok = allows(m);
                if (!ok && m.isEnabled()) { m.setEnabledUnchecked(false); paused.add(m); n++; }
                else if (ok && paused.remove(m)) m.setEnabledUnchecked(true);
            }
        } finally { Toasts.muted = false; }
        if (!fresh && n > 0) Toasts.pushForced("Server Guard", n + " module" + (n == 1 ? "" : "s") + " paused", mode().color);
        return n;
    }

    /** Guard switched off: give everything back. Guard switched on: enforce. */
    public static void onToggle(boolean on) {
        if (current == null) return;
        if (on) enforce(true);
        else {
            Toasts.muted = true;
            try { for (Module m : paused) m.setEnabledUnchecked(true); } finally { Toasts.muted = false; }
            paused.clear();
        }
    }

    // ---------------- per-server settings ----------------

    public static void setMode(String server, GuardMode mode) {
        Entry old = servers.get(server);
        servers.put(server, new Entry(mode, old == null ? null : old.profile()));
        save();
    }

    public static void setProfile(String server, String profile) {
        Entry old = servers.get(server);
        servers.put(server, new Entry(old == null ? null : old.mode(), profile));
        save();
    }

    public static boolean forget(String server) {
        boolean r = servers.remove(server) != null;
        save();
        return r;
    }

    public static Map<String, Entry> all() { return servers; }

    public static void load() {
        servers.clear();
        try {
            if (!Files.exists(FILE)) return;
            JsonObject o = JsonParser.parseString(Files.readString(FILE, StandardCharsets.UTF_8)).getAsJsonObject();
            for (var en : o.entrySet()) {
                JsonObject j = en.getValue().getAsJsonObject();
                GuardMode m = j.has("mode") ? GuardMode.parse(j.get("mode").getAsString()) : null;
                String p = j.has("config") ? j.get("config").getAsString() : null;
                servers.put(en.getKey(), new Entry(m, p));
            }
        } catch (Exception e) { Nyx.LOGGER.error("Could not read servers.json", e); }
    }

    private static void save() {
        JsonObject o = new JsonObject();
        for (var en : servers.entrySet()) {
            JsonObject j = new JsonObject();
            if (en.getValue().mode() != null) j.addProperty("mode", en.getValue().mode().name().toLowerCase());
            if (en.getValue().profile() != null) j.addProperty("config", en.getValue().profile());
            o.add(en.getKey(), j);
        }
        try {
            Files.createDirectories(FILE.getParent());
            Files.writeString(FILE, GSON.toJson(o), StandardCharsets.UTF_8);
        } catch (Exception e) { Nyx.LOGGER.error("Could not save servers.json", e); }
    }
}
