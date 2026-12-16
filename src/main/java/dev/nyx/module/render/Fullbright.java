package dev.nyx.module.render;

import dev.nyx.mixin.SimpleOptionAccessor;
import dev.nyx.module.Category;
import dev.nyx.module.Module;
import dev.nyx.setting.ModeSetting;
import dev.nyx.setting.NumberSetting;
import net.minecraft.entity.effect.StatusEffectInstance;
import net.minecraft.entity.effect.StatusEffects;

/**
 * Fullbright. "Gamma" pushes the vanilla Brightness option past its 100% limit (default 1500%),
 * so caves and nights look like day without the blue night-vision tint. "Night Vision" is the old way.
 * Your real brightness setting comes back when you turn it off.
 */
public class Fullbright extends Module {
    private final ModeSetting mode = add(new ModeSetting("Mode", "", "Gamma", "Gamma", "Night Vision"));
    private final NumberSetting brightness = add(new NumberSetting("Brightness %", "Vanilla Brightness slider value (100% = Bright)", 1500, 100, 1500, 50))
            .visibleWhen(() -> mode.is("Gamma"));

    private Double previous;
    private boolean gaveNightVision;

    public Fullbright() {
        super("Fullbright", "Brightness up to 1500% (or night vision)", Category.RENDER);
    }

    @Override
    public String getSuffix() { return mode.is("Gamma") ? brightness.getInt() + "%" : "NV"; }

    @Override
    protected void onEnable() {
        if (mc.options != null) previous = mc.options.getGamma().getValue();
    }

    @Override
    public void onTick() {
        if (previous == null && mc.options.getGamma().getValue() <= 1.0) previous = mc.options.getGamma().getValue();
        if (mode.is("Gamma")) {
            setGamma(brightness.get() / 100.0);
            if (gaveNightVision) removeNightVision();
        } else {
            if (previous != null && mc.options.getGamma().getValue() > 1.0) setGamma(previous);
            var effect = mc.player.getStatusEffect(StatusEffects.NIGHT_VISION);
            // keep above 200 ticks so the vanilla fade-out flicker never kicks in
            if (effect == null || effect.getDuration() < 400) {
                mc.player.addStatusEffect(new StatusEffectInstance(StatusEffects.NIGHT_VISION, 1000, 0, false, false, false));
                gaveNightVision = true;
            }
        }
    }

    private void setGamma(double value) {
        var opt = mc.options.getGamma();
        if (opt.getValue() == value) return;
        ((SimpleOptionAccessor) (Object) opt).nyx$setRawValue(value);
    }

    private void removeNightVision() {
        if (mc.player != null) mc.player.removeStatusEffect(StatusEffects.NIGHT_VISION);
        gaveNightVision = false;
    }

    @Override
    protected void onDisable() {
        if (mc.options != null) setGamma(previous != null && previous <= 1.0 ? previous : 0.5);
        if (gaveNightVision) removeNightVision();
    }
}
