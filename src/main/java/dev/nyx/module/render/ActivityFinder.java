package dev.nyx.module.render;

import dev.nyx.gui.RenderUtil;
import dev.nyx.gui.Theme;
import dev.nyx.module.Category;
import dev.nyx.module.Module;
import dev.nyx.setting.BooleanSetting;
import dev.nyx.setting.ModeSetting;
import dev.nyx.setting.NumberSetting;
import dev.nyx.util.ChatUtil;
import dev.nyx.util.ChunkDraw;
import dev.nyx.util.ColorUtil;
import dev.nyx.util.FinderLog;
import dev.nyx.util.Projection;
import it.unimi.dsi.fastutil.longs.Long2ObjectOpenHashMap;
import net.minecraft.block.BlockState;
import net.minecraft.client.gui.DrawContext;
import net.minecraft.registry.Registries;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.math.ChunkPos;

import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.Deque;
import java.util.List;

/**
 * Activity Finder: turns the block packets the server sends you into a heatmap of where OTHER players
 * are doing things right now - placing and breaking blocks, opening chests, using doors, mining.
 * Natural changes (liquids, fire, crops, leaves, copper aging, falling sand...) and everything near you
 * are filtered out. Heat cools down over time, so hot chunks = live activity.
 */
public class ActivityFinder extends Module {
    public enum Kind { PLACE("placed", 1), BREAK("broken", 1), CHANGE("changed", 1), INTERACT("doors", 2), CONTAINER("chests", 3), MINING("mining", 2);
        final String label; final double weight;
        Kind(String l, double w) { label = l; weight = w; }
    }

    private final BooleanSetting place = add(new BooleanSetting("Placing / Breaking", "Blocks placed, broken or swapped", true));
    private final BooleanSetting interact = add(new BooleanSetting("Doors & Levers", "Doors, trapdoors, gates, levers, buttons", true));
    private final BooleanSetting containers = add(new BooleanSetting("Chests Opened", "Chests, shulkers, barrels, ender chests opening", true));
    private final BooleanSetting mining = add(new BooleanSetting("Mining", "Other players' block-breaking animation", true));
    private final NumberSetting ignoreNear = add(new NumberSetting("Ignore Near Me", "Blocks: ignore anything this close (your own actions)", 8, 0, 64, 1));
    private final NumberSetting halfLife = add(new NumberSetting("Cooldown", "Seconds until a chunk's heat halves", 45, 5, 600, 5));
    private final NumberSetting minHeat = add(new NumberSetting("Min Heat", "Heat needed to show a chunk", 3, 1, 50, 1));
    private final ModeSetting height = add(new ModeSetting("Draw At", "", "Activity Height", "Activity Height", "Ground"));
    private final NumberSetting fillAlpha = add(new NumberSetting("Fill Opacity", "", 55, 0, 150, 5));
    private final BooleanSetting markers = add(new BooleanSetting("Event Markers", "Small flashing box on every fresh event", true));
    private final BooleanSetting labels = add(new BooleanSetting("Labels", "", true));
    private final BooleanSetting tracers = add(new BooleanSetting("Tracers", "", false));
    private final BooleanSetting hud = add(new BooleanSetting("HUD List", "Hottest chunks on screen", true));
    private final BooleanSetting notify = add(new BooleanSetting("Notify", "Chat message when a chunk gets really busy", true));
    private final NumberSetting alertHeat = add(new NumberSetting("Alert Heat", "", 12, 3, 100, 1)).visibleWhen(notify::isOn);
    private final BooleanSetting logFile = add(new BooleanSetting("Log File", "Append alerts to config/nyx/activity.txt", true));

    private static final class Chunk {
        double heat, sumY, nY;
        long last, alerted;
        final int[] counts = new int[Kind.values().length];
        double heatNow(long now, double halfLifeMs) { return heat * Math.pow(0.5, (now - last) / halfLifeMs); }
    }
    private record Event(BlockPos pos, Kind kind, long time) {}

    private static ActivityFinder instance;
    private final Long2ObjectOpenHashMap<Chunk> chunks = new Long2ObjectOpenHashMap<>();
    private final Deque<Event> recent = new ArrayDeque<>();
    private Object lastWorld;

    public ActivityFinder() {
        super("ActivityFinder", "Heatmap of where other players are building, mining and opening chests", Category.BASE);
        instance = this;
    }

    @Override public boolean rendersWorld() { return true; }
    @Override public String getSuffix() { return String.valueOf(visibleCount()); }
    @Override protected void onDisable() { chunks.clear(); recent.clear(); }

    private static ActivityFinder active() { return instance != null && instance.isEnabled() ? instance : null; }

    // ---------------- packet entry points (main thread) ----------------

    private static final String[] NATURAL = {"water", "lava", "fire", "leaves", "sapling", "wheat", "carrots", "potatoes",
            "beetroots", "stem", "sugar_cane", "cactus", "bamboo", "kelp", "vine", "berry", "cocoa", "nether_wart", "chorus",
            "farmland", "grass_block", "mycelium", "sculk", "amethyst", "dripstone", "dripleaf", "egg",
            "frogspawn", "seagrass", "coral", "bubble_column", "short_grass", "tall_grass", "fern", "_crop", "moving_piston",
            "piston_head", "mud", "tripwire", "cave_air", "void_air", "pumpkin", "melon", "sniffer", "creaking_heart",
            "resin_clump", "pale_hanging_moss", "firefly_bush", "leaf_litter", "cactus_flower"};
    private static final java.util.Set<String> NATURAL_EXACT = java.util.Set.of("snow", "ice", "frosted_ice", "powder_snow");
    private static final String[] INTERACTIVE = {"door", "trapdoor", "fence_gate", "lever", "button"};
    private static final String[] GRAVITY = {"sand", "gravel", "concrete_powder", "anvil", "dragon_egg", "pointed_dripstone", "scaffolding"};

    private static String path(BlockState s) { return Registries.BLOCK.getId(s.getBlock()).getPath(); }

    private static boolean has(String p, String[] list) {
        for (String k : list) if (p.contains(k)) return true;
        return false;
    }

    /** Before the update is applied: compare old and new state. */
    public static void onBlockChange(BlockPos pos, BlockState newState) {
        ActivityFinder a = active();
        if (a == null || mc.world == null) return;
        BlockState old = mc.world.getBlockState(pos);
        if (old == newState) return;
        String op = path(old), np = path(newState);
        if (!old.getFluidState().isEmpty() || !newState.getFluidState().isEmpty()) return; // liquids, waterlogging
        boolean oldAir = old.isAir(), newAir = newState.isAir();
        if (old.getBlock() == newState.getBlock()) {
            if (a.interact.isOn() && has(np, INTERACTIVE)) a.add(pos, Kind.INTERACT);
            return; // other same-block state changes: redstone power, growth, rotation...
        }
        if ((!oldAir && has(op, NATURAL)) || (!newAir && has(np, NATURAL))) return;
        if (newAir && has(op, GRAVITY)) return; // falling sand / gravel
        if (op.contains("copper") && np.contains("copper")) return;                 // copper aging
        if (op.endsWith("concrete_powder") && np.endsWith("concrete")) return;       // powder hardening in water
        if (NATURAL_EXACT.contains(op) || NATURAL_EXACT.contains(np)) return;        // snow / ice forming and melting
        if (!a.place.isOn()) return;
        a.add(pos, oldAir ? Kind.PLACE : newAir ? Kind.BREAK : Kind.CHANGE);
    }

    /** Block events: chest / shulker / barrel lids, note blocks, pistons, bells. */
    public static void onBlockEvent(BlockPos pos) {
        ActivityFinder a = active();
        if (a == null || mc.world == null || !a.containers.isOn()) return;
        String p = path(mc.world.getBlockState(pos));
        if (p.contains("chest") || p.contains("shulker_box") || p.contains("barrel")) a.add(pos, Kind.CONTAINER);
    }

    /** Someone else's breaking animation. */
    public static void onBreaking(int entityId, BlockPos pos) {
        ActivityFinder a = active();
        if (a == null || mc.player == null || !a.mining.isOn() || entityId == mc.player.getId()) return;
        a.add(pos, Kind.MINING);
    }

    private void add(BlockPos pos, Kind kind) {
        if (mc.player == null) return;
        double near = ignoreNear.get();
        if (near > 0 && mc.player.squaredDistanceTo(pos.getX() + 0.5, pos.getY() + 0.5, pos.getZ() + 0.5) < near * near) return;
        long now = System.currentTimeMillis();
        long key = ChunkPos.toLong(pos.getX() >> 4, pos.getZ() >> 4);
        Chunk c = chunks.computeIfAbsent(key, k -> new Chunk());
        c.heat = c.heatNow(now, halfLife.get() * 1000) + kind.weight;
        c.last = now;
        c.counts[kind.ordinal()]++;
        c.sumY += pos.getY(); c.nY++;
        recent.addLast(new Event(pos.toImmutable(), kind, now));
        while (recent.size() > 300) recent.removeFirst();
        if (notify.isOn() && c.heat >= alertHeat.get() && now - c.alerted > 120_000) {
            c.alerted = now;
            int x = (pos.getX() >> 4 << 4) + 8, z = (pos.getZ() >> 4 << 4) + 8, y = (int) (c.sumY / c.nY);
            String info = "heat " + (int) c.heat + " (" + summary(c) + ")";
            ChatUtil.info("§6Activity§7 at §f" + x + " " + y + " " + z + "§7 – " + info);
            if (logFile.isOn()) FinderLog.append("activity.txt", x, y, z, info);
        }
    }

    // ---------------- render ----------------

    private static String summary(Chunk c) {
        StringBuilder sb = new StringBuilder();
        for (Kind k : Kind.values()) {
            int n = c.counts[k.ordinal()];
            if (n == 0) continue;
            if (sb.length() > 0) sb.append(", ");
            sb.append(n).append(' ').append(k.label);
        }
        return sb.toString();
    }

    private static int heatColor(double heat, double min) {
        float t = (float) Math.min(1, (heat - min) / 25.0);
        return t < 0.5f ? ColorUtil.blend(0xFF4DD8FF, 0xFFFFD84D, t * 2) : ColorUtil.blend(0xFFFFD84D, 0xFFFF3B5C, (t - 0.5f) * 2);
    }

    private int visibleCount() {
        long now = System.currentTimeMillis();
        int n = 0;
        for (Chunk c : chunks.values()) if (c.heatNow(now, halfLife.get() * 1000) >= minHeat.get()) n++;
        return n;
    }

    @Override
    public void onTick() {
        if (lastWorld != mc.world) { chunks.clear(); recent.clear(); lastWorld = mc.world; }
        long now = System.currentTimeMillis();
        double hl = halfLife.get() * 1000;
        chunks.values().removeIf(c -> c.heatNow(now, hl) < 0.2);
        while (!recent.isEmpty() && now - recent.peekFirst().time() > 4000) recent.removeFirst();
    }

    @Override
    public void onWorldOverlay(DrawContext ctx, float td, int sw, int sh) {
        long now = System.currentTimeMillis();
        double hl = halfLife.get() * 1000, min = minHeat.get();
        boolean ground = height.is("Ground");
        double gy = ChunkDraw.groundY();
        for (var e : chunks.long2ObjectEntrySet()) {
            Chunk c = e.getValue();
            double heat = c.heatNow(now, hl);
            if (heat < min) continue;
            int cx = ChunkPos.getPackedX(e.getLongKey()), cz = ChunkPos.getPackedZ(e.getLongKey());
            double y = ground ? gy : Math.floor(c.sumY / c.nY) + 0.05;
            int col = heatColor(heat, min);
            // fresh activity pulses
            float pulse = Math.max(0, 1 - (now - c.last) / 1500f);
            ChunkDraw.square(ctx, cx, cz, y, ColorUtil.blend(col, 0xFFFFFFFF, pulse * 0.4f), (int) (fillAlpha.get() + 60 * pulse), true, true, 15, 1f);
            if (labels.isOn()) {
                long ago = (now - c.last) / 1000;
                String t = "Activity " + (int) heat + "  " + summary(c) + "  · " + (ago < 1 ? "now" : ago + "s ago");
                Projection.label(ctx, t, (cx << 4) + 8, y + 1.2, (cz << 4) + 8, col);
            }
            if (tracers.isOn())
                Projection.tracer(ctx, sw / 2.0, sh / 2.0, (cx << 4) + 8, y, (cz << 4) + 8, 1f, ColorUtil.withAlpha(col, 150));
        }
        if (markers.isOn()) {
            for (Event ev : recent) {
                float t = (now - ev.time()) / 4000f;
                if (t >= 1) continue;
                BlockPos p = ev.pos();
                double g = 0.06 * (1 - t);
                int col = switch (ev.kind()) {
                    case PLACE -> 0xFF4DFF88; case BREAK -> 0xFFFF4D5E; case CONTAINER -> 0xFFFFB347;
                    case INTERACT -> 0xFF7AD7FF; case MINING -> 0xFFFFE14D; default -> 0xFFFFFFFF;
                };
                Projection.box3D(ctx, p.getX() - g, p.getY() - g, p.getZ() - g, p.getX() + 1 + g, p.getY() + 1 + g, p.getZ() + 1 + g,
                        1.5f, ColorUtil.withAlpha(col, (int) (255 * (1 - t))));
            }
        }
    }

    @Override
    public void onHud(DrawContext ctx, float td) {
        if (!hud.isOn()) return;
        long now = System.currentTimeMillis();
        double hl = halfLife.get() * 1000, min = minHeat.get();
        List<long[]> top = new ArrayList<>(); // key, heat*100
        for (var e : chunks.long2ObjectEntrySet()) {
            double h = e.getValue().heatNow(now, hl);
            if (h >= min) top.add(new long[]{e.getLongKey(), (long) (h * 100)});
        }
        if (top.isEmpty()) return;
        top.sort((a, b) -> Long.compare(b[1], a[1]));
        var font = mc.textRenderer;
        int rows = Math.min(5, top.size());
        List<String> lines = new ArrayList<>();
        for (int i = 0; i < rows; i++) {
            long k = top.get(i)[0];
            int x = (ChunkPos.getPackedX(k) << 4) + 8, z = (ChunkPos.getPackedZ(k) << 4) + 8;
            int dist = (int) Math.sqrt(mc.player.squaredDistanceTo(x, mc.player.getY(), z));
            lines.add(x + ", " + z + "  " + dist + "m  • " + top.get(i)[1] / 100);
        }
        int w = font.getWidth("Activity");
        for (String l : lines) w = Math.max(w, font.getWidth(l) + 8);
        int x = 4, y = ctx.getScaledWindowHeight() / 2 + 40;
        RenderUtil.hudBox(ctx, x, y, w + 10, rows * 10 + 18);
        ctx.drawText(font, "Activity", x + 5, y + 4, Theme.accent(), false);
        for (int i = 0; i < rows; i++) {
            int col = heatColor(top.get(i)[1] / 100.0, min);
            RenderUtil.circle(ctx, x + 7.5f, y + 18.5f + i * 10, 2, col);
            ctx.drawText(font, lines.get(i), x + 13, y + 15 + i * 10, Theme.TEXT, false);
        }
    }
}
