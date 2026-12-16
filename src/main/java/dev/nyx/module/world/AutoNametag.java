package dev.nyx.module.world;

import dev.nyx.module.Category;
import dev.nyx.module.Module;
import dev.nyx.setting.BooleanSetting;
import dev.nyx.setting.NumberSetting;
import dev.nyx.util.TargetUtil;
import net.minecraft.component.DataComponentTypes;
import net.minecraft.entity.Entity;
import net.minecraft.entity.LivingEntity;
import net.minecraft.entity.mob.Monster;
import net.minecraft.entity.player.PlayerEntity;
import net.minecraft.item.Items;
import net.minecraft.util.Hand;

/** Uses renamed name tags from your hotbar on unnamed mobs nearby (stops despawning). */
public class AutoNametag extends Module {
    private final NumberSetting range = add(new NumberSetting("Range", "", 4.5, 1, 6, 0.5));
    private final BooleanSetting hostiles = add(new BooleanSetting("Hostiles", "", true));
    private final BooleanSetting passives = add(new BooleanSetting("Passives", "", true));

    private int timer;

    public AutoNametag() {
        super("AutoNametag", "Name-tags nearby mobs", Category.WORLD);
    }

    @Override
    public void onTick() {
        if (timer > 0) { timer--; return; }
        var p = mc.player;
        int slot = TargetUtil.findHotbar(st -> st.isOf(Items.NAME_TAG) && st.contains(DataComponentTypes.CUSTOM_NAME));
        if (slot == -1) return;
        double r2 = range.get() * range.get();
        for (Entity e : mc.world.getEntities()) {
            if (!(e instanceof LivingEntity) || e instanceof PlayerEntity || e.hasCustomName() || e.squaredDistanceTo(p) > r2) continue;
            boolean hostile = e instanceof Monster;
            if (hostile ? !hostiles.isOn() : !passives.isOn()) continue;
            p.getInventory().setSelectedSlot(slot);
            mc.interactionManager.interactEntity(p, e, Hand.MAIN_HAND);
            p.swingHand(Hand.MAIN_HAND);
            timer = 5;
            return;
        }
    }
}
