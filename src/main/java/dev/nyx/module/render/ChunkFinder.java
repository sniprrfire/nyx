package dev.nyx.module.render;

import dev.nyx.module.Category;
import dev.nyx.module.Module;
import dev.nyx.setting.BooleanSetting;
import dev.nyx.setting.ColorSetting;
import dev.nyx.setting.ModeSetting;
import dev.nyx.setting.NumberSetting;
import dev.nyx.util.ChatUtil;
import dev.nyx.util.ChunkDraw;
import dev.nyx.util.ColorUtil;
import dev.nyx.util.FinderLog;
import dev.nyx.util.Projection;
import it.unimi.dsi.fastutil.longs.Long2ObjectOpenHashMap;
import it.unimi.dsi.fastutil.longs.LongArrayList;
import it.unimi.dsi.fastutil.longs.LongOpenHashSet;
import net.minecraft.block.AbstractFurnaceBlock;
import net.minecraft.block.AnvilBlock;
import net.minecraft.block.BedBlock;
import net.minecraft.block.Block;
import net.minecraft.block.BlockState;
import net.minecraft.block.Blocks;
import net.minecraft.block.ShulkerBoxBlock;
import net.minecraft.client.gui.DrawContext;
import net.minecraft.state.property.Properties;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.math.ChunkPos;
import net.minecraft.util.math.Direction;
import net.minecraft.world.World;
import net.minecraft.world.chunk.ChunkSection;
import net.minecraft.world.chunk.WorldChunk;

import java.util.ArrayList;
import java.util.List;
import java.util.Set;
import java.util.function.Predicate;

/**
 * "Sus chunk" finder, reworked so normal caving doesn't flag everything.
 * A chunk needs real base evidence, scored by signal type:
 * <ul>
 *   <li><b>Base blocks</b> (never natural): shulkers, ender chests, beacons, anchors, enchanting tables, lodestones - strong</li>
 *   <li><b>Storage / crafting underground</b>: chests, barrels, hoppers, furnaces, crafting tables, beds, anvils</li>
 *   <li><b>Redstone underground</b>: pistons, observers, repeaters, comparators, droppers</li>
 *   <li><b>Light clusters</b>: only counts when a chunk has MANY lights (a mining trail of a few torches is ignored)</li>
 *   <li><b>Rotated deepslate</b>: only counts from 3 blocks up (single odd blocks are ignored)</li>
 * </ul>
 * Chunks with natural structures (strongholds, dungeons, ancient cities, trial chambers, monuments, mineshafts)
 * ignore storage, lights and redstone, since those structures generate them. By default a chunk also needs
 * two different signal types, or a base block, before it's flagged.
 */
public class ChunkFinder extends Module {
    private enum Sig { BASE, STORAGE, REDSTONE, LIGHT, ROTATED }

    private final ModeSetting sensitivity = add(new ModeSetting("Sensitivity", "Low = only obvious bases, High = more hits", "Medium", "Low", "Medium", "High", "Custom"));
    private final NumberSetting minScore = add(new NumberSetting("Min Score", "", 12, 3, 80, 1)).visibleWhen(() -> sensitivity.is("Custom"));
    private final BooleanSetting requireTwo = add(new BooleanSetting("Need 2 Signals", "Flag only with two different kinds of evidence (or a base block)", true));
    private final BooleanSetting ignoreStructures = add(new BooleanSetting("Ignore Structures", "Strongholds, dungeons, ancient cities, trial chambers, monuments, mineshafts", true));
    private final NumberSetting maxY = add(new NumberSetting("Underground Y", "Storage / lights / redstone only count at or below this Y", 40, -64, 120, 1));

    private final BooleanSetting sigBase = add(new BooleanSetting("Base Blocks", "Shulkers, ender chests, beacons, anchors, enchanting tables...", true));
    private final BooleanSetting sigStorage = add(new BooleanSetting("Storage & Crafting", "Chests, barrels, hoppers, furnaces, crafting tables, beds, anvils", true));
    private final BooleanSetting sigRedstone = add(new BooleanSetting("Redstone", "Pistons, observers, repeaters, comparators...", true));
    private final BooleanSetting sigLight = add(new BooleanSetting("Light Clusters", "Many lights in one chunk", true));
    private final NumberSetting lightMin = add(new NumberSetting("Min Lights", "Lights needed before they count at all", 8, 3, 40, 1)).visibleWhen(sigLight::isOn);
    private final BooleanSetting sigRotated = add(new BooleanSetting("Rotated Deepslate", "Sideways deepslate (placed with silk touch)", true));

    private final NumberSetting fillAlpha = add(new NumberSetting("Fill Opacity", "", 30, 0, 120, 5));
    private final BooleanSetting scoreColor = add(new BooleanSetting("Color By Score", "Yellow = weak, red = strong", true));
    private final ColorSetting color = add(new ColorSetting("Color", "", 0xFFFF55FF)).visibleWhen(() -> !scoreColor.isOn());
    private final BooleanSetting showBlocks = add(new BooleanSetting("Show Blocks", "Box every evidence block", true));
    private final BooleanSetting tracers = add(new BooleanSetting("Tracers", "Lines to flagged chunks", false));
    private final BooleanSetting notify = add(new BooleanSetting("Notify", "Chat message for new hits", true));
    private final BooleanSetting logFile = add(new BooleanSetting("Log File", "Append to config/nyx/chunks.txt", true));
    private final NumberSetting chunksPerTick = add(new NumberSetting("Chunks/Tick", "Scan speed", 3, 1, 16, 1));

    private static final Set<Block> BASE = Set.of(Blocks.ENDER_CHEST, Blocks.BEACON, Blocks.RESPAWN_ANCHOR,
            Blocks.ENCHANTING_TABLE, Blocks.LODESTONE);
    private static final Set<Block> STORAGE = Set.of(Blocks.CHEST, Blocks.TRAPPED_CHEST, Blocks.BARREL, Blocks.HOPPER,
            Blocks.CRAFTING_TABLE, Blocks.BREWING_STAND, Blocks.SMITHING_TABLE, Blocks.GRINDSTONE, Blocks.STONECUTTER, Blocks.CRAFTER);
    private static final Set<Block> REDSTONE = Set.of(Blocks.PISTON, Blocks.STICKY_PISTON, Blocks.OBSERVER, Blocks.REPEATER,
            Blocks.COMPARATOR, Blocks.DROPPER, Blocks.DAYLIGHT_DETECTOR, Blocks.TARGET);
    private static final Set<Block> LIGHTS = Set.of(Blocks.TORCH, Blocks.WALL_TORCH, Blocks.LANTERN, Blocks.JACK_O_LANTERN,
            Blocks.OCHRE_FROGLIGHT, Blocks.VERDANT_FROGLIGHT, Blocks.PEARLESCENT_FROGLIGHT, Blocks.END_ROD,
            Blocks.REDSTONE_LAMP, Blocks.GLOWSTONE, Blocks.SHROOMLIGHT);
    /** Blocks that only generate in structures which also generate chests / lights / redstone. */
    private static final Set<Block> STRUCTURE = Set.of(Blocks.END_PORTAL_FRAME, Blocks.MOSSY_STONE_BRICKS, Blocks.CRACKED_STONE_BRICKS,
            Blocks.INFESTED_STONE_BRICKS, Blocks.INFESTED_MOSSY_STONE_BRICKS, Blocks.MOSSY_COBBLESTONE, Blocks.SPAWNER,
            Blocks.TRIAL_SPAWNER, Blocks.VAULT, Blocks.REINFORCED_DEEPSLATE, Blocks.SCULK_SHRIEKER, Blocks.PRISMARINE,
            Blocks.DARK_PRISMARINE, Blocks.COBWEB, Blocks.TUFF_BRICKS, Blocks.CHISELED_TUFF, Blocks.SUSPICIOUS_GRAVEL);

    private static final class Hit {
        final int[] count = new int[Sig.values().length];
        int score, minY = Integer.MAX_VALUE, maxY = Integer.MIN_VALUE;
        boolean structure;
        final List<BlockPos> blocks = new ArrayList<>();
        final List<Sig> kinds = new ArrayList<>();
    }

    private final Long2ObjectOpenHashMap<Hit> hits = new Long2ObjectOpenHashMap<>();
    private final LongOpenHashSet announced = new LongOpenHashSet();
    private final LongArrayList queue = new LongArrayList();
    private final Predicate<BlockState> interesting = s -> classify(s) != null || STRUCTURE.contains(s.getBlock());
    private Object lastWorld;

    public ChunkFinder() {
        super("ChunkFinder", "Flags chunks with real base evidence underground", Category.BASE);
    }

    @Override public String getSuffix() { return String.valueOf(hits.size()); }
    @Override protected void onEnable() { hits.clear(); queue.clear(); }
    @Override protected void onDisable() { hits.clear(); queue.clear(); }

    private int threshold() {
        return switch (sensitivity.get()) {
            case "Low" -> 20;
            case "High" -> 7;
            case "Custom" -> minScore.getInt();
            default -> 12;
        };
    }

    private Sig classify(BlockState s) {
        Block b = s.getBlock();
        if (sigBase.isOn() && (BASE.contains(b) || b instanceof ShulkerBoxBlock)) return Sig.BASE;
        if (sigStorage.isOn() && (STORAGE.contains(b) || b instanceof AbstractFurnaceBlock || b instanceof BedBlock || b instanceof AnvilBlock)) return Sig.STORAGE;
        if (sigRedstone.isOn() && REDSTONE.contains(b)) return Sig.REDSTONE;
        if (sigLight.isOn() && LIGHTS.contains(b)) return Sig.LIGHT;
        if (sigRotated.isOn() && s.isOf(Blocks.DEEPSLATE) && s.get(Properties.AXIS) != Direction.Axis.Y) return Sig.ROTATED;
        return null;
    }

    @Override
    public void onTick() {
        if (lastWorld != mc.world) { hits.clear(); announced.clear(); queue.clear(); lastWorld = mc.world; }

        if (queue.isEmpty()) {
            int r = mc.options.getClampedViewDistance() + 1;
            int pcx = mc.player.getChunkPos().x, pcz = mc.player.getChunkPos().z;
            var cm = mc.world.getChunkManager();
            hits.keySet().removeIf((long k) -> cm.getWorldChunk(ChunkPos.getPackedX(k), ChunkPos.getPackedZ(k)) == null);
            for (int cx = pcx - r; cx <= pcx + r; cx++)
                for (int cz = pcz - r; cz <= pcz + r; cz++)
                    if (cm.getWorldChunk(cx, cz) != null) queue.add(ChunkPos.toLong(cx, cz));
            return;
        }

        for (int n = chunksPerTick.getInt(); n > 0 && !queue.isEmpty(); n--) {
            long key = queue.removeLong(queue.size() - 1);
            WorldChunk chunk = mc.world.getChunkManager().getWorldChunk(ChunkPos.getPackedX(key), ChunkPos.getPackedZ(key));
            if (chunk == null) { hits.remove(key); continue; }
            Hit h = scan(chunk);
            if (h == null || !flagged(h)) { hits.remove(key); continue; }
            hits.put(key, h);
            if (announced.add(key)) announce(chunk.getPos(), h);
        }
    }

    private boolean flagged(Hit h) {
        int base = h.count[Sig.BASE.ordinal()];
        boolean structure = h.structure && ignoreStructures.isOn();
        int storage = structure ? 0 : h.count[Sig.STORAGE.ordinal()];
        int redstone = structure ? 0 : h.count[Sig.REDSTONE.ordinal()];
        int lights = structure ? 0 : h.count[Sig.LIGHT.ordinal()];
        int rotated = h.count[Sig.ROTATED.ordinal()];

        int sLight = lights >= lightMin.getInt() ? Math.min(12, lights) : 0;
        int sRot = rotated >= 3 ? Math.min(15, rotated) : 0;
        int sStorage = Math.min(30, storage * 3);
        int sRed = Math.min(16, redstone * 2);
        int sBase = base * 6;
        h.score = sBase + sStorage + sRed + sLight + sRot;
        h.kinds.clear();
        if (sBase > 0) h.kinds.add(Sig.BASE);
        if (sStorage > 0) h.kinds.add(Sig.STORAGE);
        if (sRed > 0) h.kinds.add(Sig.REDSTONE);
        if (sLight > 0) h.kinds.add(Sig.LIGHT);
        if (sRot > 0) h.kinds.add(Sig.ROTATED);
        if (h.score < threshold()) return false;
        return !requireTwo.isOn() || base > 0 || h.kinds.size() >= 2;
    }

    private Hit scan(WorldChunk chunk) {
        boolean overworld = mc.world.getRegistryKey() == World.OVERWORLD;
        int underY = maxY.getInt();
        Hit h = null;
        ChunkSection[] sections = chunk.getSectionArray();
        int bx = chunk.getPos().getStartX(), bz = chunk.getPos().getStartZ();
        for (int i = 0; i < sections.length; i++) {
            ChunkSection sec = sections[i];
            if (sec == null || sec.isEmpty() || !sec.hasAny(interesting)) continue;
            int by = mc.world.sectionIndexToCoord(i) << 4;
            for (int y = 0; y < 16; y++) {
                int wy = by + y;
                for (int z = 0; z < 16; z++)
                    for (int x = 0; x < 16; x++) {
                        BlockState s = sec.getBlockState(x, y, z);
                        if (STRUCTURE.contains(s.getBlock())) {
                            if (h == null) h = new Hit();
                            h.structure = true;
                            continue;
                        }
                        Sig sig = classify(s);
                        if (sig == null) continue;
                        // everything except base blocks / rotated deepslate only counts underground (and lights only in the overworld)
                        if ((sig == Sig.STORAGE || sig == Sig.REDSTONE || sig == Sig.LIGHT) && wy > underY) continue;
                        if (sig == Sig.LIGHT && !overworld) continue;
                        if (h == null) h = new Hit();
                        h.count[sig.ordinal()]++;
                        h.minY = Math.min(h.minY, wy);
                        h.maxY = Math.max(h.maxY, wy);
                        if (h.blocks.size() < 160) h.blocks.add(new BlockPos(bx + x, wy, bz + z));
                    }
            }
        }
        return h == null || h.minY == Integer.MAX_VALUE ? null : h;
    }

    private static String reasons(Hit h) {
        StringBuilder sb = new StringBuilder();
        for (Sig s : h.kinds) {
            if (sb.length() > 0) sb.append(" · ");
            int n = h.count[s.ordinal()];
            sb.append(n).append(switch (s) {
                case BASE -> " base"; case STORAGE -> " storage"; case REDSTONE -> " redstone";
                case LIGHT -> " lights"; case ROTATED -> " rotated";
            });
        }
        return sb.toString();
    }

    private void announce(ChunkPos cp, Hit h) {
        int x = cp.getCenterX(), z = cp.getCenterZ(), y = (h.minY + h.maxY) / 2;
        String info = "score " + h.score + " (" + reasons(h) + ")";
        if (notify.isOn()) ChatUtil.info("§dSus chunk§7 at §f" + x + " " + y + " " + z + "§7 – " + info);
        if (logFile.isOn()) FinderLog.append("chunks.txt", x, y, z, info);
    }

    private int colorFor(Hit h) {
        if (!scoreColor.isOn()) return color.get();
        float t = Math.min(1f, (h.score - threshold()) / 30f);
        return ColorUtil.blend(0xFFFFD84D, 0xFFFF3B5C, Math.max(0, t));
    }

    private static int blockColor(Sig s) {
        return switch (s) {
            case BASE -> 0xFFFF3B5C; case STORAGE -> 0xFFFFB347; case REDSTONE -> 0xFFFF6B3D;
            case LIGHT -> 0xFFFFE680; case ROTATED -> 0xFF9AA4FF;
        };
    }

    public void render2D(DrawContext ctx, int sw, int sh) {
        for (var e : hits.long2ObjectEntrySet()) {
            Hit h = e.getValue();
            int c = colorFor(h);
            int x0 = ChunkPos.getPackedX(e.getLongKey()) << 4, z0 = ChunkPos.getPackedZ(e.getLongKey()) << 4;
            ChunkDraw.glowBox(ctx, x0, h.minY, z0, x0 + 16, h.maxY + 1, z0 + 16, c, fillAlpha.getInt());
            Projection.label(ctx, "Sus " + h.score + "  " + reasons(h), x0 + 8, h.maxY + 1.6, z0 + 8, c);
            if (showBlocks.isOn() && mc.player.squaredDistanceTo(x0 + 8, mc.player.getY(), z0 + 8) < 96 * 96)
                for (BlockPos p : h.blocks) {
                    Sig s = classify(mc.world.getBlockState(p));
                    if (s == null) continue;
                    Projection.box3D(ctx, p.getX(), p.getY(), p.getZ(), p.getX() + 1, p.getY() + 1, p.getZ() + 1, 1f, ColorUtil.withAlpha(blockColor(s), 170));
                }
            if (tracers.isOn())
                Projection.tracer(ctx, sw / 2.0, sh / 2.0, x0 + 8, (h.minY + h.maxY) / 2.0, z0 + 8, 1f, ColorUtil.withAlpha(c, 150));
        }
    }
}
