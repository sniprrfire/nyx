package dev.nyx.module.combat;

import dev.nyx.module.Category;
import dev.nyx.module.Module;
import dev.nyx.setting.BooleanSetting;
import dev.nyx.setting.NumberSetting;
import dev.nyx.util.TargetUtil;
import net.minecraft.item.Items;

/** Puts a hotbar totem in your main hand when health is low or right after a totem pops. */
public class AutoDoubleHand extends Module {
    private final BooleanSetting onHealth = add(new BooleanSetting("On Health", "Trigger below a health value", true));
    private final NumberSetting health = add(new NumberSetting("Health", "Health incl. absorption (2 = 1 heart)", 6, 1, 20, 1))
            .visibleWhen(onHealth::isOn);
    private final BooleanSetting onPop = add(new BooleanSetting("On Pop", "Trigger when your offhand totem is used", true));

    private boolean hadOffhandTotem;

    public AutoDoubleHand() {
        super("AutoDoubleHand", "Holds a totem in main hand when in danger", Category.COMBAT);
    }

    @Override
    public void onTick() {
        var p = mc.player;
        boolean offhandTotem = p.getOffHandStack().isOf(Items.TOTEM_OF_UNDYING);
        boolean popped = hadOffhandTotem && !offhandTotem;
        hadOffhandTotem = offhandTotem;

        boolean low = onHealth.isOn() && p.getHealth() + p.getAbsorptionAmount() <= health.get();
        if (!(low || (onPop.isOn() && popped)) || mc.currentScreen != null) return;
        if (p.getMainHandStack().isOf(Items.TOTEM_OF_UNDYING)) return;

        int slot = TargetUtil.findHotbar(s -> s.isOf(Items.TOTEM_OF_UNDYING));
        if (slot != -1) p.getInventory().setSelectedSlot(slot);
    }

    @Override
    protected void onEnable() { hadOffhandTotem = false; }
}
