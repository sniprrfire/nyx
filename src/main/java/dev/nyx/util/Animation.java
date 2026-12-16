package dev.nyx.util;

/** Frame-rate independent exponential smoothing. */
public class Animation {
    private float value;
    private float target;

    public Animation(float initial) { value = target = initial; }

    public void setTarget(float t) { target = t; }

    /** @param speed higher = faster, ~10-20 feels snappy. */
    public float update(float deltaSeconds, float speed) {
        float k = 1f - (float) Math.exp(-speed * deltaSeconds);
        value += (target - value) * k;
        if (Math.abs(target - value) < 0.001f) value = target;
        return value;
    }

    public float get() { return value; }
    public void snap(float v) { value = target = v; }
}
