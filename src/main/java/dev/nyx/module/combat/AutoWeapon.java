package dev.nyx.module.combat;

import dev.nyx.module.Category;
import dev.nyx.module.Module;
import dev.nyx.setting.BooleanSetting;
import dev.nyx.setting.ModeSetting;
import dev.nyx.util.TargetUtil;
import net.minecraft.entity.Entity;
import net.minecraft.entity.LivingEntity;
import net.minecraft.item.ItemStack;
import net.minecraft.registry.tag.ItemTags;

/** Switches to your best hotbar weapon right before every attack (works with TriggerBot/KillAura too). */
public class AutoWeapon extends Module {
    private final ModeSetting prefer = add(new ModeSetting("Prefer", "Weapon type to prefer", "Sword", "Sword", "Axe"));
    private final BooleanSetting onlyLiving = add(new BooleanSetting("Only Living", "Don't switch for crystals etc.", true));
    private final BooleanSetting keepMace = add(new BooleanSetting("Keep Mace", "Don't switch away from a held mace", true));

    public AutoWeapon() {
        super("AutoWeapon", "Uses your best weapon when attacking", Category.COMBAT);
    }

    @Override
    public void onPreAttack(Entity target) {
        if (onlyLiving.isOn() && !(target instanceof LivingEntity)) return;
        var inv = mc.player.getInventory();
        if (keepMace.isOn() && TargetUtil.itemId(mc.player.getMainHandStack()).equals("mace")) return;
        int best = -1, bestScore = 0;
        for (int i = 0; i < 9; i++) {
            int s = score(inv.getStack(i));
            if (s > bestScore) { bestScore = s; best = i; }
        }
        if (best != -1 && best != inv.getSelectedSlot()) inv.setSelectedSlot(best);
    }

    private int score(ItemStack s) {
        if (s.isEmpty()) return 0;
        int type;
        if (s.isIn(ItemTags.SWORDS)) type = prefer.is("Sword") ? 200 : 100;
        else if (s.isIn(ItemTags.AXES)) type = prefer.is("Axe") ? 200 : 100;
        else return 0;
        String id = TargetUtil.itemId(s);
        int tier = id.startsWith("netherite") ? 6 : id.startsWith("diamond") ? 5 : id.startsWith("iron") ? 4
                : id.startsWith("copper") ? 3 : id.startsWith("stone") ? 2 : id.startsWith("golden") ? 1 : 0;
        return type + tier * 10 + (s.hasEnchantments() ? 5 : 0);
    }
}
