package dev.nyx.module.client;

import dev.nyx.Nyx;
import dev.nyx.module.Category;
import dev.nyx.module.Module;
import dev.nyx.util.ChatUtil;

/** One key to turn every module off (bind it in the GUI). */
public class Panic extends Module {
    public Panic() {
        super("Panic", "Turns off all modules at once", Category.CLIENT);
    }

    @Override
    protected void onEnable() {
        int n = 0;
        for (Module m : Nyx.modules().all()) {
            if (m == this || !m.isEnabled() || m instanceof HudModule) continue;
            m.setEnabled(false);
            n++;
        }
        setEnabled(false);
        if (inGame()) ChatUtil.info("Turned off " + n + " modules");
    }
}
