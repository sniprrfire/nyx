package dev.nyx.module.combat;

import dev.nyx.module.Category;
import dev.nyx.module.Module;
import dev.nyx.setting.BooleanSetting;
import dev.nyx.setting.ModeSetting;
import dev.nyx.setting.NumberSetting;
import net.minecraft.client.gui.screen.ingame.InventoryScreen;
import net.minecraft.item.Item;
import net.minecraft.item.Items;
import net.minecraft.registry.tag.ItemTags;
import net.minecraft.screen.slot.SlotActionType;

/**
 * Keeps a chosen item in your offhand (crystals, golden apples, shield...) and falls back to a totem when health is low.
 * Turn AutoTotem off while using this, they would fight over the offhand.
 */
public class Offhand extends Module {
    private final ModeSetting item = add(new ModeSetting("Item", "Item to keep in the offhand", "Crystal", "Crystal", "Gapple", "Shield", "Totem"));
    private final NumberSetting totemHealth = add(new NumberSetting("Totem Health", "Switch to a totem at or below (0 = never)", 12, 0, 20, 1));
    private final BooleanSetting swordGap = add(new BooleanSetting("Sword Gap", "Golden apple while holding a sword + right click", true));
    private final BooleanSetting fallTotem = add(new BooleanSetting("Fall Totem", "Totem while falling more than 10 blocks or gliding", true));
    private final NumberSetting delay = add(new NumberSetting("Delay", "Ticks between swaps", 1, 0, 10, 1));

    private int timer;

    public Offhand() {
        super("Offhand", "Keeps crystals / gapples / totems in your offhand", Category.COMBAT);
    }

    @Override public String getSuffix() { return item.get(); }

    @Override
    public void onTick() {
        if (timer > 0) { timer--; return; }
        if (mc.currentScreen != null && !(mc.currentScreen instanceof InventoryScreen)) return;
        var p = mc.player;

        Item want = switch (item.get()) {
            case "Gapple" -> Items.GOLDEN_APPLE;
            case "Shield" -> Items.SHIELD;
            case "Totem" -> Items.TOTEM_OF_UNDYING;
            default -> Items.END_CRYSTAL;
        };
        if (swordGap.isOn() && p.getMainHandStack().isIn(ItemTags.SWORDS) && mc.options.useKey.isPressed()) want = Items.GOLDEN_APPLE;
        boolean danger = (totemHealth.getInt() > 0 && p.getHealth() + p.getAbsorptionAmount() <= totemHealth.get())
                || (fallTotem.isOn() && (p.fallDistance > 10 || p.isGliding()));
        if (danger) want = Items.TOTEM_OF_UNDYING;

        if (isWanted(p.getOffHandStack().getItem(), want)) return;
        int slot = find(want);
        if (slot == -1 && want == Items.GOLDEN_APPLE) slot = find(Items.ENCHANTED_GOLDEN_APPLE);
        if (slot == -1 && want != Items.TOTEM_OF_UNDYING) slot = find(Items.TOTEM_OF_UNDYING); // better than nothing
        if (slot == -1) return;
        int screenSlot = slot < 9 ? slot + 36 : slot;
        mc.interactionManager.clickSlot(p.playerScreenHandler.syncId, screenSlot, 40, SlotActionType.SWAP, p);
        timer = delay.getInt();
    }

    private static boolean isWanted(Item have, Item want) {
        return have == want || (want == Items.GOLDEN_APPLE && have == Items.ENCHANTED_GOLDEN_APPLE);
    }

    private int find(Item it) {
        var inv = mc.player.getInventory();
        for (int i = 0; i < 36; i++) if (inv.getStack(i).isOf(it)) return i;
        return -1;
    }
}
