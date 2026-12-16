package dev.nyx.module.render;

import dev.nyx.gui.Theme;
import dev.nyx.module.Category;
import dev.nyx.module.Module;
import dev.nyx.setting.BooleanSetting;
import net.minecraft.client.gui.DrawContext;
import net.minecraft.component.DataComponentTypes;

/** Hunger + hidden saturation as bars above the hotbar, with a preview of what the food in your hand restores. */
public class SaturationHUD extends Module {
    private final BooleanSetting preview = add(new BooleanSetting("Food Preview", "Show what the held food restores", true));
    private final BooleanSetting numbers = add(new BooleanSetting("Numbers", "Show values as text", true));

    public SaturationHUD() {
        super("SaturationHUD", "Shows hunger and saturation", Category.RENDER);
    }

    @Override
    public void onHud(DrawContext ctx, float td) {
        if (mc.player.isCreative() || mc.player.isSpectator()) return;
        var hm = mc.player.getHungerManager();
        int food = hm.getFoodLevel();
        float sat = hm.getSaturationLevel();
        int w = 81, x = ctx.getScaledWindowWidth() / 2 + 10, y = ctx.getScaledWindowHeight() - 52;

        if (Theme.glass() && Theme.gui().glassHud.isOn()) {
            float fw = w * food / 20f, swd = w * Math.min(sat, 20) / 20f;
            dev.nyx.gui.RenderUtil.roundRect(ctx, x, y, w, 3, 1.5f, 0x30FFFFFF);
            if (fw > 0) dev.nyx.gui.RenderUtil.roundRect(ctx, x + w - Math.max(3, fw), y, Math.max(3, fw), 3, 1.5f, 0xFFE0A33A);
            dev.nyx.gui.RenderUtil.roundRect(ctx, x, y + 4, w, 2, 1, 0x20FFFFFF);
            if (swd > 0) dev.nyx.gui.RenderUtil.roundRect(ctx, x + w - Math.max(2, swd), y + 4, Math.max(2, swd), 2, 1, 0xFFFFE07A);
        } else {
            ctx.fill(x, y, x + w, y + 3, Theme.TRACK);
            ctx.fill(x + w - Math.round(w * food / 20f), y, x + w, y + 3, 0xFFE0A33A);       // hunger (fills from the right like vanilla)
            ctx.fill(x + w - Math.round(w * Math.min(sat, 20) / 20f), y + 4, x + w, y + 6, 0xFFFFE07A); // saturation
        }

        String text = numbers.isOn() ? String.format("%d · %.1f", food, sat) : "";
        var stack = mc.player.getMainHandStack();
        var fc = stack.get(DataComponentTypes.FOOD);
        if (preview.isOn() && fc != null) {
            int gain = Math.min(20 - food, fc.nutrition());
            int px = x + w - Math.round(w * Math.min(20, food + gain) / 20f);
            ctx.fill(px, y, x + w - Math.round(w * food / 20f), y + 3, 0x80FFFFFF);
            text += String.format("  +%d / +%.1f", fc.nutrition(), fc.saturation());
        }
        if (!text.isEmpty()) ctx.drawText(mc.textRenderer, text, x + w - mc.textRenderer.getWidth(text), y - 10, Theme.TEXT, true);
        int tw = text.isEmpty() ? 0 : mc.textRenderer.getWidth(text);
        dev.nyx.gui.hud.HudElement.report(Math.min(x, x + w - tw), text.isEmpty() ? y : y - 10, Math.max(w, tw), text.isEmpty() ? 6 : 16);
    }
}
