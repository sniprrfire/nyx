package dev.nyx.module.render;

import dev.nyx.module.Category;
import dev.nyx.module.Module;
import dev.nyx.setting.BooleanSetting;
import dev.nyx.setting.ColorSetting;
import dev.nyx.setting.NumberSetting;
import dev.nyx.util.ColorUtil;
import net.minecraft.client.gui.DrawContext;
import net.minecraft.entity.Entity;
import net.minecraft.entity.LivingEntity;

/** Shooter-style hit marker: a quick X around the crosshair whenever you hit something. */
public class Hitmarker extends Module {
    private final NumberSetting size = add(new NumberSetting("Size", "", 6, 3, 16, 0.5));
    private final NumberSetting duration = add(new NumberSetting("Duration", "Milliseconds", 300, 100, 1000, 25));
    private final BooleanSetting themeColor = add(new BooleanSetting("Theme Color", "", false));
    private final ColorSetting color = add(new ColorSetting("Color", "", 0xFFFFFFFF)).visibleWhen(() -> !themeColor.isOn());
    private final BooleanSetting critColor = add(new BooleanSetting("Crit Color", "Red marker on critical hits", true));

    private long lastHit;
    private boolean lastCrit;

    public Hitmarker() {
        super("Hitmarker", "X on the crosshair when you hit", Category.RENDER);
    }

    @Override
    public void onPreAttack(Entity target) {
        if (!(target instanceof LivingEntity)) return;
        lastHit = System.currentTimeMillis();
        var p = mc.player;
        lastCrit = p.fallDistance > 0 && !p.isOnGround() && !p.isClimbing() && !p.isTouchingWater();
    }

    @Override
    public void onHud(DrawContext ctx, float td) {
        float t = (System.currentTimeMillis() - lastHit) / duration.getFloat();
        if (t >= 1) return;
        int base = lastCrit && critColor.isOn() ? 0xFFFF4040 : themeColor.isOn() ? dev.nyx.gui.Theme.accent() : color.get();
        int c = ColorUtil.withAlpha(base, (int) (255 * (1 - t * t)));
        float cx = ctx.getScaledWindowWidth() / 2f, cy = ctx.getScaledWindowHeight() / 2f;
        float gap = 3 + t * 3, len = size.getFloat();
        for (int sx = -1; sx <= 1; sx += 2)
            for (int sy = -1; sy <= 1; sy += 2)
                dev.nyx.gui.RenderUtil.line(ctx, cx + sx * gap, cy + sy * gap, cx + sx * (gap + len), cy + sy * (gap + len), 1.5f, c);
    }
}
