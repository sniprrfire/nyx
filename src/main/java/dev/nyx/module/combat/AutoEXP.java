package dev.nyx.module.combat;

import dev.nyx.module.Category;
import dev.nyx.module.Module;
import dev.nyx.setting.BooleanSetting;
import dev.nyx.setting.NumberSetting;
import dev.nyx.util.TargetUtil;
import net.minecraft.entity.EquipmentSlot;
import net.minecraft.item.ItemStack;
import net.minecraft.item.Items;
import net.minecraft.util.Hand;

/** Throws XP bottles at your feet to repair Mending armor when any piece drops below a durability %. */
public class AutoEXP extends Module {
    private static final EquipmentSlot[] ARMOR = {EquipmentSlot.HEAD, EquipmentSlot.CHEST, EquipmentSlot.LEGS, EquipmentSlot.FEET};

    private final NumberSetting threshold = add(new NumberSetting("Durability %", "Start below this", 60, 5, 99, 1));
    private final NumberSetting stopAt = add(new NumberSetting("Stop At %", "Stop when all pieces reach this", 100, 50, 100, 1));
    private final NumberSetting delay = add(new NumberSetting("Delay", "Ticks between throws", 1, 0, 10, 1));
    private final BooleanSetting onlyGround = add(new BooleanSetting("Only Ground", "Only throw while on ground", true));
    private final BooleanSetting onlySneak = add(new BooleanSetting("Only Sneaking", "Only while you hold sneak", false));
    private final BooleanSetting switchBack = add(new BooleanSetting("Switch Back", "Return to the previous slot", true));

    private boolean repairing;
    private int timer;

    public AutoEXP() {
        super("AutoEXP", "Throws XP bottles to mend your armor", Category.COMBAT);
    }

    @Override
    public void onTick() {
        if (timer > 0) { timer--; return; }
        var p = mc.player;
        if (mc.currentScreen != null || p.isUsingItem()) return;
        if (onlyGround.isOn() && !p.isOnGround()) return;
        if (onlySneak.isOn() && !mc.options.sneakKey.isPressed()) return;

        double lowest = 101;
        for (EquipmentSlot s : ARMOR) {
            ItemStack st = p.getEquippedStack(s);
            if (st.isEmpty() || !st.isDamageable()) continue;
            lowest = Math.min(lowest, 100.0 * (st.getMaxDamage() - st.getDamage()) / st.getMaxDamage());
        }
        if (lowest > 100) { repairing = false; return; }
        if (!repairing && lowest < threshold.get()) repairing = true;
        if (repairing && lowest >= stopAt.get()) repairing = false;
        if (!repairing) return;

        int slot = TargetUtil.findHotbar(st -> st.isOf(Items.EXPERIENCE_BOTTLE));
        if (slot == -1) { repairing = false; return; }
        var inv = p.getInventory();
        int prev = inv.getSelectedSlot();
        float pitch = p.getPitch();
        inv.setSelectedSlot(slot);
        p.setPitch(90f);
        mc.interactionManager.interactItem(p, Hand.MAIN_HAND);
        p.setPitch(pitch);
        if (switchBack.isOn()) inv.setSelectedSlot(prev);
        timer = delay.getInt();
    }

    @Override protected void onDisable() { repairing = false; }
}
