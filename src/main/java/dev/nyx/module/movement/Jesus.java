package dev.nyx.module.movement;

import dev.nyx.module.Category;
import dev.nyx.module.Module;
import dev.nyx.setting.BooleanSetting;
import dev.nyx.setting.ModeSetting;

/** Stay on top of water/lava instead of sinking. Hold Shift to dive. */
public class Jesus extends Module {
    private final ModeSetting mode = add(new ModeSetting("Mode", "Float = bob at the surface, Solid = walk on it", "Solid", "Solid", "Float"));
    private final BooleanSetting lava = add(new BooleanSetting("Lava", "Also on lava", true));

    public Jesus() {
        super("Jesus", "Walk on water", Category.MOVEMENT);
    }

    @Override
    public String getSuffix() { return mode.get(); }

    @Override
    public void onTick() {
        var p = mc.player;
        if (p.isSneaking() || p.getAbilities().flying || p.isGliding()) return;
        boolean inFluid = p.isTouchingWater() || (lava.isOn() && p.isInLava());
        var v = p.getVelocity();

        if (inFluid) {
            // push back up to the surface
            p.setVelocity(v.x, mode.is("Float") ? 0.11 : 0.2, v.z);
            return;
        }
        if (!mode.is("Solid")) return;
        // standing right above liquid: hold height so we "walk" on the surface
        var below = mc.world.getFluidState(p.getBlockPos().down());
        boolean liquidBelow = !below.isEmpty() && (lava.isOn() || !below.isIn(net.minecraft.registry.tag.FluidTags.LAVA));
        double frac = p.getY() - Math.floor(p.getY());
        if (liquidBelow && v.y < 0 && frac < 0.2 && mc.world.getFluidState(p.getBlockPos()).isEmpty()) {
            p.setVelocity(v.x, 0, v.z);
            p.setOnGround(true);
            p.fallDistance = 0;
        }
    }
}
