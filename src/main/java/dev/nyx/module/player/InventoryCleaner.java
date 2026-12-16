package dev.nyx.module.player;

import dev.nyx.module.Category;
import dev.nyx.module.Module;
import dev.nyx.setting.BooleanSetting;
import dev.nyx.setting.ModeSetting;
import dev.nyx.setting.NumberSetting;
import net.minecraft.block.ShulkerBoxBlock;
import net.minecraft.client.gui.screen.ingame.InventoryScreen;
import net.minecraft.item.BlockItem;
import net.minecraft.item.Item;
import net.minecraft.item.ItemStack;
import net.minecraft.item.Items;
import net.minecraft.screen.slot.SlotActionType;

import java.util.HashMap;
import java.util.Map;
import java.util.Set;

/**
 * Drops junk from your inventory. Besides junk categories it can drop duplicates:
 * keep N stacks of each item and throw the rest (e.g. 30 mushroom stews someone dumped on you).
 */
public class InventoryCleaner extends Module {
    private static final Set<Item> FOOD = Set.of(Items.ROTTEN_FLESH, Items.POISONOUS_POTATO, Items.SPIDER_EYE, Items.PUFFERFISH);
    private static final Set<Item> SOUP = Set.of(Items.MUSHROOM_STEW, Items.RABBIT_STEW, Items.BEETROOT_SOUP, Items.SUSPICIOUS_STEW);
    private static final Set<Item> SEEDS = Set.of(Items.WHEAT_SEEDS, Items.BEETROOT_SEEDS, Items.MELON_SEEDS, Items.PUMPKIN_SEEDS);
    private static final Set<Item> STONE = Set.of(Items.COBBLESTONE, Items.COBBLED_DEEPSLATE, Items.DIORITE, Items.ANDESITE,
            Items.GRANITE, Items.TUFF, Items.NETHERRACK, Items.DIRT, Items.GRAVEL, Items.CALCITE);
    private static final Set<Item> MOB = Set.of(Items.BONE, Items.STRING, Items.ARROW, Items.GUNPOWDER, Items.LEATHER, Items.FEATHER);
    private static final Set<Item> PROTECTED = Set.of(Items.TOTEM_OF_UNDYING, Items.ENCHANTED_GOLDEN_APPLE, Items.GOLDEN_APPLE,
            Items.END_CRYSTAL, Items.OBSIDIAN, Items.ENDER_PEARL, Items.EXPERIENCE_BOTTLE, Items.ELYTRA, Items.FIREWORK_ROCKET);

    // junk categories
    private final BooleanSetting food = add(new BooleanSetting("Bad Food", "Rotten flesh, poisonous potatoes...", true));
    private final BooleanSetting soup = add(new BooleanSetting("Soups & Stews", "Mushroom / rabbit / beetroot / suspicious stew", false));
    private final BooleanSetting bowls = add(new BooleanSetting("Bowls", "Empty bowls left after eating soup", false));
    private final BooleanSetting seeds = add(new BooleanSetting("Seeds", "", false));
    private final BooleanSetting stone = add(new BooleanSetting("Stone", "Cobble, deepslate, diorite, dirt, gravel...", false));
    private final BooleanSetting mob = add(new BooleanSetting("Mob Drops", "Bones, string, arrows, gunpowder...", false));
    private final BooleanSetting badPotions = add(new BooleanSetting("Bad Potions", "Potions / splash / lingering with only harmful effects (weakness, poison...)", false));
    private final BooleanSetting bottles = add(new BooleanSetting("Glass Bottles", "Empty bottles and plain water bottles", false));
    private final BooleanSetting plants = add(new BooleanSetting("Saplings & Flowers", "", false));

    // worn-out items
    private final BooleanSetting lowDurability = add(new BooleanSetting("Low Durability", "Drop tools / weapons / armor that are almost broken", false));
    private final NumberSetting durabilityBelow = add(new NumberSetting("Below %", "Durability left", 5, 1, 50, 1)).visibleWhen(lowDurability::isOn);
    private final BooleanSetting exceptMending = add(new BooleanSetting("Except Mending", "Keep Mending gear, you can repair it", true)).visibleWhen(lowDurability::isOn);

    // duplicates
    private final BooleanSetting dupes = add(new BooleanSetting("Drop Duplicates", "Keep a few stacks of each item, drop the rest", false));
    private final NumberSetting keep = add(new NumberSetting("Keep Stacks", "How many stacks (or single items like soup) of each item to keep", 1, 0, 9, 1)).visibleWhen(dupes::isOn);
    private final BooleanSetting dupeBlocks = add(new BooleanSetting("Dupe Blocks", "Extra stacks of the same block", true)).visibleWhen(dupes::isOn);
    private final BooleanSetting dupePotions = add(new BooleanSetting("Dupe Potions", "Extra potions of the SAME kind (Healing II and Swiftness are different)", true)).visibleWhen(dupes::isOn);
    private final BooleanSetting dupeGear = add(new BooleanSetting("Dupe Tools & Gear", "Extra pickaxes, axes, swords, armor pieces... keeps the best one(s)", true)).visibleWhen(dupes::isOn);
    private final BooleanSetting dupeItems = add(new BooleanSetting("Dupe Other Items", "Everything else (food, soups, materials...)", true)).visibleWhen(dupes::isOn);
    private final BooleanSetting dupeHotbar = add(new BooleanSetting("Include Hotbar", "Also drop duplicates sitting in your hotbar (never the item in your hand)", true)).visibleWhen(dupes::isOn);
    private final BooleanSetting protectValuables = add(new BooleanSetting("Protect Valuables", "Never drop totems, gapples, crystals, pearls, XP bottles, elytras, fireworks, obsidian as duplicates", true)).visibleWhen(dupes::isOn);
    private final BooleanSetting keepFullest = add(new BooleanSetting("Keep Fullest", "Keep the biggest stacks, drop the small ones first", true)).visibleWhen(dupes::isOn);

    // worse gear (same rating as AutoArmor: armor, toughness, enchantments, durability)
    private final BooleanSetting worseArmor = add(new BooleanSetting("Worse Armor", "Drop armor that is worse than what you wear (or a better piece you carry)", false));
    private final BooleanSetting worseSwords = add(new BooleanSetting("Worse Swords", "Keep only your best sword (enchantments count)", false));
    private final BooleanSetting worseTools = add(new BooleanSetting("Worse Tools", "Keep only your best pickaxe / axe / shovel / hoe, drop the duplicates", false));
    private final BooleanSetting silkSeparate = add(new BooleanSetting("Silk + Fortune", "Keep a Silk Touch tool AND a normal / Fortune one", true)).visibleWhen(worseTools::isOn);
    private final BooleanSetting worseOther = add(new BooleanSetting("Worse Other Gear", "Same for shears, bows, crossbows, tridents, maces, shields, rods...", false));
    private final BooleanSetting keepSpare = add(new BooleanSetting("Keep Spare", "Also keep the second-best of each (a spare set / sword)", false))
            .visibleWhen(() -> worseArmor.isOn() || worseSwords.isOn() || worseTools.isOn() || worseOther.isOn());

    // protection (wins over every rule above)
    private final BooleanSetting protectNamed = add(new BooleanSetting("Protect Named", "Never drop items renamed in an anvil", true));
    private final BooleanSetting protectShulkers = add(new BooleanSetting("Protect Shulkers", "Never drop shulker boxes", true));

    // behaviour
    private final BooleanSetting notify = add(new BooleanSetting("Notify", "Toast with how many stacks were dropped", true));
    private final BooleanSetting hotbar = add(new BooleanSetting("Hotbar", "Also clean the hotbar", false));
    private final ModeSetting when = add(new ModeSetting("When", "", "Inventory Open", "Inventory Open", "Always", "No Screen"));
    private final NumberSetting delay = add(new NumberSetting("Delay", "Ticks between drops", 2, 0, 20, 1));
    private final NumberSetting perTick = add(new NumberSetting("Per Action", "Stacks dropped each time", 1, 1, 9, 1));

    private int timer, droppedTotal;
    private long lastDropAt;

    public InventoryCleaner() {
        super("InventoryCleaner", "Drops junk and duplicate items", Category.PLAYER);
    }

    @Override
    public String getSuffix() { return dupes.isOn() ? "Dupes" : null; }

    @Override
    public void onTick() {
        if (timer > 0) { timer--; return; }
        boolean invOpen = mc.currentScreen instanceof InventoryScreen;
        switch (when.get()) {
            case "Inventory Open" -> { if (!invOpen) return; }
            case "No Screen" -> { if (mc.currentScreen != null) return; }
            default -> { if (mc.currentScreen != null && !invOpen) return; } // Always: but never inside chests etc.
        }
        var inv = mc.player.getInventory();
        boolean[] drop = new boolean[36];
        for (int i = 0; i < 36; i++) drop[i] = isJunk(inv.getStack(i));
        for (int i = 0; i < 9; i++) if (!hotbar.isOn()) drop[i] = false; // junk respects the Hotbar setting
        if (dupes.isOn()) markDuplicates(drop);                           // duplicates have their own "Include Hotbar"
        markWorseGear(drop); // worse gear can also go from the hotbar (never the item in your hand)
        for (int i = 0; i < 36; i++) {
            ItemStack s = inv.getStack(i);
            if (lowDurability.isOn() && worn(s) && (hotbar.isOn() || i >= 9)) drop[i] = true;
            if (drop[i] && isProtected(s)) drop[i] = false;
        }

        int dropped = 0;
        for (int i = 0; i < 36 && dropped < perTick.getInt(); i++) {
            if (!drop[i] || inv.getStack(i).isEmpty()) continue;
            if (inv.getStack(i) == mc.player.getMainHandStack()) continue;
            int screenSlot = i < 9 ? i + 36 : i;
            mc.interactionManager.clickSlot(mc.player.playerScreenHandler.syncId, screenSlot, 1, SlotActionType.THROW, mc.player);
            dropped++;
        }
        if (dropped > 0) { timer = delay.getInt(); droppedTotal += dropped; lastDropAt = System.currentTimeMillis(); }
        else if (droppedTotal > 0 && System.currentTimeMillis() - lastDropAt > 800) {
            if (notify.isOn()) dev.nyx.gui.Toasts.push("InventoryCleaner", "Dropped " + droppedTotal + " stack" + (droppedTotal == 1 ? "" : "s"), 0xFFFFB347);
            droppedTotal = 0;
        }
    }

    /** Keeps the first / fullest N stacks of every item; marks the others. Hotbar stacks count as kept first. */
    /**
     * Groups "the same thing" and keeps the best N of each group:
     *   blocks / items  -> same item, fullest stacks kept
     *   potions         -> same item AND same effects
     *   tools & gear    -> same kind (pickaxe, sword, helmet, bow...), best-rated kept (enchants, material, durability)
     */
    private void markDuplicates(boolean[] drop) {
        var inv = mc.player.getInventory();
        var aa = dev.nyx.Nyx.modules().get(dev.nyx.module.combat.AutoArmor.class);
        var pref = aa != null ? aa.preference() : dev.nyx.util.GearScore.Prefer.PROTECTION;
        Map<String, java.util.List<Integer>> groups = new HashMap<>();
        Map<String, Boolean> gearGroup = new HashMap<>();
        for (int i = 0; i < 36; i++) {
            ItemStack s = inv.getStack(i);
            if (s.isEmpty() || drop[i]) continue;
            if (protectValuables.isOn() && PROTECTED.contains(s.getItem())) continue;
            String key = dupeKey(s);
            if (key == null) continue;
            groups.computeIfAbsent(key, x -> new java.util.ArrayList<>()).add(i);
            gearGroup.put(key, key.startsWith("gear:"));
        }
        int k = keep.getInt();
        for (var en : groups.entrySet()) {
            var list = en.getValue();
            if (list.size() <= k) continue;
            boolean gear = gearGroup.get(en.getKey());
            list.sort((a, b) -> {
                // hotbar items are kept first when the hotbar isn't being cleaned
                boolean ha = a < 9 && !dupeHotbar.isOn(), hb = b < 9 && !dupeHotbar.isOn();
                if (ha != hb) return ha ? -1 : 1;
                // the item in your hand is always kept
                boolean ma = inv.getStack(a) == mc.player.getMainHandStack(), mb = inv.getStack(b) == mc.player.getMainHandStack();
                if (ma != mb) return ma ? -1 : 1;
                if (gear) {
                    int c = Double.compare(gearScore(inv.getStack(b), pref), gearScore(inv.getStack(a), pref));
                    if (c != 0) return c;
                } else if (keepFullest.isOn()) {
                    int c = Integer.compare(inv.getStack(b).getCount(), inv.getStack(a).getCount());
                    if (c != 0) return c;
                }
                return Integer.compare(a, b);
            });
            for (int j = k; j < list.size(); j++) {
                int slot = list.get(j);
                if (slot < 9 && !dupeHotbar.isOn()) continue;
                drop[slot] = true;
            }
        }
    }

    /** What counts as "the same" for duplicates, or null if this kind is switched off. */
    private String dupeKey(ItemStack s) {
        String id = net.minecraft.registry.Registries.ITEM.getId(s.getItem()).toString();
        // tools & gear by kind
        String tool = dev.nyx.util.GearScore.toolType(s);
        if (tool != null) return dupeGear.isOn() ? "gear:" + tool + (dev.nyx.util.GearScore.silk(s) ? ":silk" : "") : null;
        if (dev.nyx.util.GearScore.isSword(s)) return dupeGear.isOn() ? "gear:sword" : null;
        var slot = dev.nyx.util.GearScore.armorSlot(s);
        if (slot != null) return dupeGear.isOn() ? "gear:armor:" + slot.name() : null;
        String other = dev.nyx.util.GearScore.otherType(s);
        if (other != null) return dupeGear.isOn() ? "gear:" + other : null;
        // potions by effects
        var pc = s.get(net.minecraft.component.DataComponentTypes.POTION_CONTENTS);
        if (pc != null) {
            if (!dupePotions.isOn()) return null;
            StringBuilder sb = new StringBuilder("potion:").append(id);
            for (var e : pc.getEffects()) sb.append('|').append(e.getEffectType().getIdAsString()).append(':').append(e.getAmplifier());
            return sb.toString();
        }
        if (s.getItem() instanceof BlockItem) return dupeBlocks.isOn() ? "block:" + id : null;
        return dupeItems.isOn() ? "item:" + id : null;
    }

    private static double gearScore(ItemStack s, dev.nyx.util.GearScore.Prefer pref) {
        double v = dev.nyx.util.GearScore.tool(s, 10);
        if (v < 0) v = dev.nyx.util.GearScore.sword(s, 10);
        if (v < 0) v = dev.nyx.util.GearScore.armor(s, pref, 10);
        if (v < 0) v = dev.nyx.util.GearScore.other(s, 10);
        return v;
    }

    private void markWorseGear(boolean[] drop) {
        if (!worseArmor.isOn() && !worseSwords.isOn() && !worseTools.isOn() && !worseOther.isOn()) return;
        var inv = mc.player.getInventory();
        var aa = dev.nyx.Nyx.modules().get(dev.nyx.module.combat.AutoArmor.class);
        var pref = aa != null ? aa.preference() : dev.nyx.util.GearScore.Prefer.PROTECTION;
        double minD = aa != null ? aa.minDurability.get() : 10;
        int spare = keepSpare.isOn() ? 1 : 0;

        if (worseArmor.isOn()) {
            for (var slot : new net.minecraft.entity.EquipmentSlot[]{net.minecraft.entity.EquipmentSlot.HEAD,
                    net.minecraft.entity.EquipmentSlot.CHEST, net.minecraft.entity.EquipmentSlot.LEGS, net.minecraft.entity.EquipmentSlot.FEET}) {
                ItemStack worn = mc.player.getEquippedStack(slot);
                double wornScore = dev.nyx.util.GearScore.armorSlot(worn) == slot ? dev.nyx.util.GearScore.armor(worn, pref, minD) : -1e9;
                java.util.List<Integer> pieces = new java.util.ArrayList<>();
                for (int i = 0; i < 36; i++) if (dev.nyx.util.GearScore.armorSlot(inv.getStack(i)) == slot) pieces.add(i);
                pieces.sort((a, b) -> Double.compare(dev.nyx.util.GearScore.armor(inv.getStack(b), pref, minD),
                        dev.nyx.util.GearScore.armor(inv.getStack(a), pref, minD)));
                // keep: an upgrade over what you wear (AutoArmor puts it on) + optional spare
                int keepN = spare;
                if (!pieces.isEmpty() && dev.nyx.util.GearScore.armor(inv.getStack(pieces.get(0)), pref, minD) > wornScore) keepN++;
                for (int j = keepN; j < pieces.size(); j++) drop[pieces.get(j)] = true;
            }
        }
        if (worseSwords.isOn()) {
            java.util.List<Integer> swords = new java.util.ArrayList<>();
            for (int i = 0; i < 36; i++) if (dev.nyx.util.GearScore.isSword(inv.getStack(i))) swords.add(i);
            swords.sort((a, b) -> Double.compare(dev.nyx.util.GearScore.sword(inv.getStack(b), minD), dev.nyx.util.GearScore.sword(inv.getStack(a), minD)));
            double off = dev.nyx.util.GearScore.sword(mc.player.getOffHandStack(), minD);
            int keepN = 1 + spare;
            // a better sword in the offhand counts as your "best" one
            if (off > 0 && !swords.isEmpty() && off >= dev.nyx.util.GearScore.sword(inv.getStack(swords.get(0)), minD)) keepN--;
            for (int j = Math.max(0, keepN); j < swords.size(); j++) drop[swords.get(j)] = true;
        }
        if (worseTools.isOn())
            keepBestOf(drop, spare, s -> {
                String t = dev.nyx.util.GearScore.toolType(s);
                return t == null ? null : t + (silkSeparate.isOn() && dev.nyx.util.GearScore.silk(s) ? ":silk" : "");
            }, s -> dev.nyx.util.GearScore.tool(s, minD));
        if (worseOther.isOn())
            keepBestOf(drop, spare, dev.nyx.util.GearScore::otherType, s -> dev.nyx.util.GearScore.other(s, minD));
    }

    /** Groups items by kind; keeps the best (+ spare) of each kind, marks the rest. Offhand counts as one kept. */
    private void keepBestOf(boolean[] drop, int spare, java.util.function.Function<ItemStack, String> kind,
                            java.util.function.ToDoubleFunction<ItemStack> score) {
        var inv = mc.player.getInventory();
        java.util.Map<String, java.util.List<Integer>> groups = new java.util.HashMap<>();
        for (int i = 0; i < 36; i++) {
            String k = kind.apply(inv.getStack(i));
            if (k != null) groups.computeIfAbsent(k, x -> new java.util.ArrayList<>()).add(i);
        }
        String offKind = kind.apply(mc.player.getOffHandStack());
        for (var en : groups.entrySet()) {
            var list = en.getValue();
            list.sort((a, b) -> Double.compare(score.applyAsDouble(inv.getStack(b)), score.applyAsDouble(inv.getStack(a))));
            int keepN = 1 + spare;
            if (en.getKey().equals(offKind) && score.applyAsDouble(mc.player.getOffHandStack()) >= score.applyAsDouble(inv.getStack(list.get(0)))) keepN--;
            for (int j = Math.max(0, keepN); j < list.size(); j++) drop[list.get(j)] = true;
        }
    }


    private static final Set<String> FLOWERS = Set.of("dandelion", "poppy", "blue_orchid", "allium", "azure_bluet", "red_tulip",
            "orange_tulip", "white_tulip", "pink_tulip", "oxeye_daisy", "cornflower", "lily_of_the_valley", "sunflower", "lilac",
            "rose_bush", "peony", "wither_rose", "torchflower", "pitcher_plant", "pink_petals", "wildflowers", "open_eyeblossom", "closed_eyeblossom");

    private boolean isJunk(ItemStack s) {
        if (s.isEmpty()) return false;
        Item it = s.getItem();
        if ((food.isOn() && FOOD.contains(it)) || (soup.isOn() && SOUP.contains(it)) || (bowls.isOn() && it == Items.BOWL)
                || (seeds.isOn() && SEEDS.contains(it)) || (stone.isOn() && STONE.contains(it)) || (mob.isOn() && MOB.contains(it)))
            return true;
        if (bottles.isOn() && (it == Items.GLASS_BOTTLE || (it == Items.POTION && effects(s) == 0))) return true;
        if (badPotions.isOn() && (it == Items.POTION || it == Items.SPLASH_POTION || it == Items.LINGERING_POTION)
                && effects(s) > 0 && !hasGoodEffect(s)) return true;
        if (plants.isOn()) {
            String id = net.minecraft.registry.Registries.ITEM.getId(it).getPath();
            if (id.endsWith("_sapling") || id.endsWith("_propagule") || FLOWERS.contains(id)) return true;
        }
        return false;
    }

    private static int effects(ItemStack s) {
        var pc = s.get(net.minecraft.component.DataComponentTypes.POTION_CONTENTS);
        if (pc == null) return 0;
        int n = 0;
        for (var e : pc.getEffects()) n++;
        return n;
    }

    private static boolean hasGoodEffect(ItemStack s) {
        var pc = s.get(net.minecraft.component.DataComponentTypes.POTION_CONTENTS);
        if (pc == null) return false;
        for (var e : pc.getEffects()) if (e.getEffectType().value().isBeneficial()) return true;
        return false;
    }

    /** Almost broken (and not worth keeping for Mending, if that option is on). */
    private boolean worn(ItemStack s) {
        if (s.isEmpty() || !s.isDamageable() || s.getMaxDamage() <= 0) return false;
        double left = 100.0 * (s.getMaxDamage() - s.getDamage()) / s.getMaxDamage();
        if (left >= durabilityBelow.get()) return false;
        return !(exceptMending.isOn() && dev.nyx.util.GearScore.level(s, net.minecraft.enchantment.Enchantments.MENDING) > 0);
    }

    private boolean isProtected(ItemStack s) {
        if (protectNamed.isOn() && s.contains(net.minecraft.component.DataComponentTypes.CUSTOM_NAME)) return true;
        return protectShulkers.isOn() && s.getItem() instanceof BlockItem bi && bi.getBlock() instanceof ShulkerBoxBlock;
    }
}
