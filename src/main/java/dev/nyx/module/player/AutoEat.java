package dev.nyx.module.player;

import dev.nyx.module.Category;
import dev.nyx.module.Module;
import dev.nyx.setting.BooleanSetting;
import dev.nyx.setting.NumberSetting;
import net.minecraft.component.DataComponentTypes;
import net.minecraft.item.Items;

/** Eats food from the hotbar when hunger drops below a threshold. */
public class AutoEat extends Module {
    private final NumberSetting hunger = add(new NumberSetting("Hunger", "Eat at or below this food level", 14, 1, 19, 1));
    private final BooleanSetting gapples = add(new BooleanSetting("Gapples", "Allow golden apples", false));
    private final BooleanSetting badFood = add(new BooleanSetting("Bad Food", "Allow rotten flesh, spider eyes...", false));

    private boolean eating;
    private int previous = -1;

    public AutoEat() {
        super("AutoEat", "Eats automatically when hungry", Category.PLAYER);
    }

    @Override
    public void onTick() {
        int food = mc.player.getHungerManager().getFoodLevel();
        if (eating) {
            if (food > hunger.getInt() || !isFood(mc.player.getMainHandStack()) || mc.currentScreen != null) stop();
            else mc.options.useKey.setPressed(true);
            return;
        }
        if (food > hunger.getInt() || mc.currentScreen != null || mc.player.isUsingItem()) return;

        var inv = mc.player.getInventory();
        for (int i = 0; i < 9; i++) {
            if (!isFood(inv.getStack(i))) continue;
            previous = inv.getSelectedSlot();
            inv.setSelectedSlot(i);
            mc.options.useKey.setPressed(true);
            eating = true;
            return;
        }
    }

    private boolean isFood(net.minecraft.item.ItemStack s) {
        if (s.isEmpty() || s.get(DataComponentTypes.FOOD) == null) return false;
        if (!gapples.isOn() && (s.isOf(Items.GOLDEN_APPLE) || s.isOf(Items.ENCHANTED_GOLDEN_APPLE))) return false;
        if (!badFood.isOn() && (s.isOf(Items.ROTTEN_FLESH) || s.isOf(Items.SPIDER_EYE) || s.isOf(Items.POISONOUS_POTATO)
                || s.isOf(Items.PUFFERFISH) || s.isOf(Items.CHORUS_FRUIT) || s.isOf(Items.SUSPICIOUS_STEW))) return false;
        return true;
    }

    private void stop() {
        mc.options.useKey.setPressed(false);
        if (previous != -1) mc.player.getInventory().setSelectedSlot(previous);
        previous = -1;
        eating = false;
    }

    @Override
    protected void onDisable() { if (eating && mc.player != null) stop(); }
}
