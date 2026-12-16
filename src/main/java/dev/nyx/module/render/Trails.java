package dev.nyx.module.render;

import dev.nyx.module.Category;
import dev.nyx.module.Module;
import dev.nyx.particle.NyxParticles;
import dev.nyx.particle.Particle;
import dev.nyx.particle.ParticleSettings;
import dev.nyx.setting.BooleanSetting;
import dev.nyx.setting.ModeSetting;
import dev.nyx.setting.NumberSetting;

import java.util.concurrent.ThreadLocalRandom;

/** Custom Nyx particle trail behind you while moving (best seen in third person / F5). */
public class Trails extends Module {
    private final ModeSetting motion = add(new ModeSetting("Motion", "How trail particles move", "Float", "Float", "Rise", "Fall", "Still", "Flame"));
    private final NumberSetting density = add(new NumberSetting("Density", "Particles per tick", 2, 1, 15, 1));
    private final BooleanSetting onlyMoving = add(new BooleanSetting("Only Moving", "", true));
    private final BooleanSetting hideFirstPerson = add(new BooleanSetting("Hide 1st Person", "Don't spawn in first person", false));
    private final ParticleSettings look = new ParticleSettings(this, "Star", 0xFFB070FF, 0xFF40D0FF, 1.0, 30);

    public Trails() {
        super("Trails", "Custom particle trail behind you", Category.RENDER);
    }

    @Override public String getSuffix() { return look.shape.get(); }

    @Override
    public void onTick() {
        var pl = mc.player;
        if (onlyMoving.isOn() && pl.getVelocity().horizontalLengthSquared() < 0.001) return;
        if (hideFirstPerson.isOn() && mc.options.getPerspective().isFirstPerson()) return;
        var r = ThreadLocalRandom.current();
        boolean flame = motion.is("Flame");
        for (int i = 0; i < density.getInt(); i++) {
            double vy = switch (motion.get()) {
                case "Rise" -> 0.03;
                case "Fall" -> -0.02;
                case "Still" -> 0;
                case "Flame" -> 0.05;
                default -> 0.008;
            };
            Particle p = NyxParticles.spawn(pl.getX() + r.nextDouble(-0.25, 0.25), pl.getY() + r.nextDouble(0.05, 0.4),
                    pl.getZ() + r.nextDouble(-0.25, 0.25), r.nextDouble(-0.005, 0.005), vy, r.nextDouble(-0.005, 0.005));
            if (p == null) return;
            look.apply(p, 0.09f);
            p.drag = 0.96;
            if (flame) {
                // flame look: bright → dark end color, shrinks fast, wobbles while rising
                p.wander = 0.004f;
                if (look.colorMode.is("Custom")) p.colorEnd = dev.nyx.util.ColorUtil.blend(p.colorStart, 0xFF200000, 0.7f);
            }
        }
    }
}
