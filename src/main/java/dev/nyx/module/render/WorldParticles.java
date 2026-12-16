package dev.nyx.module.render;

import dev.nyx.module.Category;
import dev.nyx.module.Module;
import dev.nyx.particle.NyxParticles;
import dev.nyx.particle.Particle;
import dev.nyx.particle.ParticleSettings;
import dev.nyx.setting.ModeSetting;
import dev.nyx.setting.NumberSetting;

import java.util.concurrent.ThreadLocalRandom;

/** Ambient Nyx particles floating around you (snow, fireflies, stars...). Client-side only. */
public class WorldParticles extends Module {
    private final ModeSetting motion = add(new ModeSetting("Motion", "How the particles move", "Snow", "Snow", "Fireflies", "Drift", "Rise", "Twinkle"));
    private final NumberSetting amount = add(new NumberSetting("Amount", "Particles per tick", 4, 1, 40, 1));
    private final NumberSetting radius = add(new NumberSetting("Radius", "Area around you", 12, 4, 32, 1));
    private final ParticleSettings look = new ParticleSettings(this, "Snowflake", 0xFFE8F4FF, 0xFF88BBFF, 1.0, 100);

    public WorldParticles() {
        super("WorldParticles", "Custom ambient particles around you", Category.RENDER);
    }

    @Override public String getSuffix() { return motion.get(); }

    @Override
    public void onTick() {
        var r = ThreadLocalRandom.current();
        double rad = radius.get();
        String mode = motion.get();
        for (int i = 0; i < amount.getInt(); i++) {
            double x = mc.player.getX() + r.nextDouble(-rad, rad);
            double y = mc.player.getY() + r.nextDouble(-2, mode.equals("Snow") ? 10 : 6);
            double z = mc.player.getZ() + r.nextDouble(-rad, rad);
            Particle p = NyxParticles.spawn(x, y, z, 0, 0, 0);
            if (p == null) return;
            look.apply(p, 0.08f);
            p.fadeIn = true;
            p.shrink = false;
            switch (mode) {
                case "Snow" -> {
                    p.vx = r.nextDouble(-0.01, 0.01); p.vz = r.nextDouble(-0.01, 0.01);
                    p.vy = -0.04 - r.nextDouble(0.03); p.drag = 1.0; p.collide = true;
                    p.spin = (r.nextFloat() - 0.5f) * 6f;
                }
                case "Fireflies" -> { p.wander = 0.006f; p.drag = 0.9; p.twinkle = true; }
                case "Rise" -> { p.vy = 0.015 + r.nextDouble(0.02); p.drag = 1.0; }
                case "Twinkle" -> { p.twinkle = true; p.drag = 1.0; p.spin = 2f; }
                default -> { p.vx = r.nextDouble(-0.02, 0.02); p.vy = r.nextDouble(-0.005, 0.01); p.vz = r.nextDouble(-0.02, 0.02); p.drag = 1.0; }
            }
        }
    }
}
