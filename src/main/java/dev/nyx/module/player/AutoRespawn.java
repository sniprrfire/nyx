package dev.nyx.module.player;

import dev.nyx.module.Category;
import dev.nyx.module.Module;
import net.minecraft.client.gui.screen.DeathScreen;

public class AutoRespawn extends Module {
    public AutoRespawn() {
        super("AutoRespawn", "Respawns instantly after death", Category.PLAYER);
    }

    @Override
    public void onTick() {
        if (mc.currentScreen instanceof DeathScreen && mc.player.isDead()) {
            mc.player.requestRespawn();
            mc.setScreen(null);
        }
    }
}
