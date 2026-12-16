package dev.nyx.module.combat;

import dev.nyx.module.Category;
import dev.nyx.module.Module;
import dev.nyx.setting.BooleanSetting;
import dev.nyx.setting.NumberSetting;
import dev.nyx.util.TargetUtil;
import net.minecraft.block.Blocks;
import net.minecraft.block.RespawnAnchorBlock;
import net.minecraft.item.Items;
import net.minecraft.util.Hand;
import net.minecraft.util.hit.BlockHitResult;
import net.minecraft.util.math.BlockPos;

/**
 * Hold right click on a respawn anchor: charges it with glowstone, then detonates it
 * with a non-glowstone slot. Anchors only explode outside the Nether.
 */
public class AnchorMacro extends Module {
    private final NumberSetting delay = add(new NumberSetting("Delay", "Ticks between steps", 1, 0, 10, 1));
    private final NumberSetting explodeSlot = add(new NumberSetting("Explode Slot", "Hotbar slot used to detonate (totem recommended)", 9, 1, 9, 1));
    private final BooleanSetting switchBack = add(new BooleanSetting("Switch Back", "Return to the starting slot", true));

    private int stage, timer, original = -1;
    private BlockPos target;

    public AnchorMacro() {
        super("AnchorMacro", "Charges and detonates anchors you look at", Category.COMBAT);
    }

    @Override
    public void onTick() {
        if (timer > 0) { timer--; return; }
        var inv = mc.player.getInventory();

        if (stage == 0) {
            if (mc.currentScreen != null || !mc.options.useKey.isPressed()) return;
            if (!(mc.crosshairTarget instanceof BlockHitResult bhr)) return;
            var state = mc.world.getBlockState(bhr.getBlockPos());
            if (!state.isOf(Blocks.RESPAWN_ANCHOR)) return;
            target = bhr.getBlockPos();
            original = inv.getSelectedSlot();
            if (state.get(RespawnAnchorBlock.CHARGES) == 0) {
                int glow = TargetUtil.findHotbar(s -> s.isOf(Items.GLOWSTONE));
                if (glow == -1) { reset(); return; }
                inv.setSelectedSlot(glow);
                use(bhr);
            }
            stage = 1;
            timer = delay.getInt();
            return;
        }

        if (stage == 1) {
            var state = mc.world.getBlockState(target);
            if (state.isOf(Blocks.RESPAWN_ANCHOR) && state.get(RespawnAnchorBlock.CHARGES) > 0
                    && mc.crosshairTarget instanceof BlockHitResult bhr && bhr.getBlockPos().equals(target)) {
                int slot = explodeSlot.getInt() - 1;
                if (inv.getStack(slot).isOf(Items.GLOWSTONE))
                    slot = TargetUtil.findHotbar(s -> !s.isOf(Items.GLOWSTONE));
                if (slot != -1) {
                    inv.setSelectedSlot(slot);
                    use(bhr);
                }
            }
            stage = 2;
            timer = delay.getInt();
            return;
        }

        // stage 2: tidy up, then wait for the use key to be released before the next cycle
        if (switchBack.isOn() && original != -1) inv.setSelectedSlot(original);
        original = -1;
        if (!mc.options.useKey.isPressed()) reset();
    }

    private void use(BlockHitResult bhr) {
        mc.interactionManager.interactBlock(mc.player, Hand.MAIN_HAND, bhr);
        mc.player.swingHand(Hand.MAIN_HAND);
    }

    private void reset() { stage = 0; timer = 0; target = null; original = -1; }

    @Override
    protected void onDisable() { reset(); }
}
