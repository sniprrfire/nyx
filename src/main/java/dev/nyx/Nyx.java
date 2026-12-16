package dev.nyx;

import dev.nyx.config.ConfigManager;
import dev.nyx.gui.HudRenderer;
import dev.nyx.module.ModuleManager;
import dev.nyx.util.KeyHandler;
import net.fabricmc.api.ClientModInitializer;
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientLifecycleEvents;
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientTickEvents;
import net.fabricmc.fabric.api.client.rendering.v1.hud.HudElementRegistry;
import net.fabricmc.fabric.api.client.rendering.v1.hud.VanillaHudElements;
import net.minecraft.util.Identifier;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

public class Nyx implements ClientModInitializer {
    public static final String NAME = "Nyx";
    public static final String VERSION = "1.21.0";
    public static final Logger LOGGER = LoggerFactory.getLogger(NAME);

    private static ModuleManager modules;
    private static ConfigManager config;
    private static boolean ready;

    /** True once modules and config are loaded (no toasts for the config's own toggles). */
    public static boolean ready() { return ready; }

    @Override
    public void onInitializeClient() {
        long start = System.currentTimeMillis();

        dev.nyx.license.License.init(); // before the config, so a locked client loads nothing
        dev.nyx.guard.ServerGuard.load();
        modules = new ModuleManager();
        modules.init();
        config = new ConfigManager();
        config.load();
        dev.nyx.util.Commands.register();
        if (!dev.nyx.license.License.valid())
            for (var m : modules.all()) if (m.isEnabled()) m.setEnabled(false); // default-on modules too
        ready = true;

        ClientTickEvents.END_CLIENT_TICK.register(mc -> {
            // license: lock screen instead of the title screen, and switch everything off when a key runs out
            if (!dev.nyx.license.License.valid()) {
                if (!dev.nyx.license.LicenseScreen.skipped && (mc.currentScreen instanceof net.minecraft.client.gui.screen.TitleScreen
                        || mc.currentScreen instanceof dev.nyx.gui.menu.NyxMainMenu))
                    mc.setScreen(new dev.nyx.license.LicenseScreen());
            } else if (dev.nyx.license.License.tickExpired()) {
                for (var m : modules.all()) if (m.isEnabled()) m.setEnabled(false);
                if (mc.player != null) dev.nyx.util.ChatUtil.info("\u00a7cYour Nyx key expired. All modules were turned off.");
                if (mc.currentScreen instanceof dev.nyx.gui.ClickGui) mc.setScreen(null);
            }
            modules.get(dev.nyx.module.client.MainMenu.class).checkScreen(); // also runs on the title screen
            KeyHandler.tick(mc);
            dev.nyx.gui.hud.HudEditor.tick(mc);
            dev.nyx.gui.ConfigScreen.tick(mc);
            if (dev.nyx.license.License.valid()) dev.nyx.guard.ServerGuard.tick();
            dev.nyx.particle.NyxParticles.tick();
            modules.onClientTick();
            modules.onTick(mc);
        });

        HudElementRegistry.attachElementBefore(VanillaHudElements.CHAT,
                Identifier.of("nyx", "world_overlay"), HudRenderer::renderWorld);
        HudElementRegistry.attachElementAfter(VanillaHudElements.CHAT,
                Identifier.of("nyx", "hud"), HudRenderer::render);

        ClientLifecycleEvents.CLIENT_STOPPING.register(mc -> {
            // never leave the zoomed FOV in options.txt (and don't save Zoom as "on")
            var zoom = modules.get(dev.nyx.module.render.Zoom.class);
            if (zoom.isEnabled()) zoom.setEnabled(false);
            config.save();
        });

        LOGGER.info("{} {} loaded {} modules in {} ms", NAME, VERSION, modules.all().size(),
                System.currentTimeMillis() - start);
    }

    /** After a key is accepted: default modules back on, then the saved setup on top. */
    public static void onLicensed() {
        dev.nyx.gui.Toasts.muted = true;
        try {
            for (var m : modules.all()) if (m.isDefaultOn()) m.setEnabled(true);
            config.load();
        } finally { dev.nyx.gui.Toasts.muted = false; }
    }

    public static ModuleManager modules() { return modules; }
    public static ConfigManager config() { return config; }
}
