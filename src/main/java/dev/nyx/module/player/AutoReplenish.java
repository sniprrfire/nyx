package dev.nyx.module.player;

import dev.nyx.module.Category;
import dev.nyx.module.Module;
import dev.nyx.setting.NumberSetting;
import net.minecraft.item.ItemStack;
import net.minecraft.screen.slot.SlotActionType;

/** Refills hotbar stacks (blocks, food, pearls...) from your inventory when they run low. */
public class AutoReplenish extends Module {
    private final NumberSetting threshold = add(new NumberSetting("Threshold", "Refill when a stack has this many or fewer", 8, 1, 63, 1));
    private final NumberSetting delay = add(new NumberSetting("Delay", "Ticks between refills", 2, 0, 20, 1));

    private int timer;

    public AutoReplenish() {
        super("AutoReplenish", "Keeps hotbar stacks topped up", Category.PLAYER);
    }

    @Override
    public void onTick() {
        if (timer > 0) { timer--; return; }
        if (mc.currentScreen != null || mc.player.isCreative()) return;
        var inv = mc.player.getInventory();
        for (int hb = 0; hb < 9; hb++) {
            ItemStack s = inv.getStack(hb);
            if (s.isEmpty() || !s.isStackable() || s.getCount() > threshold.getInt() || s.getCount() >= s.getMaxCount()) continue;
            for (int i = 9; i < 36; i++) {
                ItemStack src = inv.getStack(i);
                if (src.isEmpty() || !ItemStack.areItemsAndComponentsEqual(s, src)) continue;
                int sync = mc.player.playerScreenHandler.syncId;
                // pick up the inventory stack, drop it onto the hotbar stack (merges), put any rest back
                mc.interactionManager.clickSlot(sync, i, 0, SlotActionType.PICKUP, mc.player);
                mc.interactionManager.clickSlot(sync, 36 + hb, 0, SlotActionType.PICKUP, mc.player);
                if (!mc.player.currentScreenHandler.getCursorStack().isEmpty())
                    mc.interactionManager.clickSlot(sync, i, 0, SlotActionType.PICKUP, mc.player);
                timer = delay.getInt();
                return; // one refill per step
            }
        }
    }
}
