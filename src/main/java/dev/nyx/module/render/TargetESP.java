package dev.nyx.module.render;

import dev.nyx.gui.Theme;
import dev.nyx.module.Category;
import dev.nyx.module.Module;
import dev.nyx.setting.ModeSetting;
import dev.nyx.setting.NumberSetting;
import dev.nyx.util.ColorUtil;
import dev.nyx.util.Projection;
import net.minecraft.client.gui.DrawContext;
import net.minecraft.entity.Entity;
import net.minecraft.entity.LivingEntity;
import net.minecraft.util.math.Vec3d;

/** Animated marker on the entity you are fighting (the last one you hit). Purely visual. */
public class TargetESP extends Module {
    private final ModeSetting style = add(new ModeSetting("Style", "", "Ring", "Ring", "Double Ring", "Box"));
    private final NumberSetting timeout = add(new NumberSetting("Timeout", "Seconds after your last hit", 3, 1, 10, 0.5));

    private LivingEntity target;
    private long lastHit;

    public TargetESP() {
        super("TargetESP", "Animated ring on your current opponent", Category.RENDER);
    }

    @Override public boolean rendersWorld() { return true; }

    @Override
    public void onPreAttack(Entity e) {
        if (e instanceof LivingEntity l) { target = l; lastHit = System.currentTimeMillis(); }
    }

    @Override
    public void onWorldOverlay(DrawContext ctx, float td, int sw, int sh) {
        if (target == null || target.isRemoved() || target.isDead()
                || System.currentTimeMillis() - lastHit > timeout.get() * 1000) { target = null; return; }
        Vec3d pos = target.getLerpedPos(td);
        double w = target.getWidth() * 0.75, h = target.getHeight();
        double t = System.currentTimeMillis() / 1000.0;
        int c = Theme.accent();

        if (style.is("Box")) {
            Projection.box3D(ctx, pos.x - w, pos.y, pos.z - w, pos.x + w, pos.y + h, pos.z + w, 1.5f, c);
            return;
        }
        // ring that bobs up and down the body
        double phase = (Math.sin(t * 2.5) + 1) / 2;
        ring(ctx, pos, w, pos.y + h * phase, c, t);
        if (style.is("Double Ring")) ring(ctx, pos, w, pos.y + h * (1 - phase), ColorUtil.withAlpha(c, 150), -t);
    }

    private static void ring(DrawContext ctx, Vec3d pos, double r, double y, int c, double spin) {
        int seg = 36;
        for (int i = 0; i < seg; i++) {
            double a0 = Math.PI * 2 * i / seg + spin, a1 = Math.PI * 2 * (i + 1) / seg + spin;
            int a = 90 + (int) (165 * (i / (double) seg)); // comet-like fade around the ring
            Projection.line3D(ctx, pos.x + Math.cos(a0) * r, y, pos.z + Math.sin(a0) * r,
                    pos.x + Math.cos(a1) * r, y, pos.z + Math.sin(a1) * r, 2f, ColorUtil.withAlpha(c, a));
        }
    }

    @Override protected void onDisable() { target = null; }
}
