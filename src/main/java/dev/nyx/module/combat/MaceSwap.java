package dev.nyx.module.combat;

import dev.nyx.module.Category;
import dev.nyx.module.Module;
import dev.nyx.setting.BooleanSetting;
import dev.nyx.setting.NumberSetting;
import dev.nyx.util.TargetUtil;
import net.minecraft.entity.Entity;
import net.minecraft.entity.LivingEntity;
import net.minecraft.item.Items;

/** Swaps to the mace for a hit while you are falling, then back to your weapon. */
public class MaceSwap extends Module {
    private final NumberSetting minFall = add(new NumberSetting("Min Fall", "Fall distance needed (blocks)", 1.5, 0, 10, 0.5));
    private final BooleanSetting switchBack = add(new BooleanSetting("Switch Back", "Return to the previous slot", true));

    private int previous = -1, restoreIn;

    public MaceSwap() {
        super("MaceSwap", "Uses the mace for falling hits", Category.COMBAT);
    }

    @Override
    public void onPreAttack(Entity target) {
        if (!(target instanceof LivingEntity) || mc.player.isOnGround() || mc.player.fallDistance < minFall.get()) return;
        var inv = mc.player.getInventory();
        if (inv.getStack(inv.getSelectedSlot()).isOf(Items.MACE)) return;
        int mace = TargetUtil.findHotbar(s -> s.isOf(Items.MACE));
        if (mace == -1) return;
        if (previous == -1) previous = inv.getSelectedSlot();
        inv.setSelectedSlot(mace); // synced by attackEntity right after this hook
        restoreIn = 2;
    }

    @Override
    public void onTick() {
        if (restoreIn > 0 && --restoreIn == 0) {
            if (switchBack.isOn() && previous != -1) mc.player.getInventory().setSelectedSlot(previous);
            previous = -1;
        }
    }

    @Override
    protected void onDisable() { previous = -1; restoreIn = 0; }
}
