package dev.nyx.module.render;

import dev.nyx.gui.Theme;
import dev.nyx.module.Category;
import dev.nyx.module.Module;
import dev.nyx.particle.NyxParticles;
import dev.nyx.particle.Particle;
import dev.nyx.particle.ParticleSettings;
import dev.nyx.setting.BooleanSetting;
import dev.nyx.setting.NumberSetting;
import dev.nyx.util.ColorUtil;
import dev.nyx.util.Projection;
import net.minecraft.client.gui.DrawContext;
import net.minecraft.entity.Entity;
import net.minecraft.entity.LivingEntity;
import net.minecraft.util.math.Vec3d;

import java.util.ArrayList;
import java.util.List;
import java.util.concurrent.ThreadLocalRandom;

/**
 * Anime-style hit impact: fast spark needles flying out of the hit point plus a
 * shockwave ring and a short star flash. Crits get a bigger, golden version.
 */
public class HitSparks extends Module {
    private final NumberSetting needles = add(new NumberSetting("Needles", "Spark needles per hit", 10, 2, 40, 1));
    private final NumberSetting force = add(new NumberSetting("Force", "How fast sparks fly out", 1.0, 0.3, 3.0, 0.1));
    private final BooleanSetting shockwave = add(new BooleanSetting("Shockwave", "Expanding ring at the impact point", true));
    private final BooleanSetting flash = add(new BooleanSetting("Impact Flash", "Four-point star flash on the target", true));
    private final BooleanSetting critBoost = add(new BooleanSetting("Crit Boost", "Crits: 2x sparks in gold", true));
    private final dev.nyx.setting.ColorSetting critColor = add(new dev.nyx.setting.ColorSetting("Crit Color", "Color of crit sparks", 0xFFFFB020)).visibleWhen(critBoost::isOn);
    private final NumberSetting ringSize = add(new NumberSetting("Ring Size", "Shockwave size", 1.0, 0.3, 3.0, 0.1)).visibleWhen(shockwave::isOn);
    private final NumberSetting flashSize = add(new NumberSetting("Flash Size", "", 1.0, 0.3, 3.0, 0.1)).visibleWhen(flash::isOn);
    private final BooleanSetting critsOnly = add(new BooleanSetting("Crits Only", "", false));
    private final ParticleSettings look = new ParticleSettings(this, "Spark", 0xFFFFFFFF, 0xFF7A5CFF, 1.0, 9);

    private record Impact(Vec3d pos, long start, boolean crit, float size) {}
    private final List<Impact> impacts = new ArrayList<>();

    public HitSparks() {
        super("HitSparks", "Spark needles, shockwave and flash on hits", Category.RENDER);
    }

    @Override public boolean rendersWorld() { return true; }

    private boolean isCrit() {
        var p = mc.player;
        return p.fallDistance > 0 && !p.isOnGround() && !p.isClimbing() && !p.isTouchingWater() && !p.hasVehicle();
    }

    @Override
    public void onPreAttack(Entity e) {
        if (!(e instanceof LivingEntity)) return;
        boolean crit = isCrit();
        if (critsOnly.isOn() && !crit) return;
        boolean big = crit && critBoost.isOn();
        var r = ThreadLocalRandom.current();
        // impact point: towards the attacker on the target's hitbox
        Vec3d c = new Vec3d(e.getX(), e.getY() + e.getHeight() * 0.55, e.getZ());
        Vec3d toMe = new Vec3d(mc.player.getX() - c.x, 0, mc.player.getZ() - c.z);
        if (toMe.lengthSquared() > 1e-4) c = c.add(toMe.normalize().multiply(e.getWidth() * 0.5));

        int n = needles.getInt() * (big ? 2 : 1);
        double f = force.get() * (big ? 1.4 : 1.0);
        for (int i = 0; i < n; i++) {
            double th = r.nextDouble(Math.PI * 2), ph = Math.acos(r.nextDouble(-1, 1));
            double s = r.nextDouble(0.35, 0.75) * f;
            Particle p = NyxParticles.spawn(c.x, c.y, c.z,
                    Math.sin(ph) * Math.cos(th) * s, Math.cos(ph) * s * 0.8, Math.sin(ph) * Math.sin(th) * s);
            if (p == null) break;
            look.apply(p, 0.09f);
            if (big) { p.colorStart = dev.nyx.util.ColorUtil.blend(critColor.get(), 0xFFFFFFFF, 0.6f); p.colorEnd = critColor.get(); p.rainbow = false; }
            p.drag = 0.72;
            p.gravity = 0.01;
            p.life = Math.max(4, p.life + r.nextInt(-2, 3));
        }
        impacts.add(new Impact(c, System.currentTimeMillis(), big, (float) (big ? 1.4 : 1.0)));
        if (impacts.size() > 12) impacts.remove(0);
    }

    @Override
    public void onWorldOverlay(DrawContext ctx, float td, int sw, int sh) {
        long now = System.currentTimeMillis();
        impacts.removeIf(i -> now - i.start() > 450);
        for (Impact im : impacts) {
            float t = (now - im.start()) / 450f;
            float ease = 1 - (1 - t) * (1 - t) * (1 - t);
            int base = im.crit() ? critColor.get() : Theme.accent();
            if (shockwave.isOn()) {
                double rad = (0.15 + 0.9 * ease) * im.size() * ringSize.get();
                int col = ColorUtil.withAlpha(base, (int) (230 * (1 - t)));
                int seg = 28;
                // ring facing the camera-ish: horizontal + vertical ring = a little "gyroscope" burst
                for (int k = 0; k < seg; k++) {
                    double a0 = Math.PI * 2 * k / seg, a1 = Math.PI * 2 * (k + 1) / seg;
                    Projection.line3D(ctx, im.pos().x + Math.cos(a0) * rad, im.pos().y, im.pos().z + Math.sin(a0) * rad,
                            im.pos().x + Math.cos(a1) * rad, im.pos().y, im.pos().z + Math.sin(a1) * rad, 2f * (1 - t) + 0.5f, col);
                }
            }
            if (flash.isOn() && t < 0.5f && Projection.project(im.pos().x, im.pos().y, im.pos().z)) {
                float ft = t / 0.5f;
                float len = (float) (Math.min(60, 1.8 * Projection.scale) * im.size() * flashSize.get() * (1 - ft * 0.6f));
                float x = (float) Projection.sx, y = (float) Projection.sy;
                int a = (int) (255 * (1 - ft));
                int core = ColorUtil.withAlpha(0xFFFFFFFF, a), glow = ColorUtil.withAlpha(base, a);
                dev.nyx.gui.RenderUtil.line(ctx, x - len, y, x + len, y, 2.5f, glow);
                dev.nyx.gui.RenderUtil.line(ctx, x, y - len, x, y + len, 2.5f, glow);
                dev.nyx.gui.RenderUtil.line(ctx, x - len * 0.6f, y, x + len * 0.6f, y, 1f, core);
                dev.nyx.gui.RenderUtil.line(ctx, x, y - len * 0.6f, x, y + len * 0.6f, 1f, core);
                dev.nyx.gui.RenderUtil.circle(ctx, x, y, 2.5f * (1 - ft) + 1, core);
            }
        }
    }

    @Override protected void onDisable() { impacts.clear(); }
}
