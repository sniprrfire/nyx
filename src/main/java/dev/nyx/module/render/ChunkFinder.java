package dev.nyx.module.render;

import dev.nyx.module.Category;
import dev.nyx.module.Module;
import dev.nyx.setting.BooleanSetting;
import dev.nyx.setting.ColorSetting;
import dev.nyx.setting.NumberSetting;
import dev.nyx.util.ChatUtil;
import dev.nyx.util.ColorUtil;
import dev.nyx.util.FinderLog;
import dev.nyx.util.Projection;
import it.unimi.dsi.fastutil.longs.Long2ObjectOpenHashMap;
import it.unimi.dsi.fastutil.longs.LongArrayList;
import it.unimi.dsi.fastutil.longs.LongOpenHashSet;
import net.minecraft.block.Block;
import net.minecraft.block.BlockState;
import net.minecraft.block.Blocks;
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
 * "Sus chunk" finder in the style of DonutSMP base-hunting clients.
 * Scores every loaded chunk by traces players leave underground:
 * <ul>
 *   <li><b>Rotated deepslate</b> – generated deepslate always stands on the Y axis; placed deepslate is often sideways.</li>
 *   <li><b>Underground light</b> – torches, lanterns, froglights... deep below the surface.</li>
 * </ul>
 * Strongholds and ancient cities can add a few lights, so tune Min Score to your server.
 */
public class ChunkFinder extends Module {
    private final BooleanSetting rotated = add(new BooleanSetting("Rotated Deepslate", "Sideways deepslate (placed by players)", true));
    private final NumberSetting rotatedWeight = add(new NumberSetting("Rotated Weight", "Score per rotated block", 1, 1, 5, 1)).visibleWhen(rotated::isOn);
    private final BooleanSetting lights = add(new BooleanSetting("Underground Light", "Torches, lanterns, froglights... below Max Y", true));
    private final NumberSetting lightMaxY = add(new NumberSetting("Light Max Y", "Only count lights at or below this Y", 30, -64, 120, 1)).visibleWhen(lights::isOn);
    private final NumberSetting lightWeight = add(new NumberSetting("Light Weight", "Score per light", 2, 1, 5, 1)).visibleWhen(lights::isOn);
    private final NumberSetting minScore = add(new NumberSetting("Min Score", "Score needed to flag a chunk", 4, 1, 50, 1));

    private final BooleanSetting showBlocks = add(new BooleanSetting("Show Blocks", "Box every indicator block", true));
    private final BooleanSetting tracers = add(new BooleanSetting("Tracers", "Lines to flagged chunks", false));
    private final ColorSetting color = add(new ColorSetting("Color", "", 0xFFFF55FF));
    private final BooleanSetting notify = add(new BooleanSetting("Notify", "Chat message for new hits", true));
    private final BooleanSetting logFile = add(new BooleanSetting("Log File", "Append to config/nyx/chunks.txt", true));
    private final NumberSetting chunksPerTick = add(new NumberSetting("Chunks/Tick", "Scan speed", 3, 1, 16, 1));

    private static final Set<Block> LIGHTS = Set.of(
            Blocks.TORCH, Blocks.WALL_TORCH, Blocks.SOUL_TORCH, Blocks.SOUL_WALL_TORCH,
            Blocks.LANTERN, Blocks.SOUL_LANTERN, Blocks.GLOWSTONE, Blocks.SEA_LANTERN, Blocks.JACK_O_LANTERN,
            Blocks.OCHRE_FROGLIGHT, Blocks.VERDANT_FROGLIGHT, Blocks.PEARLESCENT_FROGLIGHT,
            Blocks.END_ROD, Blocks.REDSTONE_LAMP, Blocks.SHROOMLIGHT, Blocks.CAMPFIRE, Blocks.SOUL_CAMPFIRE);

    private static final class Hit {
        int rotated, lights, score, minY = Integer.MAX_VALUE, maxY = Integer.MIN_VALUE;
        final List<BlockPos> blocks = new ArrayList<>();
    }

    private final Long2ObjectOpenHashMap<Hit> hits = new Long2ObjectOpenHashMap<>();
    private final LongOpenHashSet announced = new LongOpenHashSet();
    private final LongArrayList queue = new LongArrayList();
    private final Predicate<BlockState> anyIndicator = s -> isRotated(s) || isLight(s);
    private Object lastWorld;

    public ChunkFinder() {
        super("ChunkFinder", "Flags chunks with player traces underground", Category.BASE);
    }

    @Override public String getSuffix() { return String.valueOf(hits.size()); }
    @Override protected void onEnable() { hits.clear(); queue.clear(); }
    @Override protected void onDisable() { hits.clear(); queue.clear(); }

    private boolean isRotated(BlockState s) {
        return rotated.isOn() && s.isOf(Blocks.DEEPSLATE) && s.get(Properties.AXIS) != Direction.Axis.Y;
    }

    private boolean isLight(BlockState s) {
        return lights.isOn() && LIGHTS.contains(s.getBlock());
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
            if (h == null || h.score < minScore.getInt()) { hits.remove(key); continue; }
            hits.put(key, h);
            if (announced.add(key)) announce(chunk.getPos(), h);
        }
    }

    private Hit scan(WorldChunk chunk) {
        boolean overworld = mc.world.getRegistryKey() == World.OVERWORLD;
        int maxLightY = lightMaxY.getInt();
        Hit h = null;
        ChunkSection[] sections = chunk.getSectionArray();
        int bx = chunk.getPos().getStartX(), bz = chunk.getPos().getStartZ();
        for (int i = 0; i < sections.length; i++) {
            ChunkSection sec = sections[i];
            if (sec == null || sec.isEmpty() || !sec.hasAny(anyIndicator)) continue;
            int by = mc.world.sectionIndexToCoord(i) << 4;
            for (int y = 0; y < 16; y++) {
                int wy = by + y;
                for (int z = 0; z < 16; z++)
                    for (int x = 0; x < 16; x++) {
                        BlockState s = sec.getBlockState(x, y, z);
                        boolean r = isRotated(s);
                        boolean l = !r && overworld && wy <= maxLightY && isLight(s);
                        if (!r && !l) continue;
                        if (h == null) h = new Hit();
                        if (r) { h.rotated++; h.score += rotatedWeight.getInt(); }
                        else { h.lights++; h.score += lightWeight.getInt(); }
                        h.minY = Math.min(h.minY, wy);
                        h.maxY = Math.max(h.maxY, wy);
                        if (h.blocks.size() < 128) h.blocks.add(new BlockPos(bx + x, wy, bz + z));
                    }
            }
        }
        return h;
    }

    private void announce(ChunkPos cp, Hit h) {
        int x = cp.getCenterX(), z = cp.getCenterZ(), y = (h.minY + h.maxY) / 2;
        String info = "score " + h.score + " (rotated " + h.rotated + ", lights " + h.lights + ")";
        if (notify.isOn()) ChatUtil.info("§dSus chunk§7 at §f" + x + " " + y + " " + z + "§7 – " + info);
        if (logFile.isOn()) FinderLog.append("chunks.txt", x, y, z, info);
    }

    public void render2D(DrawContext ctx, int sw, int sh) {
        int c = color.get(), dim = ColorUtil.withAlpha(c, 140);
        for (var e : hits.long2ObjectEntrySet()) {
            Hit h = e.getValue();
            int x0 = ChunkPos.getPackedX(e.getLongKey()) << 4, z0 = ChunkPos.getPackedZ(e.getLongKey()) << 4;
            Projection.box3D(ctx, x0, h.minY, z0, x0 + 16, h.maxY + 1, z0 + 16, 1.5f, c);
            Projection.label(ctx, "Sus " + h.score + "  R" + h.rotated + " L" + h.lights, x0 + 8, h.maxY + 1.5, z0 + 8, c);
            if (showBlocks.isOn())
                for (BlockPos p : h.blocks)
                    Projection.box3D(ctx, p.getX(), p.getY(), p.getZ(), p.getX() + 1, p.getY() + 1, p.getZ() + 1, 1f, dim);
            if (tracers.isOn())
                Projection.tracer(ctx, sw / 2.0, sh / 2.0, x0 + 8, (h.minY + h.maxY) / 2.0, z0 + 8, 1f, dim);
        }
    }
}
