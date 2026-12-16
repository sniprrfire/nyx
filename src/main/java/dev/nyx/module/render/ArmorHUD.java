package dev.nyx.module.render;

import dev.nyx.gui.Theme;
import dev.nyx.module.Category;
import dev.nyx.module.Module;
import dev.nyx.setting.BooleanSetting;
import dev.nyx.util.ColorUtil;
import net.minecraft.client.gui.DrawContext;
import net.minecraft.entity.EquipmentSlot;
import net.minecraft.item.ItemStack;
import net.minecraft.item.Items;

/** Your armor next to the hotbar with durability, plus a totem counter. */
public class ArmorHUD extends Module {
    private final BooleanSetting percent = add(new BooleanSetting("Percent", "Durability in % above each piece", true));
    private final BooleanSetting totems = add(new BooleanSetting("Totems", "Show totem count", true));

    private static final EquipmentSlot[] ARMOR = {EquipmentSlot.HEAD, EquipmentSlot.CHEST, EquipmentSlot.LEGS, EquipmentSlot.FEET};

    private ItemStack totemIcon;

    public ArmorHUD() {
        super("ArmorHUD", "Armor durability next to the hotbar", Category.RENDER);
    }

    public void render(DrawContext ctx) {
        if (mc.player.isCreative() || mc.player.isSpectator()) return;
        var font = mc.textRenderer;
        int x = ctx.getScaledWindowWidth() / 2 + 98;
        int y = ctx.getScaledWindowHeight() - 19;
        if (dev.nyx.gui.Theme.glass() && dev.nyx.gui.Theme.gui().glassHud.isOn()) {
            int n = 0;
            for (EquipmentSlot slot : ARMOR) if (!mc.player.getEquippedStack(slot).isEmpty()) n++;
            if (n > 0) dev.nyx.gui.RenderUtil.hudBox(ctx, x - 3, y - 2, ARMOR.length * 18 + 4, 20);
        }

        for (EquipmentSlot slot : ARMOR) {
            ItemStack s = mc.player.getEquippedStack(slot);
            if (!s.isEmpty()) {
                ctx.drawItem(s, x, y);
                ctx.drawStackOverlay(font, s, x, y);
                if (percent.isOn() && s.isDamageable()) {
                    float pct = 1f - (float) s.getDamage() / s.getMaxDamage();
                    String t = Math.round(pct * 100) + "";
                    ctx.drawText(font, t, x + 8 - font.getWidth(t) / 2, y - 9,
                            ColorUtil.blend(0xFFFF4444, 0xFF44FF66, pct), true);
                }
            }
            x += 18;
        }

        if (totems.isOn()) {
            int n = 0;
            var inv = mc.player.getInventory();
            for (int i = 0; i < 36; i++) if (inv.getStack(i).isOf(Items.TOTEM_OF_UNDYING)) n += inv.getStack(i).getCount();
            if (mc.player.getOffHandStack().isOf(Items.TOTEM_OF_UNDYING)) n++;
            if (n > 0) {
                if (totemIcon == null) totemIcon = new ItemStack(Items.TOTEM_OF_UNDYING);
                ctx.drawItem(totemIcon, x + 4, y);
                ctx.drawText(font, String.valueOf(n), x + 22, y + 5, Theme.accent(), true);
            }
        }
    }
}
