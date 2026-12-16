package dev.nyx.cosmetics;

import dev.nyx.Nyx;
import dev.nyx.gui.Theme;
import dev.nyx.util.ColorUtil;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.texture.NativeImage;
import net.minecraft.client.texture.NativeImageBackedTexture;
import net.minecraft.util.Identifier;

/**
 * Generates Nyx cape textures in code (64x32, vanilla cape layout) and keeps them registered.
 * Layout: outer face x1..10 / y1..16 (seen from behind), inner face x12..21, edges around them.
 */
public final class CapeTextures {
    public static final Identifier ID = Identifier.of("nyx", "cape/current");
    private static NativeImageBackedTexture texture;
    private static NativeImage image;
    private static String lastStyle = "";
    private static long lastUpload;

    private CapeTextures() {}

    /** Draws/refreshes the texture for the style; animated styles update ~10x per second. */
    public static Identifier get(String style, boolean animated) {
        MinecraftClient mc = MinecraftClient.getInstance();
        try {
            if (texture == null) {
                image = new NativeImage(64, 32, true);
                texture = new NativeImageBackedTexture(() -> "nyx_cape", image);
                mc.getTextureManager().registerTexture(ID, texture);
            }
            long now = System.currentTimeMillis();
            if (!style.equals(lastStyle) || (animated && now - lastUpload > 100)) {
                paint(image, style, now / 1000.0);
                texture.upload();
                lastStyle = style;
                lastUpload = now;
            }
            return ID;
        } catch (Throwable t) {
            Nyx.LOGGER.warn("Nyx cape texture failed", t);
            return null;
        }
    }

    private static void paint(NativeImage img, String style, double t) {
        for (int y = 0; y < 32; y++) for (int x = 0; x < 64; x++) img.setColorArgb(x, y, 0);
        // the whole cape box (outer + inner + edges): x 0..21, y 0..16
        for (int y = 0; y < 17; y++)
            for (int x = 0; x < 22; x++) {
                boolean outer = x >= 1 && x <= 10 && y >= 1;
                // local coords on the outer face (0..9, 0..15); inner/edges reuse them mirrored
                int lx = outer ? x - 1 : (x >= 12 ? 21 - x : Math.min(9, Math.max(0, x - 1)));
                int ly = Math.max(0, y - 1);
                int c = pixel(style, lx, ly, t);
                if (!outer) c = ColorUtil.blend(c, 0xFF000000, 0.35f); // inner side / edges darker
                img.setColorArgb(x, y, c);
            }
        // elytra uses the same texture's area x 22..45, y 0..21: fill it with the design too
        for (int y = 0; y < 22; y++)
            for (int x = 22; x < 46; x++)
                img.setColorArgb(x, y, pixel(style, (x - 22) % 10, y % 16, t));
    }

    /** One pixel of the design on the 10x16 outer face. */
    private static int pixel(String style, int x, int y, double t) {
        float fy = y / 15f;
        switch (style) {
            case "Galaxy" -> {
                int base = ColorUtil.blend(0xFF0B0820, 0xFF2A1458, (float) noise(x, y, 3));
                if (star(x, y, 7) && twinkle(x, y, t)) return 0xFFFFFFFF;
                if (star(x, y, 13)) return 0xFF9FB4FF;
                return base;
            }
            case "Sunset" -> {
                int a = ColorUtil.blend(0xFFFFB347, 0xFFFF5E62, Math.min(1, fy * 1.6f));
                return ColorUtil.blend(a, 0xFF5B2A86, Math.max(0, fy * 1.6f - 0.6f));
            }
            case "Ocean" -> {
                double wave = Math.sin(x * 0.9 + y * 0.6 - t * 2) * 0.5 + 0.5;
                return ColorUtil.blend(0xFF0A3D62, 0xFF38ADA9, (float) (fy * 0.6 + wave * 0.4));
            }
            case "Flame" -> {
                double f = Math.sin(x * 1.3 + t * 6) * 0.15 + Math.sin(y * 0.8 - t * 4) * 0.1;
                return ColorUtil.blend(0xFFFFE066, 0xFFE63B2E, (float) Math.min(1, Math.max(0, 1 - fy + f)));
            }
            case "Mono" -> {
                boolean border = x == 0 || x == 9 || y == 0 || y == 15;
                if (border) return 0xFFFFFFFF;
                return logo(x, y) ? 0xFFFFFFFF : 0xFF111114;
            }
            case "Rainbow" -> {
                return ColorUtil.hsb((float) ((fy * 0.6 + t * 0.15) % 1.0), 0.7f, 1f, 255);
            }
            case "Accent" -> {
                int c = ColorUtil.blend(Theme.accent(), 0xFF0A0A0E, fy * 0.85f);
                return logo(x, y) ? 0xFFFFFFFF : c;
            }
            default -> { // "Nyx": night gradient, crescent moon, stars
                int c = ColorUtil.blend(0xFF231446, 0xFF07060D, fy);
                if (moon(x, y)) return 0xFFF3E9C6;
                if (star(x, y, 5) && y > 7 && twinkle(x, y, t)) return 0xFFFFFFFF;
                return c;
            }
        }
    }

    private static boolean moon(int x, int y) {
        // crescent: big circle minus shifted circle, centred near the top
        double d1 = Math.hypot(x - 4.5, y - 4.0), d2 = Math.hypot(x - 6.0, y - 3.2);
        return d1 < 3.2 && d2 > 2.6;
    }

    /** Small "N" logo in the middle of the cape. */
    private static boolean logo(int x, int y) {
        if (y < 5 || y > 10) return false;
        return x == 2 || x == 7 || (x - 2 == y - 5 && x >= 3 && x <= 6);
    }

    private static boolean star(int x, int y, int seed) { return ((x * 73 + y * 151 + seed * 31) % 17) == 0; }
    private static boolean twinkle(int x, int y, double t) { return Math.sin(t * 3 + x * 7 + y * 3) > -0.4; }
    private static double noise(int x, int y, int seed) {
        double v = Math.sin(x * 12.9898 + y * 78.233 + seed) * 43758.5453;
        return v - Math.floor(v);
    }
}
