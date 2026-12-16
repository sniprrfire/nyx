package dev.nyx.module.render;

import dev.nyx.gui.Theme;
import dev.nyx.module.Category;
import dev.nyx.module.Module;
import dev.nyx.setting.BooleanSetting;
import dev.nyx.setting.ColorSetting;
import dev.nyx.setting.ModeSetting;
import dev.nyx.setting.NumberSetting;
import dev.nyx.util.ColorUtil;
import dev.nyx.util.Projection;
import net.minecraft.client.gui.DrawContext;
import net.minecraft.util.math.Vec3d;

import java.util.concurrent.ThreadLocalRandom;

/**
 * Neon-style cosmetics on your own player, seen in third person (F5): halo, wings, china hat and a
 * custom particle aura. Client-side only – other players don't see them.
 */
public class Cosmetics extends Module {
    private final BooleanSetting halo = add(new BooleanSetting("Halo", "Glowing ring above your head", true));
    private final BooleanSetting wings = add(new BooleanSetting("Wings", "Neon wings that flap", true));
    private final ModeSetting wingStyle = add(new ModeSetting("Wing Style", "", "Angel", "Angel", "Dragon", "Butterfly")).visibleWhen(wings::isOn);
    private final NumberSetting wingSize = add(new NumberSetting("Wing Size", "", 1.0, 0.5, 1.8, 0.05)).visibleWhen(wings::isOn);
    private final BooleanSetting chinaHat = add(new BooleanSetting("China Hat", "Cone hat on your head", false));
    private final BooleanSetting aura = add(new BooleanSetting("Aura", "Particles circling around you", false));
    private final ModeSetting auraMotion = add(new ModeSetting("Aura Motion", "", "Orbit", "Orbit", "Helix", "Rise")).visibleWhen(aura::isOn);
    private final NumberSetting auraAmount = add(new NumberSetting("Aura Amount", "Particles per tick", 2, 1, 10, 1)).visibleWhen(aura::isOn);
    private final BooleanSetting themeColor = add(new BooleanSetting("Theme Color", "Use the GUI accent color", true));
    private final ColorSetting color = add(new ColorSetting("Color", "", 0xFFFFD86B)).visibleWhen(() -> !themeColor.isOn());
    private final BooleanSetting auraFollow = add(new BooleanSetting("Aura Uses Cosmetic Color", "Aura takes the halo/wing color", false)).visibleWhen(aura::isOn);
    private final dev.nyx.particle.ParticleSettings auraLook = new dev.nyx.particle.ParticleSettings(this, "Star", 0xFFFFD86B, 0xFFFF6BD8, 1.0, 30);
    private final BooleanSetting whileSneaking = add(new BooleanSetting("While Sneaking", "Keep showing while you sneak", true));

    public Cosmetics() {
        super("Cosmetics", "Halo, wings, hat and aura (3rd person)", Category.RENDER);
    }

    @Override public boolean rendersWorld() { return true; }

    private boolean visible() {
        var p = mc.options.getPerspective();
        return !p.isFirstPerson() && !mc.player.isInvisible() && (whileSneaking.isOn() || !mc.player.isSneaking());
    }

    private int col() { return themeColor.isOn() ? Theme.accent() : color.get(); }

    @Override
    public void onTick() {
        if (!aura.isOn() || !visible()) return;
        var r = ThreadLocalRandom.current();
        var pl = mc.player;
        double a = pl.age * 0.25;
        int n = auraAmount.getInt();
        for (int i = 0; i < n; i++) {
            double ang = a + i * Math.PI * 2 / n;
            dev.nyx.particle.Particle p;
            switch (auraMotion.get()) {
                case "Helix" -> {
                    double h = (pl.age * 0.05 + (double) i / n) % 1.0;
                    p = dev.nyx.particle.NyxParticles.spawn(pl.getX() + Math.cos(ang) * 0.7, pl.getY() + h * 2.0, pl.getZ() + Math.sin(ang) * 0.7, 0, 0, 0);
                }
                case "Rise" -> p = dev.nyx.particle.NyxParticles.spawn(pl.getX() + Math.cos(ang) * 0.6, pl.getY() + 0.1,
                        pl.getZ() + Math.sin(ang) * 0.6, 0, 0.04 + r.nextDouble(0.02), 0);
                default -> {
                    p = dev.nyx.particle.NyxParticles.spawn(pl.getX(), pl.getY() + 0.2 + r.nextDouble(1.6), pl.getZ(), 0, 0.004, 0);
                    if (p != null) {
                        p.orbitX = pl.getX(); p.orbitZ = pl.getZ(); p.orbitRadius = 0.75; p.orbitSpeed = 0.18; p.orbitAngle = ang;
                    }
                }
            }
            if (p == null) return;
            auraLook.apply(p, 0.07f);
            if (auraFollow.isOn()) {
                p.colorStart = p.colorEnd = col();
            }
            p.drag = 1.0;
        }
    }

    @Override
    public void onWorldOverlay(DrawContext ctx, float td, int sw, int sh) {
        if (!visible()) return;
        var p = mc.player;
        Vec3d pos = p.getLerpedPos(td);
        double headY = pos.y + p.getHeight();
        double bodyYaw = Math.toRadians(p.getBodyYaw()); // MC yaw: 0 = +Z (south)
        double t = System.currentTimeMillis() / 1000.0;
        int c = col();

        if (halo.isOn()) ring(ctx, pos.x, headY + 0.25 + Math.sin(t * 2) * 0.03, pos.z, 0.32, c, 2f);

        if (chinaHat.isOn()) {
            double baseY = headY - 0.05, tipY = headY + 0.32, r = 0.6;
            ring(ctx, pos.x, baseY, pos.z, r, c, 1.5f);
            for (int i = 0; i < 16; i++) {
                double a = Math.PI * 2 * i / 16 + t * 0.5;
                Projection.line3D(ctx, pos.x + Math.cos(a) * r, baseY, pos.z + Math.sin(a) * r, pos.x, tipY, pos.z, 1f, ColorUtil.withAlpha(c, 150));
            }
        }

        if (wings.isOn()) drawWings(ctx, pos, bodyYaw, t, c);
    }

    private void drawWings(DrawContext ctx, Vec3d pos, double yaw, double t, int c) {
        // body axes: forward f, right r (in world space)
        double fx = -Math.sin(yaw), fz = Math.cos(yaw);
        double rx = -fz, rz = fx;
        double flap = Math.toRadians(25 + 15 * Math.sin(t * (mc.player.isOnGround() ? 2.2 : 5.5)));
        double s = wingSize.get();
        double backOff = 0.18, rootY = pos.y + 1.35;
        double[][] shape = switch (wingStyle.get()) {
            // points in wing space: (out, up), out = along the wing, up = height
            case "Dragon" -> new double[][]{{0, 0}, {0.35, 0.45}, {0.95, 0.65}, {1.25, 0.35}, {1.0, 0.05}, {0.8, -0.35}, {0.55, -0.1}, {0.35, -0.45}, {0.15, -0.15}, {0, 0}};
            case "Butterfly" -> new double[][]{{0, 0}, {0.3, 0.55}, {0.8, 0.75}, {0.95, 0.4}, {0.6, 0.05}, {0.85, -0.3}, {0.6, -0.6}, {0.25, -0.35}, {0, 0}};
            default -> new double[][]{{0, 0}, {0.25, 0.4}, {0.7, 0.62}, {1.15, 0.55}, {1.0, 0.25}, {0.85, -0.05}, {0.6, -0.35}, {0.3, -0.5}, {0, 0}};
        };
        for (int side = -1; side <= 1; side += 2) {
            // wing plane spans "out" (sideways, swept back by the flap angle) and "up"
            double ox = rx * side * Math.cos(flap) - fx * Math.sin(flap);
            double oz = rz * side * Math.cos(flap) - fz * Math.sin(flap);
            double bx = pos.x - fx * backOff, bz = pos.z - fz * backOff;
            Vec3d prev = null;
            for (double[] pt : shape) {
                double out = pt[0] * s, up = pt[1] * s;
                Vec3d cur = new Vec3d(bx + ox * out, rootY + up, bz + oz * out);
                if (prev != null) Projection.line3D(ctx, prev.x, prev.y, prev.z, cur.x, cur.y, cur.z, 2f, c);
                prev = cur;
            }
            // a few "feathers" from the root
            for (int i = 2; i < shape.length - 2; i += 2) {
                double out = shape[i][0] * s, up = shape[i][1] * s;
                Projection.line3D(ctx, bx, rootY, bz, bx + ox * out, rootY + up, bz + oz * out, 1f, ColorUtil.withAlpha(c, 110));
            }
        }
    }

    private static void ring(DrawContext ctx, double x, double y, double z, double r, int c, float w) {
        int seg = 28;
        for (int i = 0; i < seg; i++) {
            double a0 = Math.PI * 2 * i / seg, a1 = Math.PI * 2 * (i + 1) / seg;
            Projection.line3D(ctx, x + Math.cos(a0) * r, y, z + Math.sin(a0) * r, x + Math.cos(a1) * r, y, z + Math.sin(a1) * r, w, c);
        }
    }
}
