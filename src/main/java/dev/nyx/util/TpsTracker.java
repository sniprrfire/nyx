package dev.nyx.util;

/** Estimates server TPS from the world-time packets the server sends once every 20 ticks. */
public final class TpsTracker {
    private static final float[] samples = new float[10];
    private static int count, index;
    private static long last;

    private TpsTracker() {}

    public static void onTimeUpdate() {
        long now = System.currentTimeMillis();
        if (last != 0) {
            float sec = (now - last) / 1000f;
            if (sec > 0.05f) {
                samples[index] = Math.max(0, Math.min(20f, 20f / sec));
                index = (index + 1) % samples.length;
                count = Math.min(count + 1, samples.length);
            }
        }
        last = now;
    }

    public static void reset() { count = 0; index = 0; last = 0; }

    /** @return average TPS, or -1 if unknown yet */
    public static float tps() {
        if (count == 0) return -1;
        float s = 0;
        for (int i = 0; i < count; i++) s += samples[i];
        return s / count;
    }
}
