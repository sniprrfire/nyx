package dev.nyx.util;

import dev.nyx.Nyx;
import dev.nyx.module.Module;
import dev.nyx.module.render.Waypoints;
import dev.nyx.util.DonutRegions.Region;
import net.fabricmc.fabric.api.client.message.v1.ClientSendMessageEvents;
import net.minecraft.client.MinecraftClient;

import java.util.Arrays;

/** Client-side chat commands starting with "." – never sent to the server. */
public final class Commands {
    public static final String PREFIX = ".";

    private Commands() {}

    public static void register() {
        ClientSendMessageEvents.ALLOW_CHAT.register(message -> {
            if (!message.startsWith(PREFIX) || message.length() < 2) return true;
            try { run(message.substring(PREFIX.length()).trim().split("\\s+")); }
            catch (Exception e) { ChatUtil.info("§cError: " + e.getMessage()); }
            return false; // swallow – keeps commands out of public chat
        });
    }

    private static void guard(String[] a) {
        String srv = dev.nyx.guard.ServerGuard.currentServer();
        String sub = a.length > 0 ? a[0].toLowerCase() : "";
        if (sub.equals("list")) {
            var all = dev.nyx.guard.ServerGuard.all();
            if (all.isEmpty()) { ChatUtil.info("No servers set yet."); return; }
            for (var en : all.entrySet())
                ChatUtil.info("\u00a7f" + en.getKey() + "\u00a77: " + (en.getValue().mode() == null ? "default" : en.getValue().mode().label)
                        + (en.getValue().profile() != null ? " \u00b7 config " + en.getValue().profile() : ""));
            return;
        }
        if (sub.equals("risk")) {
            var m = a.length > 1 ? Nyx.modules().get(a[1]) : null;
            if (m == null) { ChatUtil.info("\u00a7cUsage: .guard risk <module>"); return; }
            var r = dev.nyx.guard.Risk.of(m);
            ChatUtil.info(m.getName() + ": " + (r == dev.nyx.guard.Risk.SAFE ? "\u00a7a" : r == dev.nyx.guard.Risk.INFO ? "\u00a7e" : "\u00a7c") + r.label);
            return;
        }
        if (srv == null) { ChatUtil.info("\u00a7cJoin a server or world first."); return; }
        var mode = dev.nyx.guard.GuardMode.parse(sub);
        if (mode != null) {
            dev.nyx.guard.ServerGuard.setMode(srv, mode);
            ChatUtil.info("\u00a7f" + srv + "\u00a77 is now \u00a7f" + mode.label + "\u00a77: " + mode.description);
            return;
        }
        switch (sub) {
            case "config", "profile" -> {
                String p = a.length > 1 ? a[1] : "";
                if (p.isEmpty() || p.equalsIgnoreCase("none")) { dev.nyx.guard.ServerGuard.setProfile(srv, null); ChatUtil.info("No config linked to " + srv); }
                else if (!Nyx.config().profiles().contains(p)) ChatUtil.info("\u00a7cNo config " + p + ". Save one first: .profile save " + p);
                else { dev.nyx.guard.ServerGuard.setProfile(srv, p); ChatUtil.info("Config \u00a7b" + p + "\u00a77 loads every time you join " + srv); }
            }
            case "forget", "reset" -> ChatUtil.info(dev.nyx.guard.ServerGuard.forget(srv) ? "Forgot " + srv + " (back to the default)" : srv + " had no settings");
            default -> {
                var m = dev.nyx.guard.ServerGuard.mode();
                ChatUtil.info("\u00a7f" + srv + "\u00a77: \u00a7f" + m.label + "\u00a77 (" + m.description + ")"
                        + (dev.nyx.guard.ServerGuard.pausedCount() > 0 ? ", " + dev.nyx.guard.ServerGuard.pausedCount() + " paused" : "")
                        + ". Use .guard safe|info|open, .guard config <name>, .guard list");
            }
        }
    }

    private static void license(String[] a) {
        if (a.length == 0) {
            var info = dev.nyx.license.License.info();
            if (dev.nyx.license.License.valid() && info != null)
                ChatUtil.info("Licensed to \u00a7b" + info.name() + "\u00a77 \u00b7 " + dev.nyx.license.License.formatLeft()
                        + " left \u00b7 id " + info.id());
            else ChatUtil.info("\u00a7c" + dev.nyx.license.License.message(dev.nyx.license.License.status())
                    + "\u00a77. Use .license <key>  (your HWID: " + dev.nyx.license.License.hwid() + ")");
            return;
        }
        if (a[0].equalsIgnoreCase("remove")) {
            Nyx.config().save();                // keep the current setup for the next key
            dev.nyx.license.License.remove();   // locked from here: save() is blocked
            for (var m : Nyx.modules().all()) if (m.isEnabled()) m.setEnabled(false);
            ChatUtil.info("Key removed. Nyx is locked now.");
            return;
        }
        if (a[0].equalsIgnoreCase("hwid")) { ChatUtil.info("Your HWID: \u00a7b" + dev.nyx.license.License.hwid()); return; }
        var s = dev.nyx.license.License.activate(String.join("", a));
        if (s == dev.nyx.license.License.Status.VALID) { Nyx.onLicensed(); ChatUtil.info("\u00a7aKey accepted. Welcome, " + dev.nyx.license.License.info().name() + "!"); }
        else ChatUtil.info("\u00a7c" + dev.nyx.license.License.message(s));
    }

    private static void profile(String[] a) {
        var cfg = Nyx.config();
        String sub = a.length > 0 ? a[0].toLowerCase() : "list";
        String name = a.length > 1 ? a[1] : "";
        switch (sub) {
            case "save" -> {
                boolean ok = cfg.saveProfile(name);
                ChatUtil.info(ok ? "Saved profile §b" + name : "§cUsage: .profile save <name> (letters, numbers, - and _)");
                if (ok) dev.nyx.gui.Toasts.push("Profile saved", name, 0xFF6AE8FF);
            }
            case "load" -> {
                boolean ok = cfg.loadProfile(name);
                ChatUtil.info(ok ? "Loaded profile §b" + name : "§cNo profile " + name);
                if (ok) dev.nyx.gui.Toasts.push("Profile loaded", name, 0xFF6AE8FF);
            }
            case "delete", "del", "remove" -> ChatUtil.info(cfg.deleteProfile(name) ? "Deleted profile " + name : "§cNo profile " + name);
            default -> {
                var list = cfg.profiles();
                ChatUtil.info(list.isEmpty() ? "No profiles yet. .profile save <name>" : "Profiles: §b" + String.join("§7, §b", list));
            }
        }
    }

    private static void run(String[] a) {
        String cmd = a[0].toLowerCase();
        String[] args = Arrays.copyOfRange(a, 1, a.length);
        switch (cmd) {
            case "help" -> ChatUtil.info(".friend add|remove|list <name>, .wp add|remove|list|clear, "
                    + ".region set <number|here> <region>, .region get [number], .region list, .region reload, .toggle <module>, .profile save|load|delete|list <name>, .license [key|remove|hwid], .hud, .configs, .guard [safe|info|open|config <name>|forget|list|risk <module>], .preset <pvp|visuals|survival|minimal>, .spam reload");
            case "friend", "f" -> friend(args);
            case "wp", "waypoint" -> waypoint(args);
            case "region", "rg" -> region(args);
            case "autotext", "at" -> autotext(args);
            case "profile", "p", "config" -> profile(args);
            case "license", "key" -> license(args);
            case "guard", "sg" -> guard(args);
            case "hud", "hudeditor" -> dev.nyx.gui.hud.HudEditor.open();
            case "configs", "cfg" -> dev.nyx.gui.ConfigScreen.openLater();
            case "preset" -> {
                String id = args.length > 0 ? args[0].toLowerCase() : "";
                ChatUtil.info(Nyx.config().applyPreset(id) ? "Applied preset \u00a7b" + id : "\u00a7cPresets: pvp, visuals, survival, minimal");
            }
            case "spam" -> {
                var sp = dev.nyx.Nyx.modules().get(dev.nyx.module.player.Spammer.class);
                sp.reload();
                ChatUtil.info("Loaded " + sp.count() + " spam lines from config/nyx/spam.txt");
            }
            case "toggle", "t" -> {
                Module m = Nyx.modules().get(String.join("", args));
                if (m == null) { ChatUtil.info("§cNo module " + String.join(" ", args)); return; }
                m.toggle();
                ChatUtil.info(m.getName() + (m.isEnabled() ? " §aon" : " §coff"));
            }
            default -> ChatUtil.info("§cUnknown command. Try .help");
        }
    }

    private static void friend(String[] a) {
        if (a.length == 0 || a[0].equalsIgnoreCase("list")) { ChatUtil.info("Friends: " + String.join(", ", Friends.all())); return; }
        if (a.length < 2) { ChatUtil.info(".friend add|remove <name>"); return; }
        if (a[0].equalsIgnoreCase("add")) { Friends.add(a[1]); ChatUtil.info("§a" + a[1] + " added"); }
        else if (a[0].equalsIgnoreCase("remove")) { Friends.remove(a[1]); ChatUtil.info("§c" + a[1] + " removed"); }
    }

    private static void waypoint(String[] a) {
        var mc = MinecraftClient.getInstance();
        Waypoints wp = Nyx.modules().get(Waypoints.class);
        if (a.length == 0 || a[0].equalsIgnoreCase("list")) {
            var list = wp.here();
            if (list.isEmpty()) ChatUtil.info("No waypoints here");
            for (var p : list) ChatUtil.info("§f" + p.name() + "§7 " + p.x() + " " + p.y() + " " + p.z());
            return;
        }
        switch (a[0].toLowerCase()) {
            case "add" -> {
                if (a.length < 2) { ChatUtil.info(".wp add <name> [x y z]"); return; }
                var b = mc.player.getBlockPos();
                int x = b.getX(), y = b.getY(), z = b.getZ();
                if (a.length >= 5) { x = Integer.parseInt(a[2]); y = Integer.parseInt(a[3]); z = Integer.parseInt(a[4]); }
                else if (a.length == 4) { x = Integer.parseInt(a[2]); z = Integer.parseInt(a[3]); y = 64; }
                wp.add(a[1], x, y, z);
                ChatUtil.info("Waypoint §f" + a[1] + "§7 at " + x + " " + y + " " + z);
            }
            case "remove", "del" -> ChatUtil.info(a.length > 1 && wp.remove(a[1]) ? "Removed " + a[1] : "§cNot found");
            case "clear" -> { wp.clearHere(); ChatUtil.info("Cleared waypoints in this dimension"); }
            default -> ChatUtil.info(".wp add|remove|list|clear");
        }
    }

    private static void autotext(String[] a) {
        var at = Nyx.modules().get(dev.nyx.module.player.AutoText.class);
        if (a.length == 0 || a[0].equalsIgnoreCase("list")) {
            if (at.all().isEmpty()) ChatUtil.info("No AutoText binds. .autotext add <key> <message>");
            at.all().forEach((k, v) -> ChatUtil.info("§f" + KeyHandler.name(k) + "§7 -> " + v));
            return;
        }
        if (a.length < 2) { ChatUtil.info(".autotext add <key> <message> | remove <key> | list"); return; }
        int key = dev.nyx.module.player.AutoText.parseKey(a[1]);
        if (key < 0) { ChatUtil.info("§cUnknown key (use A-Z, 0-9, F1-F12, NUM0-NUM9)"); return; }
        if (a[0].equalsIgnoreCase("add") && a.length >= 3) {
            String msg = String.join(" ", Arrays.copyOfRange(a, 2, a.length));
            at.bind(key, msg);
            ChatUtil.info("§f" + a[1].toUpperCase() + "§7 -> " + msg + (at.isEnabled() ? "" : " §e(turn AutoText on)"));
        } else if (a[0].equalsIgnoreCase("remove")) {
            ChatUtil.info(at.unbind(key) ? "Removed " + a[1].toUpperCase() : "§cNo bind on " + a[1].toUpperCase());
        }
    }

    private static void region(String[] a) {
        var mc = MinecraftClient.getInstance();
        if (a.length == 0) { ChatUtil.info(".region set <number|here> <region> | get [number] | list | reload"); return; }
        switch (a[0].toLowerCase()) {
            case "set" -> {
                if (a.length < 3) { ChatUtil.info(".region set <number|here> <NA East|NA West|EU Central|EU West|Asia|Oceania>"); return; }
                int shard = a[1].equalsIgnoreCase("here") ? DonutRegions.shardAt(mc.player.getX(), mc.player.getZ()) : Integer.parseInt(a[1]);
                if (DonutRegions.find(shard) == null) { ChatUtil.info("§cNo region " + shard); return; }
                Region r = Region.parse(String.join(" ", Arrays.copyOfRange(a, 2, a.length)));
                if (r == null) { ChatUtil.info("§cUnknown region"); return; }
                DonutRegions.set(shard, r);
                ChatUtil.info("Region §f#" + shard + "§7 = §f" + r.display + "§7 (" + DonutRegions.overrideCount() + " custom)");
            }
            case "get" -> {
                int shard = a.length > 1 ? Integer.parseInt(a[1]) : DonutRegions.shardAt(mc.player.getX(), mc.player.getZ());
                int[] rc = DonutRegions.find(shard);
                if (rc == null) { ChatUtil.info("§cNo region " + shard); return; }
                int x0 = -DonutRegions.HALF + rc[1] * DonutRegions.CELL, z0 = -DonutRegions.HALF + rc[0] * DonutRegions.CELL;
                ChatUtil.info("#" + shard + " " + DonutRegions.square(rc[0], rc[1]) + " " + DonutRegions.region(shard).display
                        + " – X " + x0 + ".." + (x0 + DonutRegions.CELL) + ", Z " + z0 + ".." + (z0 + DonutRegions.CELL));
            }
            case "list" -> {
                for (Region r : Region.values()) {
                    if (r == Region.UNKNOWN) continue;
                    StringBuilder sb = new StringBuilder();
                    for (int[] row : DonutRegions.SHARDS) for (int s : row) if (DonutRegions.region(s) == r) sb.append(s).append(' ');
                    ChatUtil.info(r.display + ": §f" + (sb.isEmpty() ? "-" : sb.toString().trim()));
                }
            }
            case "reload" -> { DonutRegions.reload(); ChatUtil.info("Reloaded donut_regions.json (" + DonutRegions.overrideCount() + " custom)"); }
            default -> ChatUtil.info(".region set|get|list|reload");
        }
    }
}
