package dev.nyx.mixin;

import net.minecraft.client.network.ClientPlayerInteractionManager;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.gen.Accessor;

@Mixin(ClientPlayerInteractionManager.class)
public interface ClientPlayerInteractionManagerAccessor {
    @Accessor("blockBreakingCooldown")
    int nyx$getBlockBreakingCooldown();

    @Accessor("blockBreakingCooldown")
    void nyx$setBlockBreakingCooldown(int value);
}
