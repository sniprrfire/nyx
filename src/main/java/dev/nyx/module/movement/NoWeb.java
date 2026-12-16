package dev.nyx.module.movement;

import dev.nyx.module.Category;
import dev.nyx.module.Module;
import dev.nyx.setting.BooleanSetting;
import net.minecraft.block.BlockState;
import net.minecraft.block.Blocks;

/** Removes the slowdown from cobwebs (and optionally sweet berry bushes / powder snow). Hooked in EntityMixin. */
public class NoWeb extends Module {
    private final BooleanSetting berries = add(new BooleanSetting("Berry Bushes", "", true));
    private final BooleanSetting powderSnow = add(new BooleanSetting("Powder Snow", "", false));

    public NoWeb() {
        super("NoWeb", "No cobweb slowdown", Category.MOVEMENT);
    }

    public boolean ignores(BlockState state) {
        return state.isOf(Blocks.COBWEB) || (berries.isOn() && state.isOf(Blocks.SWEET_BERRY_BUSH))
                || (powderSnow.isOn() && state.isOf(Blocks.POWDER_SNOW));
    }
}
