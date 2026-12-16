package dev.nyx.module.render;

import dev.nyx.module.Category;
import dev.nyx.module.Module;
import dev.nyx.setting.BooleanSetting;

/** Hides distracting overlays (see NoRenderMixins). */
public class NoRender extends Module {
    public final BooleanSetting fire = add(new BooleanSetting("Fire Overlay", "No flames over your screen when burning", true));
    public final BooleanSetting hurtCam = add(new BooleanSetting("Hurt Cam", "No camera shake when you take damage", true));
    public final BooleanSetting vignette = add(new BooleanSetting("Vignette", "No dark screen edges", false));
    public final BooleanSetting portal = add(new BooleanSetting("Portal Overlay", "No purple swirl in nether portals", true));

    public NoRender() {
        super("NoRender", "Hides fire, hurt cam and other overlays", Category.RENDER);
    }

    public static boolean on(java.util.function.Function<NoRender, BooleanSetting> which) {
        if (dev.nyx.Nyx.modules() == null) return false;
        NoRender n = dev.nyx.Nyx.modules().get(NoRender.class);
        return n != null && n.isEnabled() && which.apply(n).isOn();
    }
}
