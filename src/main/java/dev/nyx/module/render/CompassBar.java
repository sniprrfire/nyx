package dev.nyx.module.render;

import dev.nyx.Nyx;
import dev.nyx.gui.Theme;
import dev.nyx.module.Category;
import dev.nyx.module.Module;
import dev.nyx.setting.BooleanSetting;
import dev.nyx.setting.NumberSetting;
import net.minecraft.client.gui.DrawContext;
import net.minecraft.util.math.MathHelper;

/** Horizontal compass strip at the top of the screen, with your waypoints as markers. */
public class CompassBar extends Module {
    private final NumberSetting width = add(new NumberSetting("Width", "", 200, 100, 400, 10));
    private final NumberSetting yPos = add(new NumberSetting("Y", "Distance from the top", 4, 0, 200, 1));
    private final BooleanSetting degrees = add(new BooleanSetting("Degrees", "Show your exact heading", true));
    private final BooleanSetting waypoints = add(new BooleanSetting("Waypoints", "Mark waypoints on the bar", true));

    private static final String[] DIRS = {"S", "SW", "W", "NW", "N", "NE", "E", "SE"};

    public CompassBar() {
        super("CompassBar", "Compass strip at the top of the screen", Category.RENDER);
    }

    @Override
    public void onHud(DrawContext ctx, float td) {
        var font = mc.textRenderer;
        int w = width.getInt(), cx = ctx.getScaledWindowWidth() / 2, y = yPos.getInt(), half = w / 2;
        float yaw = MathHelper.wrapDegrees(mc.player.getYaw(td));
        float pxPerDeg = w / 180f; // the bar shows 180 degrees

        dev.nyx.gui.RenderUtil.hudBox(ctx, cx - half, y, w, 14);
        ctx.enableScissor(cx - half, y, cx + half, y + 14);
        for (int deg = -180; deg < 540; deg += 15) {
            float diff = MathHelper.wrapDegrees(deg - yaw);
            int x = cx + Math.round(diff * pxPerDeg);
            if (x < cx - half || x > cx + half) continue;
            if (deg % 45 == 0) {
                String d = DIRS[Math.floorMod(deg / 45, 8)];
                boolean main = d.length() == 1;
                ctx.drawText(font, d, x - font.getWidth(d) / 2, y + 3, main ? Theme.TEXT : Theme.TEXT_DIM, false);
            } else {
                ctx.fill(x, y + 9, x + 1, y + 13, 0x88FFFFFF);
            }
        }
        if (waypoints.isOn()) {
            Waypoints wp = Nyx.modules().get(Waypoints.class);
            for (var p : wp.here()) {
                double dx = p.x() + 0.5 - mc.player.getX(), dz = p.z() + 0.5 - mc.player.getZ();
                float target = (float) Math.toDegrees(Math.atan2(dz, dx)) - 90f;
                float diff = MathHelper.wrapDegrees(target - yaw);
                if (Math.abs(diff) > 90) continue;
                int x = cx + Math.round(diff * pxPerDeg);
                ctx.fill(x - 1, y, x + 2, y + 3, 0xFF55FFFF);
            }
        }
        ctx.disableScissor();
        dev.nyx.gui.RenderUtil.roundRect(ctx, cx - 0.75f, y + 10, 1.5f, 4, 0.75f, Theme.accent());
        if (degrees.isOn()) {
            String d = String.valueOf(Math.round(MathHelper.wrapDegrees(yaw + 180f) + 180f) % 360); // 0 = north
            ctx.drawText(font, d, cx - font.getWidth(d) / 2, y + 16, Theme.accent(), true);
        }
    }
}
