package dev.nyx.module.render;

import dev.nyx.module.Category;
import dev.nyx.module.Module;
import dev.nyx.particle.NyxParticles;
import dev.nyx.particle.Particle;
import dev.nyx.particle.ParticleSettings;
import dev.nyx.setting.BooleanSetting;
import dev.nyx.setting.ColorSetting;
import dev.nyx.setting.ModeSetting;
import dev.nyx.setting.NumberSetting;
import dev.nyx.util.ColorUtil;
import dev.nyx.util.Projection;
import net.minecraft.client.gui.DrawContext;
import net.minecraft.entity.Entity;
import net.minecraft.entity.LivingEntity;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.concurrent.ThreadLocalRandom;

/** Effects when something you hit dies: a custom lightning bolt, a Nyx particle burst and/or a rising soul ring. */
public class KillEffects extends Module {
    private final ModeSetting effect = add(new ModeSetting("Effect", "", "Both", "Both", "Lightning", "Burst", "Soul"));
    private final BooleanSetting onlyPlayers = add(new BooleanSetting("Only Players", "Only for player kills", false));
    private final NumberSetting burstAmount = add(new NumberSetting("Burst Amount", "", 40, 5, 150, 5));
    private final ColorSetting boltColor = add(new ColorSetting("Bolt Color", "", 0xFFB8A8FF));
    private final ParticleSettings look = new ParticleSettings(this, "Star", 0xFFB070FF, 0xFFFF5577, 1.0, 35);

    private final Map<Integer, Long> hit = new HashMap<>();
    private record Bolt(List<double[]> points, long born) {}
    private record Soul(double x, double y, double z, long born) {}
    private final List<Bolt> bolts = new ArrayList<>();
    private final List<Soul> souls = new ArrayList<>();

    public KillEffects() {
        super("KillEffects", "Lightning / particles when you kill something", Category.RENDER);
    }

    @Override public boolean rendersWorld() { return true; }

    @Override
    public void onPreAttack(Entity target) {
        if (target instanceof LivingEntity) hit.put(target.getId(), System.currentTimeMillis());
    }

    @Override
    public void onTick() {
        long now = System.currentTimeMillis();
        hit.values().removeIf(t -> now - t > 4000);
        for (var it = hit.entrySet().iterator(); it.hasNext(); ) {
            var en = it.next();
            Entity e = mc.world.getEntityById(en.getKey());
            if (!(e instanceof LivingEntity l)) { it.remove(); continue; }
            if (!l.isDead() && l.getHealth() > 0) continue;
            it.remove();
            if (onlyPlayers.isOn() && !(e instanceof net.minecraft.entity.player.PlayerEntity)) continue;
            play(e.getX(), e.getY(), e.getZ(), e.getHeight());
        }
    }

    private void play(double x, double y, double z, double h) {
        var r = ThreadLocalRandom.current();
        String mode = effect.get();
        if (mode.equals("Both") || mode.equals("Lightning")) {
            List<double[]> pts = new ArrayList<>();
            double cx = x, cz = z;
            for (double yy = y + 14; yy > y; yy -= 0.9) {
                pts.add(new double[]{cx, yy, cz});
                cx = x + r.nextDouble(-0.7, 0.7);
                cz = z + r.nextDouble(-0.7, 0.7);
            }
            pts.add(new double[]{x, y, z});
            bolts.add(new Bolt(pts, System.currentTimeMillis()));
        }
        if (mode.equals("Both") || mode.equals("Burst")) {
            for (int i = 0; i < burstAmount.getInt(); i++) {
                double th = r.nextDouble(Math.PI * 2), sp = r.nextDouble(0.1, 0.35);
                Particle p = NyxParticles.spawn(x, y + h * 0.5, z, Math.cos(th) * sp, r.nextDouble(0.05, 0.4), Math.sin(th) * sp);
                if (p == null) break;
                look.apply(p, 0.12f);
                p.gravity = 0.02; p.drag = 0.92; p.collide = true;
            }
        }
        if (mode.equals("Soul")) souls.add(new Soul(x, y, z, System.currentTimeMillis()));
    }

    @Override
    public void onWorldOverlay(DrawContext ctx, float td, int sw, int sh) {
        long now = System.currentTimeMillis();
        bolts.removeIf(b -> now - b.born() > 450);
        souls.removeIf(s -> now - s.born() > 1500);
        for (Bolt b : bolts) {
            float t = (now - b.born()) / 450f;
            boolean flicker = ((now - b.born()) / 60) % 2 == 0;
            int a = (int) (255 * (1 - t) * (flicker ? 1 : 0.6f));
            int glowC = ColorUtil.withAlpha(boltColor.get(), a / 3), core = ColorUtil.withAlpha(ColorUtil.blend(boltColor.get(), 0xFFFFFFFF, 0.6f), a);
            List<double[]> pts = b.points();
            for (int i = 0; i + 1 < pts.size(); i++) {
                double[] p1 = pts.get(i), p2 = pts.get(i + 1);
                Projection.line3D(ctx, p1[0], p1[1], p1[2], p2[0], p2[1], p2[2], 6f, glowC);
                Projection.line3D(ctx, p1[0], p1[1], p1[2], p2[0], p2[1], p2[2], 2f, core);
            }
        }
        for (Soul s : souls) {
            float t = (now - s.born()) / 1500f;
            double y = s.y() + t * 2.5, rad = 0.3 + t * 0.6;
            int c = ColorUtil.withAlpha(look.color.get(), (int) (255 * (1 - t)));
            int seg = 24;
            for (int i = 0; i < seg; i++) {
                double a0 = Math.PI * 2 * i / seg, a1 = Math.PI * 2 * (i + 1) / seg;
                Projection.line3D(ctx, s.x() + Math.cos(a0) * rad, y, s.z() + Math.sin(a0) * rad,
                        s.x() + Math.cos(a1) * rad, y, s.z() + Math.sin(a1) * rad, 2f, c);
            }
        }
    }

    @Override protected void onDisable() { hit.clear(); bolts.clear(); souls.clear(); }
}
