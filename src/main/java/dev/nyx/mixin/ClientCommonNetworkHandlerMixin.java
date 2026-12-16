package dev.nyx.mixin;

import dev.nyx.util.PacketHooks;
import net.minecraft.client.network.ClientCommonNetworkHandler;
import net.minecraft.network.packet.Packet;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/** Every play packet the client sends goes through sendPacket (Blink, XCarry). */
@Mixin(ClientCommonNetworkHandler.class)
public abstract class ClientCommonNetworkHandlerMixin {
    @Inject(method = "sendPacket", at = @At("HEAD"), cancellable = true, require = 0)
    private void nyx$send(Packet<?> packet, CallbackInfo ci) {
        if (PacketHooks.onSend(packet)) ci.cancel();
    }
}
