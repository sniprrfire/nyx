package dev.nyx.module.render;

import dev.nyx.gui.Theme;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.gui.DrawContext;

/** Shared look for small HUD boxes: "Label value" lines, accent label, optional background. */
public final class HudText {
    private HudText() {}

    /** Box size for the given lines: {width, height} of the content (without padding). */
    public static int[] measure(String... lines) {
        var font = MinecraftClient.getInstance().textRenderer;
        int w = 0, n = 0;
        for (String l : lines) if (l != null) { w = Math.max(w, font.getWidth(l)); n++; }
        return new int[]{w, n * 10};
    }

    /** @return height used */
    public static int box(DrawContext ctx, int x, int y, boolean background, String... lines) {
        var font = MinecraftClient.getInstance().textRenderer;
        int w = 0, n = 0;
        for (String l : lines) if (l != null) { w = Math.max(w, font.getWidth(l)); n++; }
        if (n == 0) return 0;
        boolean glass = dev.nyx.gui.Theme.glass() && dev.nyx.gui.Theme.gui().glassHud.isOn();
        dev.nyx.gui.hud.HudElement.report(x - 5, y - 5, w + 10, n * 10 + 7);
        if (background) dev.nyx.gui.RenderUtil.hudBox(ctx, x - 5, y - 5, w + 10, n * 10 + 7);
        boolean shadow = !background || !glass;
        int yy = y;
        for (String l : lines) {
            if (l == null) continue;
            int sp = l.indexOf(' ');
            if (sp <= 0) ctx.drawText(font, l, x, yy, Theme.TEXT, shadow);
            else {
                String a = l.substring(0, sp), b = l.substring(sp);
                ctx.drawText(font, a, x, yy, Theme.accent(yy), shadow);
                ctx.drawText(font, b, x + font.getWidth(a), yy, Theme.TEXT, shadow);
            }
            yy += 10;
        }
        return n * 10;
    }
}
