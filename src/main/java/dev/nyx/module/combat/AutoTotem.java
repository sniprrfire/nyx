package dev.nyx.module.combat;

import dev.nyx.module.Category;
import dev.nyx.module.Module;
import dev.nyx.setting.BooleanSetting;
import dev.nyx.setting.NumberSetting;
import net.minecraft.client.gui.screen.ingame.InventoryScreen;
import net.minecraft.item.Items;
import net.minecraft.screen.slot.SlotActionType;

/** Keeps a Totem of Undying in the offhand. */
public class AutoTotem extends Module {
    private final NumberSetting delay = add(new NumberSetting("Delay", "Ticks between swaps", 2, 0, 20, 1));
    private final BooleanSetting inventoryOnly = add(new BooleanSetting("Inv Only", "Only swap while the inventory is open", false));

    private int timer;

    public AutoTotem() {
        super("AutoTotem", "Moves totems into your offhand", Category.COMBAT);
    }

    @Override
    public String getSuffix() { return String.valueOf(countTotems()); }

    @Override
    public void onTick() {
        if (timer > 0) { timer--; return; }
        if (mc.player.getOffHandStack().isOf(Items.TOTEM_OF_UNDYING)) return;
        if (inventoryOnly.isOn() && !(mc.currentScreen instanceof InventoryScreen)) return;
        if (mc.currentScreen != null && !(mc.currentScreen instanceof InventoryScreen)) return;

        int slot = findTotem();
        if (slot == -1) return;

        // player inventory index -> PlayerScreenHandler slot id (hotbar 0-8 = 36-44, main 9-35 = 9-35)
        int screenSlot = slot < 9 ? slot + 36 : slot;
        // SWAP with button 40 = swap that slot with the offhand
        mc.interactionManager.clickSlot(mc.player.playerScreenHandler.syncId, screenSlot, 40, SlotActionType.SWAP, mc.player);
        timer = delay.getInt();
    }

    private int findTotem() {
        var inv = mc.player.getInventory();
        for (int i = 0; i < 36; i++) if (inv.getStack(i).isOf(Items.TOTEM_OF_UNDYING)) return i;
        return -1;
    }

    private int countTotems() {
        if (mc.player == null) return 0;
        int n = mc.player.getOffHandStack().isOf(Items.TOTEM_OF_UNDYING) ? 1 : 0;
        var inv = mc.player.getInventory();
        for (int i = 0; i < 36; i++) if (inv.getStack(i).isOf(Items.TOTEM_OF_UNDYING)) n += inv.getStack(i).getCount();
        return n;
    }
}
