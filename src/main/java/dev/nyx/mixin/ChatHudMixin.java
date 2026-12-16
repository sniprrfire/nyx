package dev.nyx.mixin;

import dev.nyx.Nyx;
import dev.nyx.module.player.ChatTimestamps;
import net.minecraft.client.gui.hud.ChatHud;
import net.minecraft.text.Text;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.ModifyVariable;

@Mixin(ChatHud.class)
public abstract class ChatHudMixin {
    /** Every chat line ends up in the 3-argument addMessage. require = 0: fail-safe. */
    @ModifyVariable(method = "addMessage(Lnet/minecraft/text/Text;Lnet/minecraft/network/message/MessageSignatureData;Lnet/minecraft/client/gui/hud/MessageIndicator;)V",
            at = @At("HEAD"), argsOnly = true, ordinal = 0, require = 0)
    private Text nyx$timestamp(Text message) {
        if (Nyx.modules() != null) {
            var cb = Nyx.modules().get(dev.nyx.module.render.ChatBubbles.class);
            if (cb != null && cb.isEnabled()) cb.onChat(message.getString());
        }
        if (Nyx.modules() == null) return message;
        ChatTimestamps ct = Nyx.modules().get(ChatTimestamps.class);
        return ct != null && ct.isEnabled() ? ct.stamp(message) : message;
    }
}
