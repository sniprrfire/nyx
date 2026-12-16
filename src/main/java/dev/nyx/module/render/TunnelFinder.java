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
import net.minecraft.block.BlockState;
import net.minecraft.client.gui.DrawContext;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.math.ChunkPos;
import net.minecraft.world.chunk.WorldChunk;

import java.util.ArrayList;
import java.util.List;

/**
 * Finds straight, enclosed 1-wide tunnels (the kind players dig to reach a hidden base).
 * A tunnel cell = air column of the set height, solid floor + ceiling, solid walls on both sides.
 * Only runs of at least Min Length in a straight line are reported, which filters out caves.
 */
public class TunnelFinder extends Module {
    private final NumberSetting minLength = add(new NumberSetting("Min Length", "Straight blocks needed", 10, 4, 48, 1));
    private final NumberSetting height = add(new NumberSetting("Height", "Tunnel height (2 = player tunnel)", 2, 2, 3, 1));
    private final NumberSetting minY = add(new NumberSetting("Min Y", "", -60, -64, 320, 1));
    private final NumberSetting maxY = add(new NumberSetting("Max Y", "", 50, -64, 320, 1));
    private final BooleanSetting tracers = add(new BooleanSetting("Tracers", "Lines to tunnels", false));
    private final ColorSetting color = add(new ColorSetting("Color", "", 0xFFFFAA33));
    private final BooleanSetting notify = add(new BooleanSetting("Notify", "Chat message for new tunnels", true));
    private final BooleanSetting logFile = add(new BooleanSetting("Log File", "Append to config/nyx/tunnels.txt", true));
    private final NumberSetting chunksPerTick = add(new NumberSetting("Chunks/Tick", "Scan speed (tunnels are costly)", 1, 1, 6, 1));

    /** Segment from (x1,y,z1) to (x2,y,z2) inclusive. */
    private record Tunnel(int x1, int y, int z1, int x2, int z2) {
        int length() { return Math.max(Math.abs(x2 - x1), Math.abs(z2 - z1)) + 1; }
    }

    private final Long2ObjectOpenHashMap<List<Tunnel>> found = new Long2ObjectOpenHashMap<>();
    private final LongOpenHashSet announced = new LongOpenHashSet();
    private final LongArrayList queue = new LongArrayList();
    private final BlockPos.Mutable mp = new BlockPos.Mutable();
    private Object lastWorld;
    private int total;

    public TunnelFinder() {
        super("TunnelFinder", "Finds player-dug tunnels underground", Category.BASE);
    }

    @Override public String getSuffix() { return String.valueOf(total); }
    @Override protected void onEnable() { found.clear(); queue.clear(); total = 0; }
    @Override protected void onDisable() { found.clear(); queue.clear(); total = 0; }

    @Override
    public void onTick() {
        if (lastWorld != mc.world) { found.clear(); announced.clear(); queue.clear(); lastWorld = mc.world; }

        if (queue.isEmpty()) {
            int r = mc.options.getClampedViewDistance();
            int pcx = mc.player.getChunkPos().x, pcz = mc.player.getChunkPos().z;
            var cm = mc.world.getChunkManager();
            found.keySet().removeIf((long k) -> cm.getWorldChunk(ChunkPos.getPackedX(k), ChunkPos.getPackedZ(k)) == null);
            for (int cx = pcx - r; cx <= pcx + r; cx++)
                for (int cz = pcz - r; cz <= pcz + r; cz++)
                    if (cm.getWorldChunk(cx, cz) != null) queue.add(ChunkPos.toLong(cx, cz));
            int t = 0;
            for (List<Tunnel> l : found.values()) t += l.size();
            total = t;
            return;
        }

        for (int n = chunksPerTick.getInt(); n > 0 && !queue.isEmpty(); n--) {
            long key = queue.removeLong(queue.size() - 1);
            WorldChunk chunk = mc.world.getChunkManager().getWorldChunk(ChunkPos.getPackedX(key), ChunkPos.getPackedZ(key));
            if (chunk == null) { found.remove(key); continue; }
            List<Tunnel> list = scan(chunk);
            if (list.isEmpty()) { found.remove(key); continue; }
            found.put(key, list);
            if (announced.add(key)) {
                Tunnel t = list.get(0);
                if (notify.isOn()) ChatUtil.info("§6Tunnel§7 (" + t.length() + " long) at §f" + t.x1() + " " + t.y() + " " + t.z1());
                if (logFile.isOn()) FinderLog.append("tunnels.txt", t.x1(), t.y(), t.z1(), t.length() + " blocks");
            }
        }
    }

    private List<Tunnel> scan(WorldChunk chunk) {
        List<Tunnel> out = new ArrayList<>(0);
        int h = height.getInt(), min = minLength.getInt();
        int lo = Math.max(minY.getInt(), mc.world.getBottomY() + 1);
        int hi = Math.min(maxY.getInt(), mc.world.getTopYInclusive() - h);
        int bx = chunk.getPos().getStartX(), bz = chunk.getPos().getStartZ();

        for (int x = bx; x < bx + 16; x++)
            for (int z = bz; z < bz + 16; z++)
                for (int y = lo; y <= hi; y++) {
                    // cheap rejection inside this chunk first
                    if (!chunk.getBlockState(mp.set(x, y, z)).isAir()) continue;
                    for (int axis = 0; axis < 2; axis++) {
                        int dx = axis == 0 ? 1 : 0, dz = axis == 0 ? 0 : 1;
                        if (!cell(x, y, z, axis, h) || cell(x - dx, y, z - dz, axis, h)) continue; // only from a start
                        int len = 1;
                        while (len < 96 && cell(x + dx * len, y, z + dz * len, axis, h)) len++;
                        if (len >= min) out.add(new Tunnel(x, y, z, x + dx * (len - 1), z + dz * (len - 1)));
                    }
                }
        return out;
    }

    /** axis 0 = tunnel runs along X (walls on Z sides), axis 1 = along Z. */
    private boolean cell(int x, int y, int z, int axis, int h) {
        for (int i = 0; i < h; i++) if (!air(x, y + i, z)) return false;
        if (!solid(x, y - 1, z) || !solid(x, y + h, z)) return false;
        int wx = axis == 0 ? 0 : 1, wz = axis == 0 ? 1 : 0;
        for (int i = 0; i < h; i++)
            if (!solid(x + wx, y + i, z + wz) || !solid(x - wx, y + i, z - wz)) return false;
        return true;
    }

    private boolean air(int x, int y, int z) { return mc.world.getBlockState(mp.set(x, y, z)).isAir(); }

    private boolean solid(int x, int y, int z) {
        BlockState s = mc.world.getBlockState(mp.set(x, y, z));
        return s.isSolidBlock(mc.world, mp);
    }

    public void render2D(DrawContext ctx, int sw, int sh) {
        int c = color.get(), h = height.getInt(), tc = ColorUtil.withAlpha(c, 160);
        for (List<Tunnel> list : found.values())
            for (Tunnel t : list) {
                int x1 = Math.min(t.x1(), t.x2()), x2 = Math.max(t.x1(), t.x2());
                int z1 = Math.min(t.z1(), t.z2()), z2 = Math.max(t.z1(), t.z2());
                Projection.box3D(ctx, x1, t.y(), z1, x2 + 1, t.y() + h, z2 + 1, 1.25f, c);
                if (tracers.isOn()) Projection.tracer(ctx, sw / 2.0, sh / 2.0, (x1 + x2 + 1) / 2.0, t.y() + 1, (z1 + z2 + 1) / 2.0, 1f, tc);
            }
    }
}
