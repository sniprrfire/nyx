package dev.nyx.particle;

import net.minecraft.client.MinecraftClient;
import net.minecraft.util.math.BlockPos;

import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.List;
import java.util.concurrent.ThreadLocalRandom;

/**
 * Nyx's own particle engine. Particles are simulated on the client tick (20/s) and interpolated per frame,
 * then drawn by {@link ParticleRenderer} on the world overlay layer. No vanilla ParticleManager involved.
 * Render thread only.
 */
public final class NyxParticles {
    public static final int MAX = 3000;

    private static final List<Particle> live = new ArrayList<>(512);
    private static final ArrayDeque<Particle> pool = new ArrayDeque<>(512);
    private static final BlockPos.Mutable tmp = new BlockPos.Mutable();

    private NyxParticles() {}

    /** A fresh (recycled) particle at the given spot, already added to the live list. Null when at the cap. */
    public static Particle spawn(double x, double y, double z, double vx, double vy, double vz) {
        if (live.size() >= MAX) return null;
        Particle p = pool.isEmpty() ? new Particle() : pool.pop();
        p.x = p.px = x; p.y = p.py = y; p.z = p.pz = z;
        p.vx = vx; p.vy = vy; p.vz = vz;
        p.gravity = 0; p.drag = 0.98; p.age = 0; p.life = 20;
        p.size = 0.12f; p.rot = 0; p.spin = 0;
        p.shape = Shape.DOT; p.colorStart = p.colorEnd = 0xFFFFFFFF;
        p.rainbow = false; p.hueOffset = 0; p.glow = true; p.collide = false; p.bounce = 0.25f;
        p.shrink = true; p.fadeIn = false; p.twinkle = false; p.wander = 0;
        p.orbitRadius = 0; p.orbitSpeed = 0; p.orbitAngle = 0;
        live.add(p);
        return p;
    }

    public static boolean isEmpty() { return live.isEmpty(); }
    public static int count() { return live.size(); }
    public static List<Particle> live() { return live; }

    public static void clear() {
        pool.addAll(live);
        live.clear();
    }

    public static void tick() {
        var mc = MinecraftClient.getInstance();
        if (mc.world == null) { if (!live.isEmpty()) clear(); return; }
        if (mc.isPaused()) return;
        var r = ThreadLocalRandom.current();
        // swap-remove keeps this O(n) without iterator garbage
        for (int i = live.size() - 1; i >= 0; i--) {
            Particle p = live.get(i);
            if (++p.age >= p.life) {
                int last = live.size() - 1;
                live.set(i, live.get(last));
                live.remove(last);
                pool.push(p);
                continue;
            }
            p.px = p.x; p.py = p.y; p.pz = p.z;
            p.rot += p.spin;
            if (p.orbitRadius > 0) {
                p.orbitAngle += p.orbitSpeed;
                p.x = p.orbitX + Math.cos(p.orbitAngle) * p.orbitRadius;
                p.z = p.orbitZ + Math.sin(p.orbitAngle) * p.orbitRadius;
                p.y += p.vy;
                continue;
            }
            if (p.wander > 0) {
                p.vx += (r.nextDouble() - 0.5) * p.wander;
                p.vy += (r.nextDouble() - 0.5) * p.wander;
                p.vz += (r.nextDouble() - 0.5) * p.wander;
            }
            p.vy -= p.gravity;
            p.vx *= p.drag; p.vy *= p.drag; p.vz *= p.drag;
            double nx = p.x + p.vx, ny = p.y + p.vy, nz = p.z + p.vz;
            if (p.collide) {
                tmp.set(nx, ny, nz);
                var st = mc.world.getBlockState(tmp);
                if (!st.getCollisionShape(mc.world, tmp).isEmpty()) {
                    // settle on top of the block (or bounce a little off walls)
                    if (p.vy < 0 && Math.floor(p.y) != Math.floor(ny)) { ny = Math.floor(p.y) + 0.01; p.vy = -p.vy * p.bounce; p.vx *= 0.85; p.vz *= 0.85; }
                    else { nx = p.x; nz = p.z; p.vx *= -0.3; p.vz *= -0.3; }
                    p.vx *= 0.6; p.vz *= 0.6;
                }
            }
            p.x = nx; p.y = ny; p.z = nz;
        }
    }
}
