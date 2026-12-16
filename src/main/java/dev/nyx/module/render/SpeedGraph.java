package dev.nyx.module.render;

import dev.nyx.gui.RenderUtil;
import dev.nyx.gui.Theme;
import dev.nyx.module.Category;
import dev.nyx.module.Module;
import dev.nyx.setting.NumberSetting;
import dev.nyx.util.ColorUtil;
import net.minecraft.client.gui.DrawContext;

/** Glass graph of your horizontal speed over the last few seconds. */
public class SpeedGraph extends Module {
    private final NumberSetting xPos = add(new NumberSetting("X", "", 4, 0, 1000, 1));
    private final NumberSetting yPos = add(new NumberSetting("Y", "", 300, 0, 1000, 1));
    private final NumberSetting width = add(new NumberSetting("Width", "", 110, 60, 240, 2));
    private final NumberSetting height = add(new NumberSetting("Height", "", 40, 20, 120, 2));

    private final float[] samples = new float[100];
    private int head;
    private float current;
    private double lastX = Double.NaN, lastZ = Double.NaN;

    @Override protected void onEnable() { lastX = lastZ = Double.NaN; }

    public SpeedGraph() {
        super("SpeedGraph", "Graph of your speed", Category.RENDER);
    }

    @Override
    public void onTick() {
        // blocks per second from the real position change, so riding/elytra count too
        double x = mc.player.getX(), z = mc.player.getZ();
        double dx = Double.isNaN(lastX) ? 0 : x - lastX, dz = Double.isNaN(lastZ) ? 0 : z - lastZ;
        lastX = x; lastZ = z;
        current = (float) Math.min(200, Math.sqrt(dx * dx + dz * dz) * 20);
        samples[head] = current;
        head = (head + 1) % samples.length;
    }

    @Override
    public void onHud(DrawContext ctx, float td) {
        float x = xPos.getFloat(), y = yPos.getFloat(), w = width.getFloat(), h = height.getFloat();
        RenderUtil.hudBox(ctx, x, y, w, h + 12);
        var font = mc.textRenderer;
        String t = String.format("%.1f b/s", current);
        ctx.drawText(font, "Speed", (int) x + 5, (int) y + 4, Theme.accent(), false);
        ctx.drawText(font, t, (int) (x + w - 5 - font.getWidth(t)), (int) y + 4, Theme.TEXT, false);
        float max = 10;
        for (float s : samples) max = Math.max(max, s);
        float gx = x + 5, gy = y + 14, gw = w - 10, gh = h - 5;
        int n = samples.length;
        float px = 0, py = 0;
        for (int i = 0; i < n; i++) {
            float s = samples[(head + i) % n];
            float sx = gx + gw * i / (n - 1), sy = gy + gh - gh * Math.min(1, s / max);
            if (i > 0) RenderUtil.line(ctx, px, py, sx, sy, 1f, ColorUtil.withAlpha(Theme.accent(i * 3), 230));
            px = sx; py = sy;
        }
    }
}
