package dev.nyx.module.world;

import dev.nyx.module.Category;
import dev.nyx.module.Module;
import dev.nyx.setting.BooleanSetting;
import net.minecraft.util.hit.BlockHitResult;
import net.minecraft.util.hit.HitResult;

/** Holds left click for you while you look at a block (AFK mining, cobble generators). */
public class AutoMine extends Module {
    private final BooleanSetting onlyBlocks = add(new BooleanSetting("Only Blocks", "Release while looking at air or entities", true));

    public AutoMine() {
        super("AutoMine", "Holds the attack key for you", Category.WORLD);
    }

    @Override
    public void onTick() {
        boolean block = mc.crosshairTarget instanceof BlockHitResult b && b.getType() == HitResult.Type.BLOCK;
        mc.options.attackKey.setPressed(mc.currentScreen == null && (block || !onlyBlocks.isOn()));
    }

    @Override protected void onDisable() { mc.options.attackKey.setPressed(false); }
}
