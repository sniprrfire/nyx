package dev.nyx.module.combat;

import dev.nyx.module.Category;
import dev.nyx.module.Module;
import dev.nyx.setting.BooleanSetting;
import dev.nyx.setting.NumberSetting;
import dev.nyx.util.TargetUtil;
import net.minecraft.component.DataComponentTypes;
import net.minecraft.entity.effect.StatusEffectInstance;
import net.minecraft.entity.effect.StatusEffects;
import net.minecraft.item.ItemStack;
import net.minecraft.item.Items;
import net.minecraft.util.Hand;

/** Throws a splash Instant Health potion at your feet when health is low. */
public class AutoPot extends Module {
    private final NumberSetting health = add(new NumberSetting("Health", "Throw at or below (2 = 1 heart)", 10, 1, 19, 1));
    private final NumberSetting delay = add(new NumberSetting("Delay", "Ticks between throws", 10, 2, 40, 1));
    private final BooleanSetting onlyGround = add(new BooleanSetting("Only Ground", "Only throw while on ground", false));
    private final BooleanSetting switchBack = add(new BooleanSetting("Switch Back", "Return to the previous slot", true));

    private int timer;

    public AutoPot() {
        super("AutoPot", "Throws healing potions when low", Category.COMBAT);
    }

    @Override
    public String getSuffix() { return String.valueOf(count()); }

    @Override
    public void onTick() {
        if (timer > 0) { timer--; return; }
        var p = mc.player;
        if (mc.currentScreen != null || p.isUsingItem() || p.getHealth() > health.get()) return;
        if (onlyGround.isOn() && !p.isOnGround()) return;

        int slot = TargetUtil.findHotbar(AutoPot::isHealPot);
        if (slot == -1) return;
        var inv = p.getInventory();
        int prev = inv.getSelectedSlot();
        float pitch = p.getPitch();

        inv.setSelectedSlot(slot);
        p.setPitch(90f); // the use packet carries the rotation, so the potion lands at your feet
        mc.interactionManager.interactItem(p, Hand.MAIN_HAND);
        p.swingHand(Hand.MAIN_HAND);
        p.setPitch(pitch);
        if (switchBack.isOn()) inv.setSelectedSlot(prev);
        timer = delay.getInt();
    }

    private static boolean isHealPot(ItemStack s) {
        if (!s.isOf(Items.SPLASH_POTION)) return false;
        var contents = s.get(DataComponentTypes.POTION_CONTENTS);
        if (contents == null) return false;
        for (StatusEffectInstance e : contents.getEffects())
            if (e.getEffectType().value() == StatusEffects.INSTANT_HEALTH.value()) return true;
        return false;
    }

    private int count() {
        if (mc.player == null) return 0;
        int n = 0;
        var inv = mc.player.getInventory();
        for (int i = 0; i < 36; i++) if (isHealPot(inv.getStack(i))) n++;
        return n;
    }
}
