package dev.nyx.module.render;

import dev.nyx.cosmetics.CapeTextures;
import dev.nyx.module.Category;
import dev.nyx.module.Module;
import dev.nyx.setting.BooleanSetting;
import dev.nyx.setting.ModeSetting;
import net.minecraft.util.Identifier;

/** Nyx cape on your player (only you can see it). Uses the normal cape renderer, so it moves like a real cape. */
public class Cape extends Module {
    private final ModeSetting style = add(new ModeSetting("Style", "Cape design",
            "Nyx", "Nyx", "Galaxy", "Accent", "Sunset", "Ocean", "Flame", "Rainbow", "Mono"));
    private final BooleanSetting animated = add(new BooleanSetting("Animated", "Twinkling stars, moving waves/flames, shifting rainbow", true));
    private final BooleanSetting elytra = add(new BooleanSetting("Elytra Texture", "Use the design on your elytra too", true));
    private final BooleanSetting fake = add(new BooleanSetting("On FakePlayer", "Also give the FakePlayer your cape", true));

    public Cape() {
        super("Cape", "Custom Nyx capes (client-side)", Category.RENDER);
        enabledByDefault();
    }

    @Override public String getSuffix() { return style.get(); }

    public Identifier texture() {
        boolean live = animated.isOn() || style.is("Accent"); // Accent follows the GUI theme color
        return CapeTextures.get(style.get(), live);
    }
    public boolean elytra() { return elytra.isOn(); }
    public boolean onFakePlayer() { return fake.isOn(); }
}
