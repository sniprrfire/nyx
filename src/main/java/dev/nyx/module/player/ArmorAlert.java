package dev.nyx.module.player;

import dev.nyx.module.Category;
import dev.nyx.module.Module;
import dev.nyx.setting.BooleanSetting;
import dev.nyx.setting.NumberSetting;
import dev.nyx.util.ChatUtil;
import dev.nyx.util.ColorUtil;
import net.minecraft.client.gui.DrawContext;
import net.minecraft.entity.EquipmentSlot;
import net.minecraft.item.ItemStack;

/** Warns you (chat + flashing HUD text) when a piece of your armor is about to break. */
public class ArmorAlert extends Module {
    private static final EquipmentSlot[] SLOTS = {EquipmentSlot.HEAD, EquipmentSlot.CHEST, EquipmentSlot.LEGS, EquipmentSlot.FEET};
    private final NumberSetting threshold = add(new NumberSetting("Durability %", "Warn below", 15, 1, 50, 1));
    private final BooleanSetting chat = add(new BooleanSetting("Chat", "", true));
    private final BooleanSetting hud = add(new BooleanSetting("HUD", "Flashing warning on screen", true));

    private final boolean[] warned = new boolean[4];
    private String low;

    public ArmorAlert() {
        super("ArmorAlert", "Warns when armor is low", Category.PLAYER);
    }

    @Override
    public void onTick() {
        low = null;
        for (int i = 0; i < 4; i++) {
            ItemStack s = mc.player.getEquippedStack(SLOTS[i]);
            if (s.isEmpty() || !s.isDamageable()) { warned[i] = false; continue; }
            int pct = 100 * (s.getMaxDamage() - s.getDamage()) / s.getMaxDamage();
            if (pct <= threshold.get()) {
                String n = s.getName().getString();
                low = low == null ? n + " " + pct + "%" : low + ", " + n + " " + pct + "%";
                if (!warned[i] && chat.isOn()) ChatUtil.info("§c⚠ " + n + " is at " + pct + "% durability!");
                warned[i] = true;
            } else warned[i] = false;
        }
    }

    @Override
    public void onHud(DrawContext ctx, float td) {
        if (!hud.isOn() || low == null) return;
        String t = "⚠ Low armor: " + low;
        float pulse = (float) (0.55 + 0.45 * Math.sin(System.currentTimeMillis() / 150.0));
        int w = mc.textRenderer.getWidth(t);
        int x = (ctx.getScaledWindowWidth() - w) / 2, y = ctx.getScaledWindowHeight() / 2 - 40;
        dev.nyx.gui.RenderUtil.roundRect(ctx, x - 6, y - 4, w + 12, 16, 8, 0x90000000);
        dev.nyx.gui.hud.HudElement.report(x - 6, y - 4, w + 12, 16);
        ctx.drawText(mc.textRenderer, t, x, y, ColorUtil.withAlpha(0xFFFF4D4D, (int) (255 * pulse)), false);
    }

    @Override protected void onDisable() { java.util.Arrays.fill(warned, false); low = null; }
}
