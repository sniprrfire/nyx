package dev.nyx.module.render;

import dev.nyx.module.Category;
import dev.nyx.module.Module;
import dev.nyx.particle.NyxParticles;
import dev.nyx.particle.Particle;
import dev.nyx.particle.ParticleSettings;
import dev.nyx.setting.BooleanSetting;
import dev.nyx.setting.ModeSetting;
import dev.nyx.setting.NumberSetting;
import net.minecraft.entity.Entity;
import net.minecraft.entity.LivingEntity;

import java.util.concurrent.ThreadLocalRandom;

/** Custom Nyx particles bursting from whatever you hit. Only you see them. */
public class HitParticles extends Module {
    private final ModeSetting pattern = add(new ModeSetting("Pattern", "How the burst moves", "Burst", "Burst", "Fountain", "Ring", "Spiral"));
    private final NumberSetting amount = add(new NumberSetting("Amount", "Particles per hit", 14, 2, 80, 1));
    private final NumberSetting speed = add(new NumberSetting("Speed", "", 1.0, 0.2, 3.0, 0.1));
    private final BooleanSetting gravity = add(new BooleanSetting("Gravity", "Particles fall and land on blocks", true));
    private final ParticleSettings look = new ParticleSettings(this, "Spark", 0xFFFF5577, 0xFF8844FF, 1.0, 18);

    public HitParticles() {
        super("HitParticles", "Custom particle burst on hits", Category.RENDER);
    }

    @Override public String getSuffix() { return look.shape.get(); }

    @Override
    public void onPreAttack(Entity e) {
        if (!(e instanceof LivingEntity)) return;
        var r = ThreadLocalRandom.current();
        double cx = e.getX(), cy = e.getY() + e.getHeight() * 0.6, cz = e.getZ();
        int n = amount.getInt();
        double sp = speed.get();
        for (int i = 0; i < n; i++) {
            double vx, vy, vz;
            switch (pattern.get()) {
                case "Fountain" -> { vx = r.nextDouble(-0.08, 0.08); vy = r.nextDouble(0.2, 0.4); vz = r.nextDouble(-0.08, 0.08); }
                case "Ring" -> {
                    double a = Math.PI * 2 * i / n;
                    vx = Math.cos(a) * 0.25; vy = 0.02; vz = Math.sin(a) * 0.25;
                }
                case "Spiral" -> {
                    double a = Math.PI * 6 * i / n;
                    vx = Math.cos(a) * 0.15; vy = 0.05 + 0.25 * i / n; vz = Math.sin(a) * 0.15;
                }
                default -> {
                    // random direction on a sphere, slightly upward
                    double th = r.nextDouble(Math.PI * 2), ph = Math.acos(r.nextDouble(-0.6, 1.0));
                    double s = r.nextDouble(0.12, 0.3);
                    vx = Math.sin(ph) * Math.cos(th) * s; vy = Math.cos(ph) * s; vz = Math.sin(ph) * Math.sin(th) * s;
                }
            }
            Particle p = NyxParticles.spawn(cx + r.nextDouble(-0.2, 0.2), cy + r.nextDouble(-0.3, 0.3), cz + r.nextDouble(-0.2, 0.2),
                    vx * sp, vy * sp, vz * sp);
            if (p == null) return;
            look.apply(p, 0.11f);
            p.drag = 0.9;
            p.gravity = gravity.isOn() ? 0.025 : 0;
            p.collide = gravity.isOn();
        }
    }
}
