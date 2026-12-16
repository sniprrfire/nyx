package dev.nyx.module.render;

import dev.nyx.module.Category;
import dev.nyx.module.Module;
import dev.nyx.setting.BooleanSetting;
import dev.nyx.setting.ColorSetting;
import dev.nyx.setting.NumberSetting;
import dev.nyx.util.ColorUtil;
import dev.nyx.util.Projection;
import net.minecraft.client.gui.DrawContext;
import net.minecraft.util.math.Vec3d;

import java.util.ArrayDeque;

/** A line along the path you walked, so you can find your way back. */
public class Breadcrumbs extends Module {
    private final NumberSetting maxPoints = add(new NumberSetting("Length", "Max points kept", 500, 50, 3000, 50));
    private final NumberSetting spacing = add(new NumberSetting("Spacing", "Blocks between points", 1.0, 0.25, 5.0, 0.25));
    private final BooleanSetting fade = add(new BooleanSetting("Fade", "Older parts fade out", true));
    private final ColorSetting color = add(new ColorSetting("Color", "", 0xFFFF55AA));

    private final ArrayDeque<Vec3d> points = new ArrayDeque<>();
    private Object world;

    public Breadcrumbs() {
        super("Breadcrumbs", "Draws the path you walked", Category.RENDER);
    }

    @Override public boolean rendersWorld() { return true; }

    @Override
    public void onTick() {
        if (world != mc.world) { points.clear(); world = mc.world; }
        Vec3d now = new Vec3d(mc.player.getX(), mc.player.getY() + 0.1, mc.player.getZ());
        Vec3d last = points.peekLast();
        if (last == null || last.squaredDistanceTo(now) >= spacing.get() * spacing.get()) {
            if (last != null && last.squaredDistanceTo(now) > 100 * 100) points.clear(); // teleported
            points.addLast(now);
            while (points.size() > maxPoints.getInt()) points.pollFirst();
        }
    }

    @Override
    public void onWorldOverlay(DrawContext ctx, float td, int sw, int sh) {
        int n = points.size(), i = 0, c = color.get();
        Vec3d prev = null;
        for (Vec3d p : points) {
            if (prev != null) {
                int a = fade.isOn() ? (int) (40 + 215f * i / n) : 255;
                Projection.line3D(ctx, prev.x, prev.y, prev.z, p.x, p.y, p.z, 1.5f, ColorUtil.withAlpha(c, a));
            }
            prev = p;
            i++;
        }
    }

    @Override protected void onDisable() { points.clear(); }
}
