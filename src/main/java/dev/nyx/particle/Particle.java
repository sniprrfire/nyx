package dev.nyx.particle;

/** One simulated particle. Plain mutable fields: the engine owns and recycles these. */
public final class Particle {
    public double x, y, z, px, py, pz;
    public double vx, vy, vz;
    public double gravity, drag = 0.98;
    public int age, life = 20;
    public float size = 0.12f;          // in blocks
    public float rot, spin;             // degrees, degrees per tick
    public Shape shape = Shape.DOT;
    public int colorStart = 0xFFFFFFFF, colorEnd = 0xFFFFFFFF;
    public boolean rainbow;
    public float hueOffset;
    public boolean glow = true;
    public boolean collide;
    public float bounce = 0.25f;        // vertical energy kept when landing (0 = stick, 0.8 = bouncy)
    public boolean shrink = true;       // shrink towards the end of its life
    public boolean fadeIn;              // fade in at the start (ambient particles)
    public boolean twinkle;             // pulsing alpha (stars, fireflies)
    public float wander;                // random drift strength per tick (fireflies)
    public double orbitX, orbitZ, orbitRadius, orbitSpeed; // orbit mode when orbitRadius > 0
    public double orbitAngle;

    /** 0..1 progress through its life. */
    public float progress(float td) { return Math.min(1f, (age + td) / Math.max(1, life)); }
}
