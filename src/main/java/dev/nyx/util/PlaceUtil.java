package dev.nyx.util;

import net.minecraft.block.BlockState;
import net.minecraft.block.ShapeContext;
import net.minecraft.client.MinecraftClient;
import net.minecraft.item.BlockItem;
import net.minecraft.item.Item;
import net.minecraft.util.Hand;
import net.minecraft.util.hit.BlockHitResult;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.math.Direction;
import net.minecraft.util.math.Vec3d;

/** Block placement against a solid neighbor (used by Surround). */
public final class PlaceUtil {
    private static final MinecraftClient mc = MinecraftClient.getInstance();

    private PlaceUtil() {}

    /** True if a block could go here right now (replaceable + no entity in the way). */
    public static boolean canPlace(BlockPos pos, BlockState toPlace) {
        BlockState cur = mc.world.getBlockState(pos);
        if (!cur.isReplaceable()) return false;
        return mc.world.canPlace(toPlace, pos, ShapeContext.absent());
    }

    /** Places the held block at pos by clicking the face of a solid neighbor. Returns true if a click was sent. */
    public static boolean place(BlockPos pos, Hand hand, boolean swing) {
        for (Direction d : Direction.values()) {
            BlockPos n = pos.offset(d);
            BlockState ns = mc.world.getBlockState(n);
            if (ns.isAir() || ns.isReplaceable() || !ns.getFluidState().isEmpty()) continue;
            if (mc.world.getBlockEntity(n) != null) continue; // don't open chests/furnaces by accident
            Vec3d hit = Vec3d.ofCenter(pos).add(d.getOffsetX() * 0.5, d.getOffsetY() * 0.5, d.getOffsetZ() * 0.5);
            BlockHitResult bhr = new BlockHitResult(hit, d.getOpposite(), n, false);
            mc.interactionManager.interactBlock(mc.player, hand, bhr);
            if (swing) mc.player.swingHand(hand);
            return true;
        }
        return false;
    }

    /**
     * Places blocks from hotbar slot {@code slot} at every free position in order, at most {@code max} per call.
     * Positions without a solid neighbor are skipped this tick (the next ones may give them support).
     */
    public static int placeBatch(java.util.List<BlockPos> positions, int slot, int max, boolean switchBack) {
        var inv = mc.player.getInventory();
        if (!(inv.getStack(slot).getItem() instanceof BlockItem bi)) return 0;
        BlockState state = bi.getBlock().getDefaultState();
        int prev = inv.getSelectedSlot();
        boolean switched = false;
        int placed = 0;
        for (BlockPos pos : positions) {
            if (placed >= max) break;
            if (!canPlace(pos, state)) continue;
            if (!switched) { inv.setSelectedSlot(slot); switched = true; }
            if (place(pos, Hand.MAIN_HAND, true)) placed++;
        }
        if (switched && switchBack) inv.setSelectedSlot(prev);
        return placed;
    }

    /** First hotbar slot holding one of the given block items, -1 if none. */
    public static int findBlock(Item... items) {
        var inv = mc.player.getInventory();
        for (Item it : items)
            for (int i = 0; i < 9; i++) if (inv.getStack(i).isOf(it) && inv.getStack(i).getItem() instanceof BlockItem) return i;
        return -1;
    }
}
