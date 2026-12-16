package dev.nyx.module.movement;

import dev.nyx.module.Category;
import dev.nyx.module.Module;
import dev.nyx.setting.NumberSetting;
import net.minecraft.entity.attribute.EntityAttributes;

/** Walk up full blocks without jumping (uses the step height attribute). */
public class Step extends Module {
    private final NumberSetting height = add(new NumberSetting("Height", "Blocks you can step up", 1.0, 0.6, 2.5, 0.1));

    private static final double VANILLA = 0.6;

    public Step() {
        super("Step", "Step up blocks instantly", Category.MOVEMENT);
    }

    @Override
    public String getSuffix() { return height.display(); }

    @Override
    public void onTick() {
        var attr = mc.player.getAttributeInstance(EntityAttributes.STEP_HEIGHT);
        double h = mc.player.isSneaking() ? VANILLA : height.get();
        if (attr != null && attr.getBaseValue() != h) attr.setBaseValue(h);
    }

    @Override
    protected void onDisable() {
        if (mc.player == null) return;
        var attr = mc.player.getAttributeInstance(EntityAttributes.STEP_HEIGHT);
        if (attr != null) attr.setBaseValue(VANILLA);
    }
}
