package dev.nyx.mixin;

import dev.nyx.Nyx;
import dev.nyx.gui.Theme;
import dev.nyx.gui.menu.NyxBackground;
import dev.nyx.module.client.MainMenu;
import dev.nyx.util.ColorUtil;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.gui.DrawContext;
import net.minecraft.client.gui.screen.SplashOverlay;
import net.minecraft.resource.ResourceReload;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/**
 * Nyx loading screen: drawn on top of the vanilla splash (startup + resource reloads).
 * The reload progress is read by field type, so renamed fields don't matter.
 */
@Mixin(SplashOverlay.class)
public abstract class SplashOverlayMixin {
    @Unique private float nyx$shown;
    @Unique private long nyx$doneAt;
    @Unique private ResourceReload nyx$reload;

    @Inject(method = "render", at = @At("TAIL"), require = 0)
    private void nyx$render(DrawContext ctx, int mouseX, int mouseY, float delta, CallbackInfo ci) {
        if (Nyx.modules() == null) return;
        MainMenu mm = Nyx.modules().get(MainMenu.class);
        if (mm == null || !mm.isEnabled() || !mm.loadingScreen.isOn()) return;

        float progress = nyx$progress();
        nyx$shown += (progress - nyx$shown) * 0.12f;
        if (progress >= 0.999f && nyx$doneAt == 0) nyx$doneAt = System.currentTimeMillis();
        int alpha = 255;
        if (nyx$doneAt != 0) alpha = (int) Math.max(0, 255 - (System.currentTimeMillis() - nyx$doneAt - 250) * 255 / 450.0);
        if (alpha <= 0) return;

        int w = ctx.getScaledWindowWidth(), h = ctx.getScaledWindowHeight();
        NyxBackground.render(ctx, w, h, alpha);
        NyxBackground.logo(ctx, "NYX", w / 2, h / 2 - 50, 5f, alpha);

        var font = MinecraftClient.getInstance().textRenderer;
        int bw = Math.min(220, w - 40), bx = (w - bw) / 2, by = h / 2 + 12;
        ctx.fill(bx, by, bx + bw, by + 3, ColorUtil.withAlpha(0xFF2A2A33, alpha));
        int end = bx + Math.round(bw * Math.min(1, nyx$shown));
        ctx.fillGradient(bx, by, end, by + 3, ColorUtil.withAlpha(Theme.accent(), alpha), ColorUtil.withAlpha(Theme.accent(200), alpha));
        String pct = Math.round(Math.min(1, nyx$shown) * 100) + "%";
        String label = nyx$doneAt != 0 ? "Ready" : "Loading resources";
        ctx.drawText(font, label, bx, by + 8, ColorUtil.withAlpha(Theme.TEXT_DIM, alpha), false);
        ctx.drawText(font, pct, bx + bw - font.getWidth(pct), by + 8, ColorUtil.withAlpha(Theme.TEXT, alpha), false);
    }

    @Unique
    private float nyx$progress() {
        try {
            if (nyx$reload == null) {
                for (Class<?> c = getClass(); c != null && nyx$reload == null; c = c.getSuperclass())
                    for (var f : c.getDeclaredFields())
                        if (ResourceReload.class.isAssignableFrom(f.getType())) {
                            f.setAccessible(true);
                            nyx$reload = (ResourceReload) f.get(this);
                            break;
                        }
            }
            return nyx$reload == null ? 0.5f : nyx$reload.getProgress();
        } catch (Throwable t) {
            return 0.5f;
        }
    }
}
