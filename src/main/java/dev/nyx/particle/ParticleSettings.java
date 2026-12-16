package dev.nyx.particle;

import dev.nyx.gui.Theme;
import dev.nyx.module.Module;
import dev.nyx.setting.BooleanSetting;
import dev.nyx.setting.ColorSetting;
import dev.nyx.setting.ModeSetting;
import dev.nyx.setting.NumberSetting;

import java.util.concurrent.ThreadLocalRandom;

/**
 * The shared "look" settings every particle module gets: shape, color mode (Custom / Gradient / Theme / Rainbow),
 * two colors, size, lifetime and glow. Call {@link #apply} on a new particle to stamp the look onto it.
 */
public final class ParticleSettings {
    public final ModeSetting shape;
    public final ModeSetting colorMode;
    public final ColorSetting color;
    public final ColorSetting color2;
    public final NumberSetting size;
    public final NumberSetting lifetime;
    public final BooleanSetting glow;

    public ParticleSettings(Module m, String defaultShape, int defaultColor, int defaultColor2, double defaultSize, int defaultLife) {
        shape = m.addSetting(new ModeSetting("Shape", "Particle shape", defaultShape, Shape.names()));
        colorMode = m.addSetting(new ModeSetting("Color Mode", "Custom = one color, Gradient = color → color 2 over its life",
                "Custom", "Custom", "Gradient", "Theme", "Rainbow"));
        color = m.addSetting(new ColorSetting("Particle Color", "", defaultColor))
                .visibleWhen(() -> colorMode.is("Custom") || colorMode.is("Gradient"));
        color2 = m.addSetting(new ColorSetting("Particle Color 2", "End color for Gradient", defaultColor2))
                .visibleWhen(() -> colorMode.is("Gradient"));
        size = m.addSetting(new NumberSetting("Particle Size", "", defaultSize, 0.5, 3.0, 0.05));
        lifetime = m.addSetting(new NumberSetting("Lifetime", "Ticks each particle lives", defaultLife, 5, 200, 1));
        glow = m.addSetting(new BooleanSetting("Glow", "Soft halo around each particle", true));
    }

    public Shape shape() { return Shape.of(shape.get()); }

    /** Stamps shape, colors, size, life and glow onto p. baseSize is in blocks at Particle Size 1.0. */
    public Particle apply(Particle p, float baseSize) {
        var r = ThreadLocalRandom.current();
        p.shape = shape();
        p.size = (float) (baseSize * size.get() * (0.75 + r.nextDouble() * 0.5));
        p.life = (int) Math.max(2, lifetime.get() * (0.8 + r.nextDouble() * 0.4));
        p.glow = glow.isOn();
        p.rainbow = colorMode.is("Rainbow");
        p.hueOffset = r.nextFloat() * 0.15f;
        switch (colorMode.get()) {
            case "Gradient" -> { p.colorStart = color.get(); p.colorEnd = color2.get(); }
            case "Theme" -> { p.colorStart = Theme.accent(); p.colorEnd = Theme.accent(80); }
            default -> { p.colorStart = color.get(); p.colorEnd = color.get(); }
        }
        if (p.shape == Shape.HEART || p.shape == Shape.MOON) { p.rot = 0; p.spin = 0; }
        else { p.rot = r.nextFloat() * 360f; p.spin = (r.nextFloat() - 0.5f) * 20f; }
        return p;
    }
}
