package dev.nyx.module.combat;

import dev.nyx.mixin.HandledScreenAccessor;
import dev.nyx.module.Category;
import dev.nyx.module.Module;
import dev.nyx.setting.BooleanSetting;
import dev.nyx.setting.NumberSetting;
import net.minecraft.client.gui.screen.ingame.InventoryScreen;
import net.minecraft.entity.player.PlayerInventory;
import net.minecraft.item.Items;
import net.minecraft.screen.slot.SlotActionType;

/**
 * Krypton-style HoverTotem: with your inventory open, just hover a totem and it is swapped into the
 * offhand (and optionally into a hotbar "totem slot" for AutoDoubleHand).
 */
public class HoverTotem extends Module {
    private final NumberSetting delay = add(new NumberSetting("Delay", "Ticks between swaps", 1, 0, 10, 1));
    private final BooleanSetting hotbar = add(new BooleanSetting("Hotbar Totem", "Also keep a totem in a hotbar slot", true));
    private final NumberSetting hotbarSlot = add(new NumberSetting("Totem Slot", "Hotbar slot (1-9)", 9, 1, 9, 1)).visibleWhen(hotbar::isOn);

    private int timer;

    public HoverTotem() {
        super("HoverTotem", "Hover a totem in your inventory to equip it", Category.COMBAT);
    }

    @Override
    public void onTick() {
        if (timer > 0) { timer--; return; }
        if (!(mc.currentScreen instanceof InventoryScreen screen)) return;
        var slot = ((HandledScreenAccessor) screen).nyx$getFocusedSlot();
        if (slot == null || !(slot.inventory instanceof PlayerInventory) || !slot.getStack().isOf(Items.TOTEM_OF_UNDYING)) return;
        int sync = mc.player.playerScreenHandler.syncId;

        if (!mc.player.getOffHandStack().isOf(Items.TOTEM_OF_UNDYING)) {
            mc.interactionManager.clickSlot(sync, slot.id, 40, SlotActionType.SWAP, mc.player);
            timer = delay.getInt();
            return;
        }
        if (hotbar.isOn()) {
            int hb = hotbarSlot.getInt() - 1;
            if (!mc.player.getInventory().getStack(hb).isOf(Items.TOTEM_OF_UNDYING) && slot.id != hb + 36) {
                mc.interactionManager.clickSlot(sync, slot.id, hb, SlotActionType.SWAP, mc.player);
                timer = delay.getInt();
            }
        }
    }
}
