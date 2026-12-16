package dev.nyx.module.render;

import dev.nyx.module.Category;
import dev.nyx.module.Module;
import dev.nyx.setting.BooleanSetting;
import dev.nyx.setting.ColorSetting;
import dev.nyx.setting.ModeSetting;
import dev.nyx.setting.NumberSetting;
import dev.nyx.util.Projection;
import it.unimi.dsi.fastutil.longs.LongArrayList;
import it.unimi.dsi.fastutil.longs.LongOpenHashSet;
import net.minecraft.block.BlockState;
import net.minecraft.client.gui.DrawContext;
import net.minecraft.fluid.FluidState;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.math.ChunkPos;
import net.minecraft.world.chunk.ChunkSection;
import net.minecraft.world.chunk.WorldChunk;

/**
 * Chunk tracing via the classic liquid-flow trick.
 * <ul>
 *   <li><b>New</b> (red): the server sends flowing-liquid block updates right after the chunk – liquids are
 *   still settling, so nobody has been there before.</li>
 *   <li><b>Old</b> (green): the chunk already arrives with flowing liquids in it and no updates follow –
 *   it was generated earlier, i.e. someone loaded it before you.</li>
 * </ul>
 * A trail of old chunks through new terrain usually leads to a player or a base.
 * Works best on vanilla-like servers; heavily modified servers may batch or drop these updates.
 */
public class NewChunks extends Module {
    private final BooleanSetting showNew = add(new BooleanSetting("Show New", "", true));
    private final ColorSetting newColor = add(new ColorSetting("New Color", "", 0xFFFF4444)).visibleWhen(showNew::isOn);
    private final BooleanSetting showOld = add(new BooleanSetting("Show Old", "", true));
    private final ColorSetting oldColor = add(new ColorSetting("Old Color", "", 0xFF44FF66)).visibleWhen(showOld::isOn);
    private final ModeSetting style = add(new ModeSetting("Style", "", "Both", "Both", "Fill", "Outline"));
    private final NumberSetting fillAlpha = add(new NumberSetting("Fill Opacity", "", 45, 5, 150, 5)).visibleWhen(() -> !style.is("Outline"));
    private final BooleanSetting merge = add(new BooleanSetting("Merge Areas", "Only outline the border of groups of chunks (cleaner)", true));
    private final NumberSetting renderDist = add(new NumberSetting("Render Chunks", "Max chunk distance drawn", 16, 4, 64, 1));

    private final LongOpenHashSet newChunks = new LongOpenHashSet();
    private final LongOpenHashSet oldChunks = new LongOpenHashSet();
    private final LongOpenHashSet checked = new LongOpenHashSet();
    private final LongArrayList pending = new LongArrayList();
    private Object lastWorld;

    public NewChunks() {
        super("NewChunks", "Marks new vs. already-visited chunks", Category.BASE);
    }

    @Override public String getSuffix() { return newChunks.size() + "/" + oldChunks.size(); }
    @Override protected void onDisable() { newChunks.clear(); oldChunks.clear(); checked.clear(); }

    private static boolean flowing(FluidState f) { return !f.isEmpty() && !f.isStill(); }

    /** Called from ClientPlayNetworkHandlerMixin on the main thread for every block update. */
    public void onBlockUpdate(BlockPos pos, BlockState state) {
        if (!flowing(state.getFluidState())) return;
        long key = ChunkPos.toLong(pos.getX() >> 4, pos.getZ() >> 4);
        if (newChunks.add(key)) oldChunks.remove(key);
    }

    @Override
    public void onTick() {
        if (lastWorld != mc.world) { newChunks.clear(); oldChunks.clear(); checked.clear(); lastWorld = mc.world; }

        // classify chunks we haven't looked at yet: arrives with flowing liquid -> old (unless updates mark it new)
        int r = mc.options.getClampedViewDistance() + 1;
        int pcx = mc.player.getChunkPos().x, pcz = mc.player.getChunkPos().z;
        var cm = mc.world.getChunkManager();
        pending.clear();
        for (int cx = pcx - r; cx <= pcx + r; cx++)
            for (int cz = pcz - r; cz <= pcz + r; cz++) {
                long key = ChunkPos.toLong(cx, cz);
                if (!checked.contains(key) && cm.getWorldChunk(cx, cz) != null) pending.add(key);
            }
        for (int i = 0, n = Math.min(pending.size(), 8); i < n; i++) {
            long key = pending.getLong(i);
            checked.add(key);
            WorldChunk chunk = cm.getWorldChunk(ChunkPos.getPackedX(key), ChunkPos.getPackedZ(key));
            if (chunk != null && !newChunks.contains(key) && hasFlowingLiquid(chunk)) oldChunks.add(key);
        }
    }

    private boolean hasFlowingLiquid(WorldChunk chunk) {
        for (ChunkSection sec : chunk.getSectionArray()) {
            if (sec == null || sec.isEmpty()) continue;
            if (sec.hasAny(s -> flowing(s.getFluidState()))) return true;
        }
        return false;
    }

    /** Squares are always at ground level (sea level of the dimension), never at your feet. */
    public void render2D(DrawContext ctx) {
        double y = dev.nyx.util.ChunkDraw.groundY();
        int pcx = mc.player.getChunkPos().x, pcz = mc.player.getChunkPos().z, max = renderDist.getInt();
        if (showOld.isOn()) draw(ctx, oldChunks, y, pcx, pcz, max, oldColor.get());
        if (showNew.isOn()) draw(ctx, newChunks, y + 0.01, pcx, pcz, max, newColor.get());
    }

    private void draw(DrawContext ctx, LongOpenHashSet set, double y, int pcx, int pcz, int max, int color) {
        boolean fill = !style.is("Outline"), outline = !style.is("Fill");
        var it = set.iterator();
        while (it.hasNext()) {
            long k = it.nextLong();
            int cx = ChunkPos.getPackedX(k), cz = ChunkPos.getPackedZ(k);
            if (Math.abs(cx - pcx) > max || Math.abs(cz - pcz) > max) continue;
            int edges = 15;
            if (merge.isOn()) {
                if (set.contains(ChunkPos.toLong(cx, cz - 1))) edges &= ~1;
                if (set.contains(ChunkPos.toLong(cx + 1, cz))) edges &= ~2;
                if (set.contains(ChunkPos.toLong(cx, cz + 1))) edges &= ~4;
                if (set.contains(ChunkPos.toLong(cx - 1, cz))) edges &= ~8;
            }
            float fade = dev.nyx.util.ChunkDraw.fade(cx, cz, max);
            dev.nyx.util.ChunkDraw.square(ctx, cx, cz, y, color, fillAlpha.getInt(), fill, outline, edges, fade);
        }
    }
}
