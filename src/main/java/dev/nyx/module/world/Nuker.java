package dev.nyx.module.world;

import dev.nyx.module.Category;
import dev.nyx.module.Module;
import dev.nyx.setting.BooleanSetting;
import dev.nyx.setting.ModeSetting;
import dev.nyx.setting.NumberSetting;
import dev.nyx.util.Projection;
import net.minecraft.client.gui.DrawContext;
import net.minecraft.util.Hand;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.math.Direction;

/**
 * Breaks blocks around you, closest first. Survival: one block at a time like holding left click.
 * Creative: several per tick.
 */
public class Nuker extends Module {
    private final ModeSetting mode = add(new ModeSetting("Mode", "Which blocks", "All", "All", "Flatten", "Smash", "Same Type"));
    private final NumberSetting range = add(new NumberSetting("Range", "", 4.5, 1, 6, 0.5));
    private final NumberSetting perTick = add(new NumberSetting("Creative/Tick", "Blocks per tick in creative", 4, 1, 20, 1));
    private final BooleanSetting swing = add(new BooleanSetting("Swing", "", true));
    private final BooleanSetting render = add(new BooleanSetting("Render", "Box on the block being broken", true));

    private BlockPos current;
    private net.minecraft.block.Block sameType;

    public Nuker() {
        super("Nuker", "Breaks blocks around you", Category.WORLD);
    }

    @Override public String getSuffix() { return mode.get(); }
    @Override public boolean rendersWorld() { return render.isOn(); }

    @Override
    protected void onEnable() {
        current = null;
        sameType = null;
        if (inGame() && mc.crosshairTarget instanceof net.minecraft.util.hit.BlockHitResult bhr
                && bhr.getType() != net.minecraft.util.hit.HitResult.Type.MISS)
            sameType = mc.world.getBlockState(bhr.getBlockPos()).getBlock();
    }

    @Override
    public void onTick() {
        var p = mc.player;
        boolean creative = p.isCreative();
        if (current != null && !valid(current)) current = null;
        int budget = creative ? perTick.getInt() : 1;

        if (!creative && current != null) {
            mc.interactionManager.updateBlockBreakingProgress(current, Direction.UP);
            if (swing.isOn()) p.swingHand(Hand.MAIN_HAND);
            return;
        }
        int r = (int) Math.ceil(range.get());
        BlockPos c = p.getBlockPos();
        java.util.List<BlockPos> list = new java.util.ArrayList<>();
        for (int x = -r; x <= r; x++)
            for (int y = -r; y <= r; y++)
                for (int z = -r; z <= r; z++) {
                    BlockPos b = c.add(x, y, z);
                    if (valid(b)) list.add(b.toImmutable());
                }
        var eye = p.getEyePos();
        list.sort(java.util.Comparator.comparingDouble(b -> b.toCenterPos().squaredDistanceTo(eye)));
        for (BlockPos b : list) {
            if (budget-- <= 0) break;
            if (creative) mc.interactionManager.attackBlock(b, Direction.UP);
            else { current = b; mc.interactionManager.attackBlock(b, Direction.UP); }
            if (swing.isOn()) p.swingHand(Hand.MAIN_HAND);
        }
    }

    private boolean valid(BlockPos b) {
        var st = mc.world.getBlockState(b);
        if (st.isAir() || !st.getFluidState().isEmpty() || st.getHardness(mc.world, b) < 0) return false;
        if (b.toCenterPos().squaredDistanceTo(mc.player.getEyePos()) > range.get() * range.get()) return false;
        int feetY = mc.player.getBlockPos().getY();
        return switch (mode.get()) {
            case "Flatten" -> b.getY() >= feetY;
            case "Smash" -> st.getHardness(mc.world, b) == 0;
            case "Same Type" -> sameType != null && st.isOf(sameType);
            default -> true;
        };
    }

    @Override
    public void onWorldOverlay(DrawContext ctx, float td, int sw, int sh) {
        BlockPos b = current;
        if (b != null) Projection.box3D(ctx, b.getX(), b.getY(), b.getZ(), b.getX() + 1, b.getY() + 1, b.getZ() + 1, 1.5f, 0xFFFF5555);
    }

    @Override
    protected void onDisable() {
        if (current != null && inGame()) mc.interactionManager.cancelBlockBreaking();
        current = null;
    }
}
