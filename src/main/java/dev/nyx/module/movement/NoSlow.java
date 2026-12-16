package dev.nyx.module.movement;

import dev.nyx.module.Category;
import dev.nyx.module.Module;

/** Full movement speed while eating, drinking, blocking or drawing a bow (via ClientPlayerEntityMixin). */
public class NoSlow extends Module {
    public NoSlow() {
        super("NoSlow", "No slowdown when using items", Category.MOVEMENT);
    }
}
