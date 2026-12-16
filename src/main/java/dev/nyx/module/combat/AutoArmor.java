package dev.nyx.module.combat;

import dev.nyx.module.Category;
import dev.nyx.module.Module;
import dev.nyx.setting.BooleanSetting;
import dev.nyx.setting.ModeSetting;
import dev.nyx.setting.NumberSetting;
import dev.nyx.util.GearScore;
import net.minecraft.client.gui.screen.ingame.InventoryScreen;
import net.minecraft.entity.EquipmentSlot;
import net.minecraft.item.ItemStack;
import net.minecraft.item.Items;
import net.minecraft.screen.slot.SlotActionType;

/**
 * Puts on armor and (optionally) swaps to better armor. "Better" uses GearScore: armor points, toughness,
 * knockback resistance, enchantments (your preferred protection type counts most) and durability.
 */
public class AutoArmor extends Module {
    private static final EquipmentSlot[] SLOTS = {EquipmentSlot.HEAD, EquipmentSlot.CHEST, EquipmentSlot.LEGS, EquipmentSlot.FEET};
    /** Armor slots in the player screen handler: head 5, chest 6, legs 7, feet 8. */
    private static int armorScreenSlot(EquipmentSlot s) {
        return switch (s) { case HEAD -> 5; case CHEST -> 6; case LEGS -> 7; default -> 8; };
    }

    private final BooleanSetting replace = add(new BooleanSetting("Replace Worse", "Swap to better armor even when the slot is already full (enchantments count)", true));
    public final ModeSetting prefer = add(new ModeSetting("Priority", "Which protection counts most (Blast for crystal PvP)", "Protection", GearScore.PREFER_MODES));
    public final NumberSetting minDurability = add(new NumberSetting("Min Durability", "Pieces below this % count as almost worthless", 10, 0, 50, 1));
    private final NumberSetting margin = add(new NumberSetting("Swap Margin", "How much better a piece must be before swapping (stops swapping back and forth)", 1, 0, 20, 0.5)).visibleWhen(replace::isOn);
    private final BooleanSetting skipElytra = add(new BooleanSetting("Keep Elytra", "Never take off a worn elytra and never put one on", true));
    private final BooleanSetting noCurses = add(new BooleanSetting("Avoid Binding", "Never put on Curse of Binding armor", true));
    private final ModeSetting when = add(new ModeSetting("When", "", "Always", "Always", "Inventory Open", "No Screen"));
    private final NumberSetting delay = add(new NumberSetting("Delay", "Ticks between equips", 3, 0, 20, 1));

    private int timer;

    public AutoArmor() {
        super("AutoArmor", "Puts on the best armor, enchantments included", Category.COMBAT);
    }

    @Override
    public String getSuffix() { return prefer.is("Protection") ? null : prefer.get().replace(" Protection", ""); }

    public GearScore.Prefer preference() { return GearScore.parsePrefer(prefer.get()); }

    @Override
    public void onTick() {
        if (timer > 0) { timer--; return; }
        boolean invOpen = mc.currentScreen instanceof InventoryScreen;
        switch (when.get()) {
            case "Inventory Open" -> { if (!invOpen) return; }
            case "No Screen" -> { if (mc.currentScreen != null) return; }
            default -> { if (mc.currentScreen != null && !invOpen) return; }
        }
        if (!mc.player.currentScreenHandler.getCursorStack().isEmpty()) return; // don't mess with what you're holding

        GearScore.Prefer pref = preference();
        double minD = minDurability.get();
        for (EquipmentSlot slot : SLOTS) {
            ItemStack worn = mc.player.getEquippedStack(slot);
            if (slot == EquipmentSlot.CHEST && worn.isOf(Items.ELYTRA) && skipElytra.isOn()) continue;
            boolean empty = worn.isEmpty();
            if (!empty && !replace.isOn()) continue;
            if (!empty && GearScore.level(worn, net.minecraft.enchantment.Enchantments.BINDING_CURSE) > 0) continue; // stuck anyway

            double wornScore = empty ? -1e9 : GearScore.armor(worn, pref, minD);
            int best = -1;
            double bestScore = wornScore + (empty ? 0 : margin.get());
            var inv = mc.player.getInventory();
            for (int i = 0; i < 36; i++) {
                ItemStack s = inv.getStack(i);
                if (GearScore.armorSlot(s) != slot) continue;
                if (noCurses.isOn() && GearScore.level(s, net.minecraft.enchantment.Enchantments.BINDING_CURSE) > 0) continue;
                double sc = GearScore.armor(s, pref, minD);
                if (sc > bestScore) { bestScore = sc; best = i; }
            }
            if (best == -1) continue;

            int from = best < 9 ? best + 36 : best;
            int sync = mc.player.playerScreenHandler.syncId;
            if (empty) {
                mc.interactionManager.clickSlot(sync, from, 0, SlotActionType.QUICK_MOVE, mc.player);
            } else {
                // pick up the new piece, swap it with the worn one, put the old one where the new one was
                mc.interactionManager.clickSlot(sync, from, 0, SlotActionType.PICKUP, mc.player);
                mc.interactionManager.clickSlot(sync, armorScreenSlot(slot), 0, SlotActionType.PICKUP, mc.player);
                mc.interactionManager.clickSlot(sync, from, 0, SlotActionType.PICKUP, mc.player);
            }
            timer = delay.getInt();
            return; // one piece per cycle
        }
    }
}
