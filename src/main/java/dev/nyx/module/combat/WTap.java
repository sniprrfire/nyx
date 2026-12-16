package dev.nyx.module.combat;

import dev.nyx.module.Category;
import dev.nyx.module.Module;
import dev.nyx.setting.ModeSetting;
import dev.nyx.setting.NumberSetting;
import dev.nyx.util.InputUtil2;
import net.minecraft.entity.Entity;
import net.minecraft.entity.LivingEntity;

/** Resets sprint after each hit so the next one deals sprint knockback again. */
public class WTap extends Module {
    private final ModeSetting mode = add(new ModeSetting("Mode", "WTap = release W, STap = tap S", "WTap", "WTap", "STap"));
    private final NumberSetting ticks = add(new NumberSetting("Ticks", "How long the tap lasts", 1, 1, 5, 1));
    private final NumberSetting chance = add(new NumberSetting("Chance", "Percent of hits that get tapped", 100, 0, 100, 5));

    private int left;
    private boolean restorePending;

    public WTap() {
        super("WTap", "Automatic sprint reset after hits", Category.COMBAT);
    }

    @Override
    public String getSuffix() { return mode.get(); }

    @Override
    public void onPreAttack(Entity target) {
        if (!(target instanceof LivingEntity) || !mc.player.isSprinting()) return;
        if (Math.random() * 100 >= chance.get()) return;
        left = ticks.getInt();
    }

    @Override
    public void onTick() {
        if (left > 0) {
            // held for `ticks` full movement ticks, released on the tick after
            if (mode.is("WTap")) mc.options.forwardKey.setPressed(false);
            else mc.options.backKey.setPressed(true);
            left--;
            restorePending = true;
        } else if (restorePending) {
            restore();
            restorePending = false;
        }
    }

    private void restore() {
        // hand control back to the real keyboard state
        mc.options.forwardKey.setPressed(InputUtil2.isPhysicallyDown(mc.options.forwardKey));
        mc.options.backKey.setPressed(InputUtil2.isPhysicallyDown(mc.options.backKey));
    }

    @Override
    protected void onDisable() {
        if ((left > 0 || restorePending) && mc.player != null) restore();
        left = 0;
        restorePending = false;
    }
}
