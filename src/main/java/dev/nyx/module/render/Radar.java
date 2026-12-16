package dev.nyx.module.render;

import dev.nyx.gui.RenderUtil;
import dev.nyx.gui.Theme;
import dev.nyx.module.Category;
import dev.nyx.module.Module;
import dev.nyx.setting.BooleanSetting;
import dev.nyx.setting.ColorSetting;
import dev.nyx.setting.ModeSetting;
import dev.nyx.setting.NumberSetting;
import dev.nyx.util.Friends;
import net.minecraft.client.gui.DrawContext;
import net.minecraft.entity.Entity;
import net.minecraft.entity.ItemEntity;
import net.minecraft.entity.mob.Monster;
import net.minecraft.entity.passive.AnimalEntity;
import net.minecraft.entity.player.PlayerEntity;

/** Glass radar on the HUD: entities around you, rotated with your view. */
public class Radar extends Module {
    private final ModeSetting shape = add(new ModeSetting("Shape", "", "Circle", "Circle", "Square"));
    private final NumberSetting size = add(new NumberSetting("Size", "", 90, 50, 180, 2));
    private final NumberSetting range = add(new NumberSetting("Range", "Blocks shown from center to edge", 48, 8, 256, 8));
    private final NumberSetting posX = add(new NumberSetting("X", "Distance from the left edge", 4, 0, 1000, 1));
    private final NumberSetting posY = add(new NumberSetting("Y", "Distance from the top", 24, 0, 1000, 1));
    private final BooleanSetting rotate = add(new BooleanSetting("Rotate", "Rotate with your view (up = where you look)", true));
    private final BooleanSetting names = add(new BooleanSetting("Player Names", "", true));
    private final BooleanSetting hostiles = add(new BooleanSetting("Hostiles", "", true));
    private final BooleanSetting passives = add(new BooleanSetting("Passives", "", false));
    private final BooleanSetting items = add(new BooleanSetting("Items", "", false));
    private final ColorSetting playerColor = add(new ColorSetting("Player Color", "", 0xFFFF5566));
    private final ColorSetting friendColor = add(new ColorSetting("Friend Color", "", 0xFF55DDFF));
    private final ColorSetting hostileColor = add(new ColorSetting("Hostile Color", "", 0xFFFFAA33));
    private final ColorSetting passiveColor = add(new ColorSetting("Passive Color", "", 0xFF66FF77));

    public Radar() {
        super("Radar", "Glass radar with nearby entities", Category.RENDER);
    }

    @Override
    public void onHud(DrawContext ctx, float td) {
        if (mc.options.hudHidden) return;
        float s = size.getFloat(), x = posX.getFloat(), y = posY.getFloat();
        boolean circle = shape.is("Circle");
        dev.nyx.gui.hud.HudElement.report(x, y, s, s);
        float r = circle ? s / 2 : Math.max(4, Theme.gui().cornerRadius.getFloat());
        RenderUtil.shadow(ctx, x, y, s, s, r, 6, 100);
        RenderUtil.roundRectGradient(ctx, x, y, s, s, r, Theme.glassTop() | 0xA0000000, Theme.glassBottom() | 0xB8000000);
        float cx = x + s / 2, cy = y + s / 2;
        // cross hair + range ring
        RenderUtil.roundRect(ctx, cx - 0.25f, y + 4, 0.5f, s - 8, 0.25f, 0x22FFFFFF);
        RenderUtil.roundRect(ctx, x + 4, cy - 0.25f, s - 8, 0.5f, 0.25f, 0x22FFFFFF);
        RenderUtil.roundOutline(ctx, cx - s / 4, cy - s / 4, s / 2, s / 2, s / 4, 0.5f, 0x1EFFFFFF);
        RenderUtil.roundOutline(ctx, x, y, s, s, r, 0.5f, Theme.glassBorder());

        double yaw = Math.toRadians(rotate.isOn() ? mc.player.getYaw(td) : 180);
        double cos = Math.cos(yaw), sin = Math.sin(yaw);
        double scale = (s / 2 - 4) / range.get();
        var pp = mc.player.getLerpedPos(td);
        var font = mc.textRenderer;

        for (Entity e : mc.world.getEntities()) {
            if (e == mc.player) continue;
            int col;
            if (e instanceof PlayerEntity p) col = Friends.is(p) ? friendColor.get() : playerColor.get();
            else if (e instanceof Monster) { if (!hostiles.isOn()) continue; col = hostileColor.get(); }
            else if (e instanceof AnimalEntity) { if (!passives.isOn()) continue; col = passiveColor.get(); }
            else if (e instanceof ItemEntity) { if (!items.isOn()) continue; col = 0xFFDDDDDD; }
            else continue;
            var ep = e.getLerpedPos(td);
            double dx = ep.x - pp.x, dz = ep.z - pp.z;
            // world → radar (up = facing direction)
            double rx = -(dx * cos + dz * sin), ry = -(dz * cos - dx * sin);
            double px = rx * scale, py = ry * scale;
            double lim = s / 2 - 4;
            if (circle) {
                double d = Math.sqrt(px * px + py * py);
                if (d > lim) { px *= lim / d; py *= lim / d; }
            } else {
                px = Math.max(-lim, Math.min(lim, px));
                py = Math.max(-lim, Math.min(lim, py));
            }
            float ex = (float) (cx + px), ey = (float) (cy + py);
            float dot = e instanceof PlayerEntity ? 2.2f : 1.6f;
            if (Theme.glowOn() && e instanceof PlayerEntity) RenderUtil.glow(ctx, ex - dot, ey - dot, dot * 2, dot * 2, dot, col, 2);
            RenderUtil.circle(ctx, ex, ey, dot, col);
            if (names.isOn() && e instanceof PlayerEntity p) {
                String n = p.getGameProfile().name();
                var m = ctx.getMatrices();
                m.pushMatrix();
                m.translate(ex, ey - 7);
                m.scale(0.6f, 0.6f);
                ctx.drawText(font, n, -font.getWidth(n) / 2, 0, 0xFFFFFFFF, true);
                m.popMatrix();
            }
        }
        // you: small arrow in the middle
        RenderUtil.circle(ctx, cx, cy, 2.4f, Theme.accent());
        RenderUtil.circle(ctx, cx, cy, 1.1f, 0xFFFFFFFF);
    }
}
