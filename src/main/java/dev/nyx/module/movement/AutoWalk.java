package dev.nyx.module.movement;

import dev.nyx.module.Category;
import dev.nyx.module.Module;

public class AutoWalk extends Module {
    public AutoWalk() {
        super("AutoWalk", "Walks forward automatically", Category.MOVEMENT);
    }

    @Override
    public void onTick() { mc.options.forwardKey.setPressed(true); }

    @Override
    protected void onDisable() { mc.options.forwardKey.setPressed(false); }
}
