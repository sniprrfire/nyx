package dev.nyx.module.movement;

import dev.nyx.gui.Theme;
import dev.nyx.module.Category;
import dev.nyx.module.Module;
import dev.nyx.setting.BooleanSetting;
import dev.nyx.util.InputUtil2;
import net.minecraft.client.gui.DrawContext;

/** Press sneak once to keep sneaking, press again to stop. Optional HUD indicator. */
public class ToggleSneak extends Module {
    private final BooleanSetting indicator = add(new BooleanSetting("Indicator", "Show [Sneaking] on screen", true));

    private boolean sneaking, wasDown;

    public ToggleSneak() {
        super("ToggleSneak", "Sneak is a toggle instead of hold", Category.MOVEMENT);
    }

    @Override
    public void onTick() {
        boolean down = InputUtil2.isPhysicallyDown(mc.options.sneakKey);
        if (down && !wasDown && mc.currentScreen == null) sneaking = !sneaking;
        wasDown = down;
        if (mc.player.getAbilities().flying) sneaking = false; // sneak = fly down while flying
        mc.options.sneakKey.setPressed(sneaking || down);
    }

    @Override
    public void onHud(DrawContext ctx, float td) {
        if (!indicator.isOn() || !sneaking) return;
        String s = "[Sneaking]";
        dev.nyx.gui.hud.HudElement.report(ctx.getScaledWindowWidth() / 2f - mc.textRenderer.getWidth(s) / 2f, ctx.getScaledWindowHeight() - 72, mc.textRenderer.getWidth(s), 9);
        ctx.drawText(mc.textRenderer, s, ctx.getScaledWindowWidth() / 2 - mc.textRenderer.getWidth(s) / 2,
                ctx.getScaledWindowHeight() - 72, Theme.accent(), true);
    }

    @Override
    protected void onDisable() {
        sneaking = false;
        if (mc.player != null) mc.options.sneakKey.setPressed(InputUtil2.isPhysicallyDown(mc.options.sneakKey));
    }
}
