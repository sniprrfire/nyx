package dev.nyx.util;

/** Allocation-free color helpers (no java.awt, which can misbehave on some launchers). */
public final class ColorUtil {
    private ColorUtil() {}

    public static int hsb(float h, float s, float b, int alpha) {
        h = (h % 1f + 1f) % 1f;
        float r, g, bl;
        float c = b * s;
        float x = c * (1 - Math.abs((h * 6f) % 2f - 1));
        float m = b - c;
        int sector = (int) (h * 6f);
        switch (sector) {
            case 0 -> { r = c; g = x; bl = 0; }
            case 1 -> { r = x; g = c; bl = 0; }
            case 2 -> { r = 0; g = c; bl = x; }
            case 3 -> { r = 0; g = x; bl = c; }
            case 4 -> { r = x; g = 0; bl = c; }
            default -> { r = c; g = 0; bl = x; }
        }
        return (alpha & 0xFF) << 24
                | ((int) ((r + m) * 255) & 0xFF) << 16
                | ((int) ((g + m) * 255) & 0xFF) << 8
                | ((int) ((bl + m) * 255) & 0xFF);
    }

    public static float hue(int argb) {
        float r = ((argb >> 16) & 0xFF) / 255f, g = ((argb >> 8) & 0xFF) / 255f, b = (argb & 0xFF) / 255f;
        float max = Math.max(r, Math.max(g, b)), min = Math.min(r, Math.min(g, b));
        float d = max - min;
        if (d == 0) return 0;
        float h;
        if (max == r) h = ((g - b) / d) % 6f;
        else if (max == g) h = (b - r) / d + 2f;
        else h = (r - g) / d + 4f;
        h /= 6f;
        return h < 0 ? h + 1 : h;
    }

    public static int withAlpha(int argb, int alpha) {
        return (alpha & 0xFF) << 24 | (argb & 0xFFFFFF);
    }

    /** Linear blend between two ARGB colors. */
    public static int blend(int a, int b, float t) {
        t = Math.max(0, Math.min(1, t));
        int aa = (a >>> 24), ar = (a >> 16) & 0xFF, ag = (a >> 8) & 0xFF, ab = a & 0xFF;
        int ba = (b >>> 24), br = (b >> 16) & 0xFF, bg = (b >> 8) & 0xFF, bb = b & 0xFF;
        return (int) (aa + (ba - aa) * t) << 24
                | (int) (ar + (br - ar) * t) << 16
                | (int) (ag + (bg - ag) * t) << 8
                | (int) (ab + (bb - ab) * t);
    }
}
