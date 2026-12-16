package dev.nyx.module.movement;

import dev.nyx.module.Category;
import dev.nyx.module.Module;
import dev.nyx.util.ChatUtil;
import dev.nyx.util.TargetUtil;
import net.minecraft.item.ItemStack;
import net.minecraft.item.Items;
import net.minecraft.screen.slot.SlotActionType;

/**
 * One-shot action: bind it to a key. Swaps the chest slot between an elytra and your best chestplate,
 * then turns itself off again.
 */
public class ElytraSwap extends Module {
    private static final int CHEST_SLOT = 6; // PlayerScreenHandler armor slot for the chest

    public ElytraSwap() {
        super("ElytraSwap", "Swap elytra <-> chestplate (bind to a key)", Category.MOVEMENT);
    }

    @Override
    protected void onEnable() {
        if (inGame() && (mc.currentScreen == null || mc.currentScreen instanceof net.minecraft.client.gui.screen.ingame.InventoryScreen)) swap();
        setEnabled(false);
    }

    private void swap() {
        var inv = mc.player.getInventory();
        ItemStack chest = mc.player.getEquippedStack(net.minecraft.entity.EquipmentSlot.CHEST);
        boolean wearingElytra = chest.isOf(Items.ELYTRA);

        int found = -1, bestRank = -1;
        for (int i = 0; i < 36; i++) {
            ItemStack s = inv.getStack(i);
            if (wearingElytra) {
                int r = chestRank(s);
                if (r > bestRank) { bestRank = r; found = i; }
            } else if (s.isOf(Items.ELYTRA) && (s.getMaxDamage() - s.getDamage() > 1)) {
                found = i; break;
            }
        }
        if (found == -1) { ChatUtil.info(wearingElytra ? "No chestplate found" : "No usable elytra found"); return; }

        int screenSlot = found < 9 ? found + 36 : found;
        int sync = mc.player.playerScreenHandler.syncId;
        // pick up -> drop into chest slot -> put the old item back where the new one was
        mc.interactionManager.clickSlot(sync, screenSlot, 0, SlotActionType.PICKUP, mc.player);
        mc.interactionManager.clickSlot(sync, CHEST_SLOT, 0, SlotActionType.PICKUP, mc.player);
        mc.interactionManager.clickSlot(sync, screenSlot, 0, SlotActionType.PICKUP, mc.player);
    }

    private static int chestRank(ItemStack s) {
        String id = TargetUtil.itemId(s);
        if (!id.endsWith("_chestplate")) return -1;
        return switch (id) {
            case "netherite_chestplate" -> 6;
            case "diamond_chestplate" -> 5;
            case "iron_chestplate" -> 4;
            case "chainmail_chestplate" -> 3;
            case "golden_chestplate" -> 2;
            default -> 1;
        };
    }
}
