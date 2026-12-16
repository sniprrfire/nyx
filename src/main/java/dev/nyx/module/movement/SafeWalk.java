package dev.nyx.module.movement;

import dev.nyx.module.Category;
import dev.nyx.module.Module;

/** Stops you from walking off edges (works via PlayerEntityMixin). */
public class SafeWalk extends Module {
    public SafeWalk() {
        super("SafeWalk", "Prevents falling off edges", Category.MOVEMENT);
    }
}
