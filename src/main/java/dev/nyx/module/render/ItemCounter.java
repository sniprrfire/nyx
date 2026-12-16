package dev.nyx.module.render;

import dev.nyx.module.Category;
import dev.nyx.module.Module;
import dev.nyx.setting.BooleanSetting;
import dev.nyx.setting.NumberSetting;
import net.minecraft.client.gui.DrawContext;
import net.minecraft.item.Item;
import net.minecraft.item.ItemStack;
import net.minecraft.item.Items;

import java.util.ArrayList;
import java.util.List;

/** Shows how many of your important items you're carrying (icons + counts). */
public class ItemCounter extends Module {
    private final NumberSetting xPos = add(new NumberSetting("X", "", 4, 0, 800, 1));
    private final NumberSetting yPos = add(new NumberSetting("Y", "", 230, 0, 500, 1));
    private final BooleanSetting background = add(new BooleanSetting("Background", "Glass box behind the icons", true));
    private final BooleanSetting horizontal = add(new BooleanSetting("Horizontal", "Row instead of column", false));
    private final BooleanSetting hideZero = add(new BooleanSetting("Hide Empty", "Skip items you have none of", true));
    private final BooleanSetting totems = add(new BooleanSetting("Totems", "", true));
    private final BooleanSetting pearls = add(new BooleanSetting("Ender Pearls", "", true));
    private final BooleanSetting gapples = add(new BooleanSetting("Golden Apples", "Golden + enchanted golden apples", true));
    private final BooleanSetting arrows = add(new BooleanSetting("Arrows", "", true));
    private final BooleanSetting xp = add(new BooleanSetting("XP Bottles", "", true));
    private final BooleanSetting fireworks = add(new BooleanSetting("Fireworks", "", true));
    private final BooleanSetting food = add(new BooleanSetting("Food", "All food items", false));

    private final List<ItemStack> icons = new ArrayList<>();
    private final List<Integer> counts = new ArrayList<>();
    private final java.util.Map<Item, ItemStack> stacks = new java.util.HashMap<>();

    public ItemCounter() {
        super("ItemCounter", "Counts totems, pearls, apples and more", Category.RENDER);
    }

    private int count(Item... items) {
        int n = 0;
        var inv = mc.player.getInventory();
        for (int i = 0; i < 36; i++) for (Item it : items) if (inv.getStack(i).isOf(it)) n += inv.getStack(i).getCount();
        for (Item it : items) if (mc.player.getOffHandStack().isOf(it)) n += mc.player.getOffHandStack().getCount();
        return n;
    }

    private int countFood() {
        int n = 0;
        var inv = mc.player.getInventory();
        for (int i = 0; i < 36; i++) if (inv.getStack(i).contains(net.minecraft.component.DataComponentTypes.FOOD)) n += inv.getStack(i).getCount();
        return n;
    }

    private void entry(boolean on, Item icon, int n) {
        if (!on || (hideZero.isOn() && n == 0)) return;
        icons.add(stacks.computeIfAbsent(icon, ItemStack::new));
        counts.add(n);
    }

    private int tickTimer;

    /** Counting walks the inventory 7 times, so do it on the tick (5x per second) instead of every frame. */
    @Override
    public void onTick() {
        if (tickTimer-- > 0 && !icons.isEmpty()) return;
        tickTimer = 4;
        icons.clear(); counts.clear();
        entry(totems.isOn(), Items.TOTEM_OF_UNDYING, count(Items.TOTEM_OF_UNDYING));
        entry(pearls.isOn(), Items.ENDER_PEARL, count(Items.ENDER_PEARL));
        entry(gapples.isOn(), Items.GOLDEN_APPLE, count(Items.GOLDEN_APPLE, Items.ENCHANTED_GOLDEN_APPLE));
        entry(arrows.isOn(), Items.ARROW, count(Items.ARROW, Items.SPECTRAL_ARROW, Items.TIPPED_ARROW));
        entry(xp.isOn(), Items.EXPERIENCE_BOTTLE, count(Items.EXPERIENCE_BOTTLE));
        entry(fireworks.isOn(), Items.FIREWORK_ROCKET, count(Items.FIREWORK_ROCKET));
        entry(food.isOn(), Items.COOKED_BEEF, countFood());
    }

    @Override
    public void onHud(DrawContext ctx, float td) {
        if (icons.isEmpty()) return;
        var font = mc.textRenderer;
        int x0 = xPos.getInt(), y0 = yPos.getInt();
        // box size
        int bw = 0, bh = 0;
        for (int i = 0; i < icons.size(); i++) {
            int iw = 18 + font.getWidth(String.valueOf(counts.get(i)));
            if (horizontal.isOn()) { bw += iw + (i > 0 ? 6 : 0); bh = 16; } else { bw = Math.max(bw, iw); bh += 18; }
        }
        if (!horizontal.isOn()) bh -= 2;
        if (background.isOn()) dev.nyx.gui.RenderUtil.hudBox(ctx, x0 - 4, y0 - 4, bw + 8, bh + 8);
        dev.nyx.gui.hud.HudElement.report(x0 - 4, y0 - 4, bw + 8, bh + 8);
        int x = x0, y = y0;
        for (int i = 0; i < icons.size(); i++) {
            String c = String.valueOf(counts.get(i));
            ctx.drawItem(icons.get(i), x, y);
            ctx.drawText(font, c, x + 18, y + 5, 0xFFFFFFFF, !background.isOn());
            if (horizontal.isOn()) x += 18 + font.getWidth(c) + 6; else y += 18;
        }
    }
}
