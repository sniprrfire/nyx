package dev.nyx.mixin;

import dev.nyx.Nyx;
import dev.nyx.gui.menu.NyxBackground;
import dev.nyx.module.client.MainMenu;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.gui.DrawContext;
import net.minecraft.client.gui.screen.Screen;
import net.minecraft.client.gui.screen.world.LevelLoadingScreen;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/**
 * Menu Backgrounds: every menu shown outside a world (world list, server list, options, connecting,
 * disconnected...) plus the world loading screen gets the animated Nyx background instead of the panorama/dirt.
 */
@Mixin(Screen.class)
public abstract class ScreenMixin {
    @Inject(method = "renderBackground", at = @At("HEAD"), cancellable = true, require = 0)
    private void nyx$background(DrawContext ctx, int mouseX, int mouseY, float delta, CallbackInfo ci) {
        if (Nyx.modules() == null) return;
        MainMenu mm = Nyx.modules().get(MainMenu.class);
        if (mm == null || !mm.isEnabled() || !mm.menuBackgrounds.isOn()) return;
        MinecraftClient mc = MinecraftClient.getInstance();
        Object self = this;
        if (mc.world != null && !(self instanceof LevelLoadingScreen)) return; // in-game menus keep the world behind them
        NyxBackground.render(ctx, ctx.getScaledWindowWidth(), ctx.getScaledWindowHeight());
        ci.cancel();
    }
}
