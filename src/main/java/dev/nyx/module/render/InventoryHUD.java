package dev.nyx.module.render;

import dev.nyx.module.Category;
import dev.nyx.module.Module;
import dev.nyx.setting.BooleanSetting;
import dev.nyx.setting.NumberSetting;
import net.minecraft.client.gui.DrawContext;

/** Your main inventory (3x9) on screen, so you don't have to open it. */
public class InventoryHUD extends Module {
    private final NumberSetting xPos = add(new NumberSetting("X", "Offset from the right edge", 4, 0, 800, 1));
    private final NumberSetting yPos = add(new NumberSetting("Y", "Offset from the bottom edge", 60, 0, 500, 1));
    private final BooleanSetting background = add(new BooleanSetting("Background", "", true));

    public InventoryHUD() {
        super("InventoryHUD", "Shows your inventory on screen", Category.RENDER);
    }

    @Override
    public void onHud(DrawContext ctx, float td) {
        int w = 9 * 18, h = 3 * 18;
        int x0 = ctx.getScaledWindowWidth() - w - xPos.getInt(), y0 = ctx.getScaledWindowHeight() - h - yPos.getInt();
        if (background.isOn()) dev.nyx.gui.RenderUtil.hudBox(ctx, x0 - 3, y0 - 3, w + 6, h + 6);
        dev.nyx.gui.hud.HudElement.report(x0 - 3, y0 - 3, w + 6, h + 6);
        boolean glass = dev.nyx.gui.Theme.glass() && dev.nyx.gui.Theme.gui().glassHud.isOn();
        var inv = mc.player.getInventory();
        for (int i = 9; i < 36; i++) {
            int col = (i - 9) % 9, row = (i - 9) / 9;
            int x = x0 + col * 18 + 1, y = y0 + row * 18 + 1;
            if (glass) dev.nyx.gui.RenderUtil.roundRect(ctx, x - 0.5f, y - 0.5f, 17, 17, 3, 0x1AFFFFFF);
            else ctx.fill(x - 1, y - 1, x + 17, y + 17, 0x30FFFFFF);
            var s = inv.getStack(i);
            if (s.isEmpty()) continue;
            ctx.drawItem(s, x, y);
            ctx.drawStackOverlay(mc.textRenderer, s, x, y);
        }
    }
}
