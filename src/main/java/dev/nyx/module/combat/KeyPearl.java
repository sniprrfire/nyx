package dev.nyx.module.combat;

import dev.nyx.module.Category;
import dev.nyx.module.Module;
import dev.nyx.setting.BooleanSetting;
import dev.nyx.setting.ModeSetting;
import dev.nyx.setting.NumberSetting;
import dev.nyx.util.ChatUtil;
import dev.nyx.util.TargetUtil;
import net.minecraft.item.Item;
import net.minecraft.item.Items;
import net.minecraft.util.Hand;

/**
 * Bind it to a key: pressing the key switches to the item, throws it and switches back, then the module turns itself off.
 * Krypton calls these KeyPearl / KeyWindCharge.
 */
public class KeyPearl extends Module {
    private final ModeSetting item = add(new ModeSetting("Item", "What to throw", "Pearl", "Pearl", "Wind Charge", "Snowball", "XP Bottle"));
    private final BooleanSetting switchBack = add(new BooleanSetting("Switch Back", "Return to the previous slot", true));
    private final NumberSetting backDelay = add(new NumberSetting("Back Delay", "Ticks before switching back", 1, 0, 10, 1)).visibleWhen(switchBack::isOn);

    private int prevSlot = -1, wait = -1;

    public KeyPearl() {
        super("KeyPearl", "Throws a pearl / wind charge with one key", Category.COMBAT);
    }

    @Override public String getSuffix() { return item.get(); }

    private Item target() {
        return switch (item.get()) {
            case "Wind Charge" -> Items.WIND_CHARGE;
            case "Snowball" -> Items.SNOWBALL;
            case "XP Bottle" -> Items.EXPERIENCE_BOTTLE;
            default -> Items.ENDER_PEARL;
        };
    }

    @Override
    protected void onEnable() {
        if (!inGame()) { setEnabled(false); return; }
        Item it = target();
        int slot = TargetUtil.findHotbar(s -> s.isOf(it));
        if (slot == -1) { ChatUtil.info("§cNo " + item.get() + " in hotbar"); setEnabled(false); return; }
        if (mc.player.getItemCooldownManager().isCoolingDown(new net.minecraft.item.ItemStack(it))) { setEnabled(false); return; }
        var inv = mc.player.getInventory();
        prevSlot = inv.getSelectedSlot();
        inv.setSelectedSlot(slot);
        mc.interactionManager.interactItem(mc.player, Hand.MAIN_HAND);
        mc.player.swingHand(Hand.MAIN_HAND);
        wait = switchBack.isOn() ? backDelay.getInt() : -1;
        if (wait <= 0) finish();
    }

    @Override
    public void onTick() {
        if (wait > 0 && --wait == 0) finish();
        else if (wait < 0) setEnabled(false);
    }

    private void finish() {
        if (switchBack.isOn() && prevSlot != -1) mc.player.getInventory().setSelectedSlot(prevSlot);
        prevSlot = -1;
        wait = -1;
        setEnabled(false);
    }
}
