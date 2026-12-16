package dev.nyx.module.world;

import dev.nyx.module.Category;
import dev.nyx.module.Module;
import dev.nyx.setting.NumberSetting;
import dev.nyx.util.TargetUtil;
import net.minecraft.entity.Entity;
import net.minecraft.entity.passive.SheepEntity;
import net.minecraft.item.Items;
import net.minecraft.util.Hand;

/** Shears every sheep in range (switches to shears from the hotbar). */
public class AutoShearer extends Module {
    private final NumberSetting range = add(new NumberSetting("Range", "", 4.5, 1, 6, 0.5));
    private final NumberSetting delay = add(new NumberSetting("Delay", "Ticks between sheep", 3, 0, 20, 1));

    private int timer;

    public AutoShearer() {
        super("AutoShearer", "Shears nearby sheep", Category.WORLD);
    }

    @Override
    public void onTick() {
        if (timer > 0) { timer--; return; }
        var p = mc.player;
        double r2 = range.get() * range.get();
        for (Entity e : mc.world.getEntities()) {
            if (!(e instanceof SheepEntity s) || s.isBaby() || s.isSheared() || s.squaredDistanceTo(p) > r2) continue;
            int slot = TargetUtil.findHotbar(st -> st.isOf(Items.SHEARS));
            if (slot == -1) return;
            p.getInventory().setSelectedSlot(slot);
            mc.interactionManager.interactEntity(p, s, Hand.MAIN_HAND);
            p.swingHand(Hand.MAIN_HAND);
            timer = delay.getInt();
            return;
        }
    }
}
