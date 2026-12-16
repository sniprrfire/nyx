package dev.nyx.module.player;

import dev.nyx.mixin.MinecraftClientAccessor;
import dev.nyx.module.Category;
import dev.nyx.module.Module;
import dev.nyx.setting.BooleanSetting;
import dev.nyx.setting.NumberSetting;
import net.minecraft.item.BlockItem;

/** Lowers the right-click delay (vanilla: 4 ticks). */
public class FastPlace extends Module {
    private final NumberSetting delay = add(new NumberSetting("Delay", "Ticks between uses", 0, 0, 3, 1));
    private final BooleanSetting blocksOnly = add(new BooleanSetting("Blocks Only", "Only when holding blocks", true));

    public FastPlace() {
        super("FastPlace", "Place blocks faster", Category.PLAYER);
    }

    @Override
    public void onTick() {
        if (blocksOnly.isOn() && !(mc.player.getMainHandStack().getItem() instanceof BlockItem)) return;
        MinecraftClientAccessor acc = (MinecraftClientAccessor) mc;
        if (acc.nyx$getItemUseCooldown() > delay.getInt()) acc.nyx$setItemUseCooldown(delay.getInt());
    }
}
