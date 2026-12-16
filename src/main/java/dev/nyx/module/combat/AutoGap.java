package dev.nyx.module.combat;

import dev.nyx.module.Category;
import dev.nyx.module.Module;
import dev.nyx.setting.BooleanSetting;
import dev.nyx.setting.NumberSetting;
import dev.nyx.util.TargetUtil;
import net.minecraft.entity.effect.StatusEffects;
import net.minecraft.item.Items;

/** Eats a golden apple from your hotbar when your health drops, then switches back. */
public class AutoGap extends Module {
    private final NumberSetting health = add(new NumberSetting("Health", "Eat at or below (incl. absorption)", 12, 2, 20, 1));
    private final BooleanSetting preferEnchanted = add(new BooleanSetting("Prefer Enchanted", "Use enchanted golden apples first", false));
    private final BooleanSetting regenCheck = add(new BooleanSetting("Skip If Regen", "Don't eat while you already have Regeneration", true));

    private int prevSlot = -1, eatTicks;

    public AutoGap() {
        super("AutoGap", "Eats golden apples when low", Category.COMBAT);
    }

    @Override
    public void onTick() {
        var p = mc.player;
        if (prevSlot != -1) {
            // eating: keep holding use until the apple is gone or the use stopped
            eatTicks++;
            mc.options.useKey.setPressed(true);
            if (eatTicks > 3 && !p.isUsingItem()) stop();
            else if (eatTicks > 60) stop();
            return;
        }
        if (mc.currentScreen != null || p.isUsingItem()) return;
        if (p.getHealth() + p.getAbsorptionAmount() > health.get()) return;
        if (regenCheck.isOn() && p.hasStatusEffect(StatusEffects.REGENERATION)) return;
        int slot = -1;
        if (preferEnchanted.isOn()) slot = TargetUtil.findHotbar(s -> s.isOf(Items.ENCHANTED_GOLDEN_APPLE));
        if (slot == -1) slot = TargetUtil.findHotbar(s -> s.isOf(Items.GOLDEN_APPLE));
        if (slot == -1) slot = TargetUtil.findHotbar(s -> s.isOf(Items.ENCHANTED_GOLDEN_APPLE));
        if (slot == -1) return;
        prevSlot = p.getInventory().getSelectedSlot();
        p.getInventory().setSelectedSlot(slot);
        mc.options.useKey.setPressed(true);
        eatTicks = 0;
    }

    private void stop() {
        mc.options.useKey.setPressed(false);
        if (prevSlot != -1 && mc.player != null) mc.player.getInventory().setSelectedSlot(prevSlot);
        prevSlot = -1;
    }

    @Override protected void onDisable() { if (prevSlot != -1) stop(); }
}
