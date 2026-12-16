package dev.nyx.util;

import net.minecraft.component.DataComponentTypes;
import net.minecraft.component.type.AttributeModifiersComponent;
import net.minecraft.enchantment.Enchantment;
import net.minecraft.enchantment.Enchantments;
import net.minecraft.entity.EquipmentSlot;
import net.minecraft.entity.attribute.EntityAttribute;
import net.minecraft.entity.attribute.EntityAttributes;
import net.minecraft.item.ItemStack;
import net.minecraft.item.Items;
import net.minecraft.registry.RegistryKey;
import net.minecraft.registry.entry.RegistryEntry;

/**
 * Rates armor and swords so "better" means the same thing everywhere (AutoArmor, InventoryCleaner).
 * Uses the item's real attributes (armor, toughness, knockback resistance, attack damage) plus enchantments,
 * so e.g. Protection IV iron can beat unenchanted diamond if you weight it that way.
 */
public final class GearScore {
    private GearScore() {}

    /** Which protection enchant you care about most (crystal PvP = Blast). */
    public enum Prefer { PROTECTION, BLAST, FIRE, PROJECTILE }

    public static Prefer parsePrefer(String s) {
        return switch (s) {
            case "Blast Protection" -> Prefer.BLAST;
            case "Fire Protection" -> Prefer.FIRE;
            case "Projectile Protection" -> Prefer.PROJECTILE;
            default -> Prefer.PROTECTION;
        };
    }

    public static final String[] PREFER_MODES = {"Protection", "Blast Protection", "Fire Protection", "Projectile Protection"};

    /** Armor slot of a real armor piece (head/chest/legs/feet with armor points), else null. Elytra, pumpkins, heads -> null. */
    public static EquipmentSlot armorSlot(ItemStack s) {
        if (s.isEmpty() || s.isOf(Items.ELYTRA)) return null;
        var eq = s.get(DataComponentTypes.EQUIPPABLE);
        if (eq == null) return null;
        EquipmentSlot slot = eq.slot();
        if (slot != EquipmentSlot.HEAD && slot != EquipmentSlot.CHEST && slot != EquipmentSlot.LEGS && slot != EquipmentSlot.FEET) return null;
        return attribute(s, EntityAttributes.ARMOR) > 0 ? slot : null;
    }

    public static boolean isSword(ItemStack s) {
        // id check: covers wood..netherite, copper swords and modded swords
        return !s.isEmpty() && net.minecraft.registry.Registries.ITEM.getId(s.getItem()).getPath().endsWith("_sword");
    }

    public static double armor(ItemStack s, Prefer prefer, double minDurability) {
        if (armorSlot(s) == null) return -1;
        double score = attribute(s, EntityAttributes.ARMOR) * 10
                + attribute(s, EntityAttributes.ARMOR_TOUGHNESS) * 6
                + attribute(s, EntityAttributes.KNOCKBACK_RESISTANCE) * 25;
        int prot = level(s, Enchantments.PROTECTION), blast = level(s, Enchantments.BLAST_PROTECTION),
            fire = level(s, Enchantments.FIRE_PROTECTION), proj = level(s, Enchantments.PROJECTILE_PROTECTION);
        // the preferred one counts like Protection (a strong boost), the others a little
        score += prot * (prefer == Prefer.PROTECTION ? 8 : 6);
        score += blast * (prefer == Prefer.BLAST ? 10 : 2);
        score += fire * (prefer == Prefer.FIRE ? 10 : 2);
        score += proj * (prefer == Prefer.PROJECTILE ? 10 : 2);
        score += level(s, Enchantments.UNBREAKING) * 1.5 + level(s, Enchantments.MENDING) * 3
                + level(s, Enchantments.THORNS) * 0.5 + level(s, Enchantments.FEATHER_FALLING) * 1.5
                + level(s, Enchantments.DEPTH_STRIDER) + level(s, Enchantments.RESPIRATION) + level(s, Enchantments.AQUA_AFFINITY)
                + level(s, Enchantments.SOUL_SPEED) * 0.5 + level(s, Enchantments.SWIFT_SNEAK) * 0.5;
        if (level(s, Enchantments.BINDING_CURSE) > 0) score -= 1000; // can't take it off again
        if (level(s, Enchantments.VANISHING_CURSE) > 0) score -= 2;
        return score * durabilityFactor(s, minDurability);
    }

    public static double sword(ItemStack s, double minDurability) {
        if (!isSword(s)) return -1;
        double dmg = attribute(s, EntityAttributes.ATTACK_DAMAGE);
        int sharp = level(s, Enchantments.SHARPNESS);
        double score = dmg * 10 + (sharp > 0 ? (0.5 * sharp + 0.5) * 10 : 0)
                + Math.max(level(s, Enchantments.SMITE), level(s, Enchantments.BANE_OF_ARTHROPODS)) * 1.5
                + level(s, Enchantments.FIRE_ASPECT) * 3 + level(s, Enchantments.SWEEPING_EDGE) * 1.5
                + level(s, Enchantments.LOOTING) * 1.5 + level(s, Enchantments.KNOCKBACK) * 0.5
                + level(s, Enchantments.UNBREAKING) * 1 + level(s, Enchantments.MENDING) * 2;
        if (level(s, Enchantments.VANISHING_CURSE) > 0) score -= 2;
        return score * durabilityFactor(s, minDurability);
    }

    // ---------------- tools & other gear ----------------

    private static String path(ItemStack s) {
        return s.isEmpty() ? "" : net.minecraft.registry.Registries.ITEM.getId(s.getItem()).getPath();
    }

    /** "pickaxe" / "axe" / "shovel" / "hoe", or null. */
    public static String toolType(ItemStack s) {
        String p = path(s);
        if (p.endsWith("_pickaxe")) return "pickaxe";
        if (p.endsWith("_axe")) return "axe";
        if (p.endsWith("_shovel")) return "shovel";
        if (p.endsWith("_hoe")) return "hoe";
        return null;
    }

    /** Other single gear items you normally carry one of: shears, rods, bows, tridents, maces, shields... */
    public static String otherType(ItemStack s) {
        String p = path(s);
        return switch (p) {
            case "shears", "fishing_rod", "flint_and_steel", "bow", "crossbow", "trident", "mace", "shield", "brush",
                 "carrot_on_a_stick", "warped_fungus_on_a_stick" -> p;
            default -> null;
        };
    }

    private static double tier(ItemStack s) {
        String p = path(s);
        if (p.startsWith("wooden_")) return 1;
        if (p.startsWith("golden_")) return 1.5;
        if (p.startsWith("stone_")) return 2;
        if (p.startsWith("copper_")) return 2.5;
        if (p.startsWith("iron_")) return 3;
        if (p.startsWith("diamond_")) return 4;
        if (p.startsWith("netherite_")) return 5;
        return 3;
    }

    /** Silk Touch tools are a different "kind" than Fortune / normal ones (you usually want one of each). */
    public static boolean silk(ItemStack s) { return level(s, Enchantments.SILK_TOUCH) > 0; }

    public static double tool(ItemStack s, double minDurability) {
        if (toolType(s) == null) return -1;
        double score = tier(s) * 20
                + level(s, Enchantments.EFFICIENCY) * 4
                + level(s, Enchantments.FORTUNE) * 5 + level(s, Enchantments.SILK_TOUCH) * 5
                + level(s, Enchantments.UNBREAKING) * 2 + level(s, Enchantments.MENDING) * 4
                + level(s, Enchantments.SHARPNESS) * 1; // axes
        if (level(s, Enchantments.VANISHING_CURSE) > 0) score -= 2;
        return score * durabilityFactor(s, minDurability);
    }

    /** Generic rating for shears, bows, tridents...: every enchant level counts, curses count against it. */
    public static double other(ItemStack s, double minDurability) {
        if (otherType(s) == null) return -1;
        double score = 10;
        for (var e : s.getEnchantments().getEnchantmentEntries()) {
            boolean curse = e.getKey().matchesKey(Enchantments.VANISHING_CURSE) || e.getKey().matchesKey(Enchantments.BINDING_CURSE);
            score += (curse ? -3 : 3) * e.getIntValue();
        }
        return score * durabilityFactor(s, minDurability);
    }

    /** Nearly broken gear is worth much less (below minDurability % it barely counts). */
    private static double durabilityFactor(ItemStack s, double minDurability) {
        if (!s.isDamageable() || s.getMaxDamage() <= 0) return 1;
        double left = 1.0 - (double) s.getDamage() / s.getMaxDamage();
        if (left * 100 < minDurability) return 0.05;
        return 0.85 + 0.15 * left;
    }

    /** Sum of the item's own attribute modifiers for one attribute. */
    public static double attribute(ItemStack s, RegistryEntry<EntityAttribute> attr) {
        AttributeModifiersComponent mods = s.getOrDefault(DataComponentTypes.ATTRIBUTE_MODIFIERS, AttributeModifiersComponent.DEFAULT);
        double v = 0;
        for (var e : mods.modifiers()) if (e.attribute().equals(attr)) v += e.modifier().value();
        return v;
    }

    public static int level(ItemStack s, RegistryKey<Enchantment> key) {
        var ench = s.getEnchantments();
        for (var e : ench.getEnchantmentEntries())
            if (e.getKey().matchesKey(key)) return e.getIntValue();
        return 0;
    }
}
