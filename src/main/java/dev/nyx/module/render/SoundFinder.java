package dev.nyx.module.render;

import dev.nyx.gui.RenderUtil;
import dev.nyx.gui.Theme;
import dev.nyx.module.Category;
import dev.nyx.module.Module;
import dev.nyx.setting.BooleanSetting;
import dev.nyx.setting.NumberSetting;
import dev.nyx.util.ChatUtil;
import dev.nyx.util.ColorUtil;
import dev.nyx.util.FinderLog;
import dev.nyx.util.Projection;
import net.minecraft.client.gui.DrawContext;
import net.minecraft.sound.SoundCategory;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.math.Vec3d;

import java.util.ArrayList;
import java.util.List;

/**
 * Sound Finder: shows where sounds the server sends you come from - chests and shulkers opening,
 * doors, anvils, portals, pistons, explosions, eating, pearls... Repeats of the same sound in the same
 * spot are merged (x3). Global world events (a wither spawning, the dragon dying, an end portal being
 * opened) are broadcast with their real coordinates and are always shown and announced.
 * The server only sends normal sounds that are near you (about 16+ blocks, more for loud ones).
 */
public class SoundFinder extends Module {
    private final BooleanSetting interestingOnly = add(new BooleanSetting("Interesting Only", "Only player-made sounds (chests, doors, anvils, portals, explosions...)", true));
    private final BooleanSetting players = add(new BooleanSetting("Players", "Eating, pearls, totems, elytra...", true));
    private final BooleanSetting blocks = add(new BooleanSetting("Blocks", "Chests, doors, placing, breaking...", true));
    private final BooleanSetting mobs = add(new BooleanSetting("Mobs", "Hostile and friendly mob sounds", false));
    private final BooleanSetting records = add(new BooleanSetting("Jukebox", "Music discs playing", true));
    private final BooleanSetting globalEvents = add(new BooleanSetting("Global Events", "Wither spawns, dragon deaths, end portals opened (anywhere)", true));
    private final NumberSetting ignoreNear = add(new NumberSetting("Ignore Near Me", "Hide sounds this close (your own)", 6, 0, 32, 1));
    private final NumberSetting duration = add(new NumberSetting("Duration", "Seconds a marker stays", 12, 2, 120, 1));
    private final NumberSetting maxMarkers = add(new NumberSetting("Max Markers", "", 40, 5, 200, 5));
    private final BooleanSetting rings = add(new BooleanSetting("Rings", "Expanding sound-wave rings", true));
    private final BooleanSetting labels = add(new BooleanSetting("Labels", "", true));
    private final BooleanSetting tracers = add(new BooleanSetting("Tracers", "", false));
    private final BooleanSetting hud = add(new BooleanSetting("HUD List", "Latest sounds on screen", true));
    private final BooleanSetting notify = add(new BooleanSetting("Notify Rare", "Chat message for rare sounds (ender chest, shulker, anvil, portal, beacon, anchor, explosion)", true));
    private final BooleanSetting logFile = add(new BooleanSetting("Log File", "Append rare sounds to config/nyx/sounds.txt", true));

    private static final String[] INTERESTING = {"chest", "barrel", "shulker", "door", "trapdoor", "fence_gate", "anvil",
            "portal", "piston", "ender_pearl", "totem", "eat", "drink", "burp", "generic.explode", "explosion", "bell",
            "note_block", "jukebox", "beacon", "respawn_anchor", "elytra", "firework", "smithing", "enchantment_table",
            "brewing_stand", "grindstone", "lodestone", "furnace", "crafter", "lever", "button", "pressure_plate", ".place",
            ".break", "bucket", "flint_and_steel", "shield", "crossbow", "trident", "mace", "armor.equip", "item.pickup",
            "lava.pop", "fire.extinguish", "bed.", "sign", "book", "cartography", "loom", "stonecutter", "composter"};
    private static final String[] RARE = {"ender_chest", "shulker_box", "anvil", "portal.travel", "portal.trigger",
            "beacon", "respawn_anchor", "generic.explode", "end_portal", "conduit", "lodestone"};

    private static final class Marker {
        final String id, name;
        final Vec3d pos;
        final int color;
        final boolean global;
        long last;
        int count = 1;
        Marker(String id, String name, Vec3d pos, int color, boolean global, long now) {
            this.id = id; this.name = name; this.pos = pos; this.color = color; this.global = global; this.last = now;
        }
    }

    private static SoundFinder instance;
    private final List<Marker> markers = new ArrayList<>();
    private Object lastWorld;

    public SoundFinder() {
        super("SoundFinder", "Shows where sounds come from: chests, doors, portals, explosions...", Category.BASE);
        instance = this;
    }

    @Override public boolean rendersWorld() { return true; }
    @Override public String getSuffix() { return String.valueOf(markers.size()); }
    @Override protected void onDisable() { markers.clear(); }

    private static boolean has(String p, String[] list) {
        for (String k : list) if (p.contains(k)) return true;
        return false;
    }

    /** "block.chest.open" -> "Chest Open" */
    private static String pretty(String path) {
        String[] parts = path.split("\\.");
        int from = parts.length > 1 && (parts[0].equals("block") || parts[0].equals("entity") || parts[0].equals("item")) ? 1 : 0;
        StringBuilder sb = new StringBuilder();
        for (int i = from; i < parts.length; i++)
            for (String w : parts[i].split("_")) {
                if (w.isEmpty() || w.equals("generic")) continue;
                if (sb.length() > 0) sb.append(' ');
                sb.append(Character.toUpperCase(w.charAt(0))).append(w.substring(1));
            }
        return sb.toString();
    }

    private static int colorFor(SoundCategory cat, String path) {
        if (has(path, RARE)) return 0xFFFF4D8A;
        return switch (cat) {
            case PLAYERS -> 0xFF7AD7FF;
            case BLOCKS -> 0xFFFFB347;
            case HOSTILE -> 0xFFFF4D5E;
            case NEUTRAL -> 0xFF4DFF88;
            case RECORDS -> 0xFFC86BFF;
            default -> 0xFFE0E0E8;
        };
    }

    /** From the network mixin (main thread): a positioned sound. */
    public static void onSound(String path, SoundCategory cat, double x, double y, double z) {
        SoundFinder s = instance;
        if (s == null || !s.isEnabled() || mc.player == null) return;
        switch (cat) {
            case PLAYERS -> { if (!s.players.isOn()) return; }
            case BLOCKS -> { if (!s.blocks.isOn()) return; }
            case HOSTILE, NEUTRAL -> { if (!s.mobs.isOn()) return; }
            case RECORDS -> { if (!s.records.isOn()) return; }
            case AMBIENT, WEATHER, MUSIC, MASTER, VOICE -> { return; }
            default -> {}
        }
        if (s.interestingOnly.isOn() && cat != SoundCategory.RECORDS && !has(path, INTERESTING)) return;
        double near = s.ignoreNear.get();
        if (near > 0 && mc.player.squaredDistanceTo(x, y, z) < near * near) return;
        s.add(path, pretty(path), new Vec3d(x, y, z), colorFor(cat, path), false);
    }

    /** From the network mixin: world events. Only the global ones are used (1023 wither, 1028 dragon, 1038 end portal). */
    public static void onWorldEvent(int id, BlockPos pos, boolean global) {
        SoundFinder s = instance;
        if (s == null || !s.isEnabled() || !global || !s.globalEvents.isOn()) return;
        String name = switch (id) {
            case 1023 -> "Wither Spawned";
            case 1028 -> "Ender Dragon Died";
            case 1038 -> "End Portal Opened";
            default -> null;
        };
        if (name == null) return;
        s.add("global." + id, name, Vec3d.ofCenter(pos), 0xFFFF3BD5, true);
    }

    private void add(String id, String name, Vec3d pos, int color, boolean global) {
        long now = System.currentTimeMillis();
        for (Marker m : markers)
            if (m.id.equals(id) && m.pos.squaredDistanceTo(pos) < 9) { m.count++; m.last = now; return; }
        markers.add(new Marker(id, name, pos, color, global, now));
        while (markers.size() > maxMarkers.getInt()) markers.remove(0);
        boolean rare = global || has(id, RARE);
        if (rare) {
            int x = (int) Math.floor(pos.x), y = (int) Math.floor(pos.y), z = (int) Math.floor(pos.z);
            if (notify.isOn() || global)
                ChatUtil.info("§d♪ " + name + "§7 at §f" + x + " " + y + " " + z
                        + "§7 (" + (int) Math.sqrt(mc.player.squaredDistanceTo(pos)) + "m)");
            if (logFile.isOn()) FinderLog.append("sounds.txt", x, y, z, name);
        }
    }

    @Override
    public void onTick() {
        if (lastWorld != mc.world) { markers.clear(); lastWorld = mc.world; }
        long now = System.currentTimeMillis(), life = (long) (duration.get() * 1000);
        markers.removeIf(m -> now - m.last > (m.global ? Math.max(life, 300_000) : life));
    }

    @Override
    public void onWorldOverlay(DrawContext ctx, float td, int sw, int sh) {
        long now = System.currentTimeMillis();
        double life = duration.get() * 1000;
        for (Marker m : markers) {
            double age = now - m.last;
            float fade = m.global ? 1f : (float) Math.max(0.15, 1 - age / life);
            Vec3d p = m.pos;
            if (rings.isOn()) {
                // three staggered waves, fastest right after the sound
                for (int k = 0; k < 3; k++) {
                    float t = (float) (((now / 900.0) + k / 3.0) % 1.0);
                    double r = 0.3 + t * (m.global ? 6 : 1.6);
                    int c = ColorUtil.withAlpha(m.color, (int) (200 * (1 - t) * fade));
                    ring(ctx, p.x, p.y, p.z, r, c);
                }
            }
            Projection.box3D(ctx, p.x - 0.15, p.y - 0.15, p.z - 0.15, p.x + 0.15, p.y + 0.15, p.z + 0.15, 1.5f, ColorUtil.withAlpha(m.color, (int) (255 * fade)));
            if (labels.isOn()) {
                int dist = (int) Math.sqrt(mc.player.squaredDistanceTo(p));
                String t = "♪ " + m.name + (m.count > 1 ? " x" + m.count : "") + "  " + dist + "m";
                Projection.label(ctx, t, p.x, p.y + 0.6, p.z, ColorUtil.withAlpha(m.color, (int) (255 * Math.max(0.4f, fade))));
            }
            if (tracers.isOn() || m.global)
                Projection.tracer(ctx, sw / 2.0, sh / 2.0, p.x, p.y, p.z, 1f, ColorUtil.withAlpha(m.color, (int) (150 * fade)));
        }
    }

    private static void ring(DrawContext ctx, double x, double y, double z, double r, int color) {
        int seg = 20;
        for (int i = 0; i < seg; i++) {
            double a0 = Math.PI * 2 * i / seg, a1 = Math.PI * 2 * (i + 1) / seg;
            Projection.line3D(ctx, x + Math.cos(a0) * r, y, z + Math.sin(a0) * r, x + Math.cos(a1) * r, y, z + Math.sin(a1) * r, 1.2f, color);
        }
    }

    @Override
    public void onHud(DrawContext ctx, float td) {
        if (!hud.isOn() || markers.isEmpty()) return;
        var font = mc.textRenderer;
        long now = System.currentTimeMillis();
        int rows = Math.min(6, markers.size());
        List<String> lines = new ArrayList<>();
        List<Integer> cols = new ArrayList<>();
        for (int i = markers.size() - 1; i >= markers.size() - rows; i--) {
            Marker m = markers.get(i);
            long ago = (now - m.last) / 1000;
            lines.add(m.name + (m.count > 1 ? " x" + m.count : "") + "  " + (int) Math.sqrt(mc.player.squaredDistanceTo(m.pos)) + "m  " + (ago < 1 ? "now" : ago + "s"));
            cols.add(m.color);
        }
        int w = font.getWidth("Sounds");
        for (String l : lines) w = Math.max(w, font.getWidth(l) + 8);
        int sw = ctx.getScaledWindowWidth();
        int x = sw - w - 14, y = ctx.getScaledWindowHeight() / 2 - 20;
        RenderUtil.hudBox(ctx, x, y, w + 10, rows * 10 + 18);
        ctx.drawText(font, "♪ Sounds", x + 5, y + 4, Theme.accent(), false);
        for (int i = 0; i < rows; i++) {
            RenderUtil.circle(ctx, x + 7.5f, y + 18.5f + i * 10, 2, cols.get(i));
            ctx.drawText(font, lines.get(i), x + 13, y + 15 + i * 10, Theme.TEXT, false);
        }
    }
}
