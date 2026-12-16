package dev.nyx.module.render;

import dev.nyx.module.Category;
import dev.nyx.module.Module;
import dev.nyx.particle.NyxParticles;
import dev.nyx.particle.Particle;
import dev.nyx.particle.ParticleSettings;
import dev.nyx.setting.BooleanSetting;
import dev.nyx.setting.NumberSetting;
import net.minecraft.entity.Entity;
import net.minecraft.entity.LivingEntity;

import java.util.HashMap;
import java.util.Iterator;
import java.util.Map;
import java.util.concurrent.ThreadLocalRandom;

/**
 * Glowing orbs that spill out of hit / killed mobs and bounce around on the blocks with
 * real (client-side) physics before fading. Purely cosmetic, only you see them.
 */
public class GlowOrbs extends Module {
    private final BooleanSetting onHit = add(new BooleanSetting("On Hit", "Orbs on every hit", true));
    private final BooleanSetting onKill = add(new BooleanSetting("On Kill", "A big fountain when something you hit dies", true));
    private final NumberSetting perHit = add(new NumberSetting("Orbs Per Hit", "", 4, 1, 20, 1)).visibleWhen(onHit::isOn);
    private final NumberSetting perKill = add(new NumberSetting("Orbs Per Kill", "", 24, 4, 80, 1)).visibleWhen(onKill::isOn);
    private final NumberSetting bounciness = add(new NumberSetting("Bounciness", "Energy kept on each bounce", 0.6, 0.0, 0.9, 0.05));
    private final ParticleSettings look = new ParticleSettings(this, "Dot", 0xFF6AE8FF, 0xFFB45CFF, 1.4, 70);

    /** Entities we hit recently -> time of last hit (so we know whose death is "ours"). */
    private final Map<LivingEntity, Long> victims = new HashMap<>();

    public GlowOrbs() {
        super("GlowOrbs", "Bouncy glowing orbs from hits and kills", Category.RENDER);
    }

    @Override
    public void onPreAttack(Entity e) {
        if (!(e instanceof LivingEntity le)) return;
        victims.put(le, System.currentTimeMillis());
        if (onHit.isOn()) burst(le, perHit.getInt(), 0.18);
    }

    @Override
    public void onTick() {
        long now = System.currentTimeMillis();
        Iterator<Map.Entry<LivingEntity, Long>> it = victims.entrySet().iterator();
        while (it.hasNext()) {
            var en = it.next();
            LivingEntity le = en.getKey();
            if (now - en.getValue() > 3000) { it.remove(); continue; }
            if (le.isDead() || le.getHealth() <= 0) {
                if (onKill.isOn()) burst(le, perKill.getInt(), 0.32);
                it.remove();
            }
        }
    }

    private void burst(LivingEntity e, int n, double up) {
        var r = ThreadLocalRandom.current();
        double cx = e.getX(), cy = e.getY() + e.getHeight() * 0.5, cz = e.getZ();
        for (int i = 0; i < n; i++) {
            double a = r.nextDouble(Math.PI * 2), s = r.nextDouble(0.05, 0.16);
            Particle p = NyxParticles.spawn(cx, cy, cz, Math.cos(a) * s, r.nextDouble(up * 0.5, up), Math.sin(a) * s);
            if (p == null) return;
            look.apply(p, 0.10f);
            p.gravity = 0.03;
            p.drag = 0.985;
            p.collide = true;
            p.bounce = bounciness.getFloat();
            p.shrink = false;
            p.twinkle = r.nextBoolean();
            p.life += r.nextInt(0, 30);
        }
    }

    @Override protected void onDisable() { victims.clear(); }
}
