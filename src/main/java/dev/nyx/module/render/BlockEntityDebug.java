package dev.nyx.module.render;

import dev.nyx.gui.RenderUtil;
import dev.nyx.gui.Theme;
import dev.nyx.module.Category;
import dev.nyx.module.Module;
import dev.nyx.setting.BooleanSetting;
import dev.nyx.setting.ColorSetting;
import dev.nyx.setting.ModeSetting;
import dev.nyx.setting.NumberSetting;
import dev.nyx.util.ColorUtil;
import dev.nyx.util.Projection;
import net.minecraft.block.entity.BlockEntity;
import net.minecraft.block.entity.SignBlockEntity;
import net.minecraft.client.gui.DrawContext;
import net.minecraft.registry.Registries;
import net.minecraft.util.math.BlockPos;
import net.minecraft.world.chunk.WorldChunk;

import java.util.ArrayList;
import java.util.EnumMap;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;

/**
 * Block Entity Debug: shows every block entity the server sent you (chunk packets carry them, plus
 * block-entity update packets), sorted into categories with their own colors. Also flashes blocks
 * that get live packets: someone opening a chest, editing a sign, a spawner/piston/note block firing...
 * Everything is cached and rescanned on an interval; only the nearest N are drawn.
 */
public class BlockEntityDebug extends Module {
    public enum Kind {
        STORAGE("Storage", 0xFFFFB347), MACHINE("Machines", 0xFF9AA0AA), SIGN("Signs", 0xFFE8D8A8),
        SPAWNER("Spawners", 0xFFFF4D5E), REDSTONE("Redstone", 0xFFFF6B3D), DECOR("Decoration", 0xFF7AD7FF),
        TECH("Technical", 0xFFC86BFF), OTHER("Other", 0xFFFFFFFF);
        final String label; final int color;
        Kind(String l, int c) { label = l; color = c; }
    }

    private static final Map<String, Kind> KINDS = new HashMap<>();
    private static void kind(Kind k, String... ids) { for (String id : ids) KINDS.put(id, k); }
    static {
        kind(Kind.STORAGE, "chest", "trapped_chest", "ender_chest", "barrel", "shulker_box", "chiseled_bookshelf", "decorated_pot", "shelf");
        kind(Kind.MACHINE, "furnace", "blast_furnace", "smoker", "hopper", "dropper", "dispenser", "brewing_stand", "crafter");
        kind(Kind.SIGN, "sign", "hanging_sign");
        kind(Kind.SPAWNER, "mob_spawner", "trial_spawner", "vault");
        kind(Kind.REDSTONE, "comparator", "daylight_detector", "piston", "sculk_sensor", "calibrated_sculk_sensor", "sculk_shrieker", "sculk_catalyst");
        kind(Kind.DECOR, "banner", "bed", "skull", "campfire", "bell", "lectern", "jukebox", "enchanting_table", "conduit", "beacon",
                "beehive", "brushable_block", "creaking_heart", "copper_golem_statue");
        kind(Kind.TECH, "command_block", "structure_block", "jigsaw", "end_portal", "end_gateway", "test_block", "test_instance_block");
    }

    private final NumberSetting range = add(new NumberSetting("Range", "Chunks around you to scan", 8, 1, 32, 1));
    private final NumberSetting maxDraw = add(new NumberSetting("Max Shown", "Only the nearest ones are drawn (keeps FPS up)", 400, 25, 3000, 25));
    private final NumberSetting interval = add(new NumberSetting("Scan Interval", "Ticks between rescans", 10, 1, 60, 1));
    private final ModeSetting render = add(new ModeSetting("Render", "", "Both", "Both", "Outline", "Fill"));
    private final NumberSetting lineWidth = add(new NumberSetting("Line Width", "", 1.5, 0.5, 4, 0.25));
    private final NumberSetting fillAlpha = add(new NumberSetting("Fill Opacity", "", 45, 5, 160, 5)).visibleWhen(() -> !render.is("Outline"));
    private final BooleanSetting fade = add(new BooleanSetting("Distance Fade", "Far boxes get fainter", true));
    private final BooleanSetting tracers = add(new BooleanSetting("Tracers", "", false));
    private final BooleanSetting labels = add(new BooleanSetting("Labels", "Type name above each block (nearest 40)", true));
    private final BooleanSetting signText = add(new BooleanSetting("Sign Text", "Show what's written on signs", true)).visibleWhen(labels::isOn);
    private final BooleanSetting activity = add(new BooleanSetting("Packet Activity", "Flash blocks the server sends live updates for (chest opened, sign edited...)", true));
    private final BooleanSetting summary = add(new BooleanSetting("HUD Summary", "Counts per category on screen", true));
    private final Map<Kind, BooleanSetting> show = new EnumMap<>(Kind.class);
    private final Map<Kind, ColorSetting> colors = new EnumMap<>(Kind.class);

    private record Found(BlockPos pos, Kind kind, String id, String text) {}
    private List<Found> found = new ArrayList<>();
    private final EnumMap<Kind, Integer> counts = new EnumMap<>(Kind.class);
    private static final Map<BlockPos, Long> pulses = new ConcurrentHashMap<>();
    private int timer;

    public BlockEntityDebug() {
        super("BlockEntityDebug", "ESP for every block entity the server sends (chests, signs, spawners...)", Category.RENDER);
        for (Kind k : Kind.values()) {
            BooleanSetting b = add(new BooleanSetting(k.label, "", k != Kind.REDSTONE && k != Kind.DECOR && k != Kind.OTHER));
            show.put(k, b);
            colors.put(k, add(new ColorSetting(k.label + " Color", "", k.color)).visibleWhen(b::isOn));
        }
    }

    @Override public boolean rendersWorld() { return true; }

    @Override public String getSuffix() { return Integer.toString(found.size()); }

    /** From the network mixin (main thread): the server sent a live packet about this block. */
    public static void onPacket(BlockPos pos) {
        if (pulses.size() > 512) pulses.clear();
        pulses.put(pos.toImmutable(), System.currentTimeMillis());
    }

    @Override
    public void onTick() {
        if (--timer > 0) return;
        timer = interval.getInt();
        scan();
    }

    private void scan() {
        List<Found> out = new ArrayList<>();
        counts.clear();
        int r = range.getInt();
        int pcx = mc.player.getChunkPos().x, pcz = mc.player.getChunkPos().z;
        var cm = mc.world.getChunkManager();
        for (int cx = pcx - r; cx <= pcx + r; cx++)
            for (int cz = pcz - r; cz <= pcz + r; cz++) {
                WorldChunk chunk = cm.getWorldChunk(cx, cz);
                if (chunk == null) continue;
                for (BlockEntity be : chunk.getBlockEntities().values()) {
                    var key = Registries.BLOCK_ENTITY_TYPE.getId(be.getType());
                    String id = key == null ? "unknown" : key.getPath();
                    Kind k = KINDS.getOrDefault(id, Kind.OTHER);
                    counts.merge(k, 1, Integer::sum);
                    if (!show.get(k).isOn()) continue;
                    String text = null;
                    if (be instanceof SignBlockEntity sign) {
                        StringBuilder sb = new StringBuilder();
                        for (int i = 0; i < 4; i++) {
                            String l = sign.getFrontText().getMessage(i, false).getString().trim();
                            if (!l.isEmpty()) sb.append(sb.length() > 0 ? " | " : "").append(l);
                        }
                        if (sb.length() > 0) text = sb.length() > 48 ? sb.substring(0, 48) + "..." : sb.toString();
                    }
                    out.add(new Found(be.getPos(), k, id, text));
                }
            }
        double px = mc.player.getX(), py = mc.player.getY(), pz = mc.player.getZ();
        out.sort((a, b) -> Double.compare(a.pos().getSquaredDistance(px, py, pz), b.pos().getSquaredDistance(px, py, pz)));
        if (out.size() > maxDraw.getInt()) out = new ArrayList<>(out.subList(0, maxDraw.getInt()));
        found = out;
    }

    @Override
    public void onWorldOverlay(DrawContext ctx, float td, int sw, int sh) {
        long now = System.currentTimeMillis();
        boolean outline = !render.is("Fill"), fill = !render.is("Outline");
        float lw = lineWidth.getFloat();
        double maxDist = range.get() * 16;
        int labelsLeft = 40, fillsLeft = 250; // fills are the expensive part: nearest 250 only
        for (Found f : found) {
            BlockPos p = f.pos();
            int base = colors.get(f.kind()).get();
            double dist = Math.sqrt(p.getSquaredDistance(mc.player.getX(), mc.player.getY(), mc.player.getZ()));
            float a = fade.isOn() ? (float) Math.max(0.25, 1 - dist / (maxDist + 1)) : 1f;
            // activity pulse
            Long pt = activity.isOn() ? pulses.get(p) : null;
            float pulse = 0;
            if (pt != null) {
                float t = (now - pt) / 1500f;
                if (t >= 1) pulses.remove(p); else pulse = 1 - t;
            }
            double grow = 0.08 * pulse;
            double x1 = p.getX() - grow, y1 = p.getY() - grow, z1 = p.getZ() - grow;
            double x2 = p.getX() + 1 + grow, y2 = p.getY() + 1 + grow, z2 = p.getZ() + 1 + grow;
            int col = pulse > 0 ? ColorUtil.blend(base, 0xFFFFFFFF, pulse * 0.7f) : base;
            if (fill && fillsLeft-- > 0) Projection.boxFill(ctx, x1, y1, z1, x2, y2, z2, ColorUtil.withAlpha(col, (int) (fillAlpha.get() * a + 120 * pulse)));
            if (outline) Projection.box3D(ctx, x1, y1, z1, x2, y2, z2, lw + 1.5f * pulse, ColorUtil.withAlpha(col, (int) (230 * a)));
            if (tracers.isOn())
                Projection.tracer(ctx, sw / 2.0, sh / 2.0, p.getX() + 0.5, p.getY() + 0.5, p.getZ() + 0.5, 1f, ColorUtil.withAlpha(col, (int) (160 * a)));
            if (labels.isOn() && labelsLeft > 0 && dist < 48) {
                labelsLeft--;
                String name = pretty(f.id());
                if (signText.isOn() && f.text() != null) name += ": " + f.text();
                if (pulse > 0) name += " •";
                Projection.label(ctx, name, p.getX() + 0.5, p.getY() + 1.25, p.getZ() + 0.5, ColorUtil.withAlpha(col, 255));
            }
        }
    }

    private static String pretty(String id) {
        StringBuilder sb = new StringBuilder();
        for (String w : id.split("_")) if (!w.isEmpty()) sb.append(sb.length() > 0 ? " " : "").append(Character.toUpperCase(w.charAt(0))).append(w.substring(1));
        return sb.toString().replace("Mob Spawner", "Spawner");
    }

    @Override
    public void onHud(DrawContext ctx, float td) {
        if (!summary.isOn() || counts.isEmpty()) return;
        var font = mc.textRenderer;
        List<String> lines = new ArrayList<>();
        List<Integer> cols = new ArrayList<>();
        for (Kind k : Kind.values()) {
            Integer n = counts.get(k);
            if (n == null || n == 0) continue;
            lines.add(k.label + "  " + n + (show.get(k).isOn() ? "" : " (hidden)"));
            cols.add(show.get(k).isOn() ? colors.get(k).get() : Theme.TEXT_DIM);
        }
        int w = 0;
        for (String l : lines) w = Math.max(w, font.getWidth(l) + 10);
        w = Math.max(w, font.getWidth("Block Entities") + 4);
        int x = 4, y = ctx.getScaledWindowHeight() / 2 - (lines.size() * 10 + 14) / 2;
        RenderUtil.hudBox(ctx, x, y, w + 10, lines.size() * 10 + 18);
        ctx.drawText(font, "Block Entities", x + 5, y + 4, Theme.accent(), false);
        for (int i = 0; i < lines.size(); i++) {
            int ly = y + 15 + i * 10;
            RenderUtil.circle(ctx, x + 7.5f, ly + 3.5f, 2, cols.get(i));
            ctx.drawText(font, lines.get(i), x + 13, ly, cols.get(i) == Theme.TEXT_DIM ? Theme.TEXT_DIM : Theme.TEXT, false);
        }
    }

    @Override protected void onDisable() { found = new ArrayList<>(); counts.clear(); pulses.clear(); }
}
