package dev.nyx.module.render;

import dev.nyx.module.Category;
import dev.nyx.module.Module;
import dev.nyx.setting.BooleanSetting;
import dev.nyx.setting.ColorSetting;
import dev.nyx.setting.NumberSetting;
import dev.nyx.util.ColorUtil;
import dev.nyx.util.Projection;
import it.unimi.dsi.fastutil.longs.Long2ObjectOpenHashMap;
import it.unimi.dsi.fastutil.longs.LongArrayList;
import net.minecraft.block.*;
import net.minecraft.client.gui.DrawContext;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.math.ChunkPos;
import net.minecraft.world.chunk.ChunkSection;
import net.minecraft.world.chunk.WorldChunk;

import java.util.ArrayList;
import java.util.List;
import java.util.function.Predicate;

/**
 * Highlights base-indicating blocks in all loaded chunks.
 * Scans incrementally (a few chunks per tick) and skips chunk sections whose palette
 * doesn't contain any wanted block, so it stays cheap even at high render distance.
 */
public class BlockESP extends Module {
    private final BooleanSetting beacons = add(new BooleanSetting("Beacons", "", true));
    private final BooleanSetting anchors = add(new BooleanSetting("Respawn Anchors", "", true));
    private final BooleanSetting beds = add(new BooleanSetting("Beds", "", true));
    private final BooleanSetting portals = add(new BooleanSetting("Nether Portals", "", true));
    private final BooleanSetting enchanting = add(new BooleanSetting("Enchant Tables", "", true));
    private final BooleanSetting anvils = add(new BooleanSetting("Anvils", "", false));
    private final BooleanSetting brewing = add(new BooleanSetting("Brewing Stands", "", false));
    private final BooleanSetting crafters = add(new BooleanSetting("Crafters", "", false));
    private final BooleanSetting obsidian = add(new BooleanSetting("Obsidian", "Placed obsidian (portals, bunkers)", false));

    private final ColorSetting color = add(new ColorSetting("Color", "", 0xFF55AAFF));
    private final BooleanSetting tracers = add(new BooleanSetting("Tracers", "Lines to blocks", false));
    private final NumberSetting chunksPerTick = add(new NumberSetting("Chunks/Tick", "Scan speed (higher = faster, more CPU)", 4, 1, 32, 1));
    private final NumberSetting maxRender = add(new NumberSetting("Max Render", "Max boxes drawn per frame", 1500, 100, 10000, 100));

    private final Long2ObjectOpenHashMap<List<BlockPos>> found = new Long2ObjectOpenHashMap<>();
    private final LongArrayList queue = new LongArrayList();
    private final Predicate<BlockState> wanted = this::isWanted;
    private Object lastWorld;
    private int total;

    public BlockESP() {
        super("BlockESP", "Highlights beacons, anchors, portals, beds...", Category.BASE);
    }

    @Override public String getSuffix() { return String.valueOf(total); }
    @Override protected void onEnable() { found.clear(); queue.clear(); total = 0; }
    @Override protected void onDisable() { found.clear(); queue.clear(); total = 0; }

    private boolean isWanted(BlockState s) {
        Block b = s.getBlock();
        return (beacons.isOn() && b == Blocks.BEACON)
                || (anchors.isOn() && b == Blocks.RESPAWN_ANCHOR)
                || (beds.isOn() && b instanceof BedBlock)
                || (portals.isOn() && b == Blocks.NETHER_PORTAL)
                || (enchanting.isOn() && b == Blocks.ENCHANTING_TABLE)
                || (anvils.isOn() && b instanceof AnvilBlock)
                || (brewing.isOn() && b == Blocks.BREWING_STAND)
                || (crafters.isOn() && b == Blocks.CRAFTER)
                || (obsidian.isOn() && (b == Blocks.OBSIDIAN || b == Blocks.CRYING_OBSIDIAN));
    }

    @Override
    public void onTick() {
        if (lastWorld != mc.world) { found.clear(); queue.clear(); lastWorld = mc.world; }

        // refill the queue with every loaded chunk once a full pass is done
        if (queue.isEmpty()) {
            int radius = mc.options.getClampedViewDistance() + 1;
            int pcx = mc.player.getChunkPos().x, pcz = mc.player.getChunkPos().z;
            var cm = mc.world.getChunkManager();
            // forget chunks that got unloaded
            found.keySet().removeIf((long k) -> cm.getWorldChunk(ChunkPos.getPackedX(k), ChunkPos.getPackedZ(k)) == null);
            for (int cx = pcx - radius; cx <= pcx + radius; cx++)
                for (int cz = pcz - radius; cz <= pcz + radius; cz++)
                    if (cm.getWorldChunk(cx, cz) != null) queue.add(ChunkPos.toLong(cx, cz));
            recount();
            return;
        }

        for (int n = chunksPerTick.getInt(); n > 0 && !queue.isEmpty(); n--) {
            long key = queue.removeLong(queue.size() - 1);
            WorldChunk chunk = mc.world.getChunkManager().getWorldChunk(ChunkPos.getPackedX(key), ChunkPos.getPackedZ(key));
            if (chunk == null) { found.remove(key); continue; }
            List<BlockPos> list = scan(chunk);
            if (list.isEmpty()) found.remove(key); else found.put(key, list);
        }
    }

    private List<BlockPos> scan(WorldChunk chunk) {
        List<BlockPos> out = new ArrayList<>(0);
        ChunkSection[] sections = chunk.getSectionArray();
        int baseX = chunk.getPos().getStartX(), baseZ = chunk.getPos().getStartZ();
        for (int i = 0; i < sections.length; i++) {
            ChunkSection sec = sections[i];
            if (sec == null || sec.isEmpty() || !sec.hasAny(wanted)) continue; // palette check: very cheap
            int baseY = mc.world.sectionIndexToCoord(i) << 4;
            for (int y = 0; y < 16; y++)
                for (int z = 0; z < 16; z++)
                    for (int x = 0; x < 16; x++)
                        if (wanted.test(sec.getBlockState(x, y, z))) out.add(new BlockPos(baseX + x, baseY + y, baseZ + z));
        }
        return out;
    }

    private void recount() {
        int t = 0;
        for (List<BlockPos> l : found.values()) t += l.size();
        total = t;
    }

    public void render2D(DrawContext ctx, int sw, int sh) {
        int c = color.get(), tc = ColorUtil.withAlpha(c, 180);
        int budget = maxRender.getInt();
        for (List<BlockPos> list : found.values()) {
            for (int i = 0, n = list.size(); i < n && budget > 0; i++, budget--) {
                BlockPos p = list.get(i);
                Projection.box3D(ctx, p.getX(), p.getY(), p.getZ(), p.getX() + 1, p.getY() + 1, p.getZ() + 1, 1f, c);
                if (tracers.isOn()) Projection.tracer(ctx, sw / 2.0, sh / 2.0, p.getX() + 0.5, p.getY() + 0.5, p.getZ() + 0.5, 1f, tc);
            }
            if (budget <= 0) break;
        }
    }
}
