package dev.nyx.module.combat;

import dev.nyx.module.Category;
import dev.nyx.module.Module;
import dev.nyx.setting.BooleanSetting;
import dev.nyx.setting.NumberSetting;
import net.minecraft.util.Hand;
import net.minecraft.util.hit.EntityHitResult;

import java.util.concurrent.ThreadLocalRandom;

/** Repeats left clicks on entities while the attack key is held. */
public class AutoClicker extends Module {
    private final NumberSetting minCps = add(new NumberSetting("Min CPS", "", 8, 1, 20, 1));
    private final NumberSetting maxCps = add(new NumberSetting("Max CPS", "", 12, 1, 20, 1));
    private final BooleanSetting respectCooldown = add(new BooleanSetting("Cooldown", "Wait for full attack charge (1.9+ combat)", false));

    private double budget; // fractional clicks carried between ticks

    public AutoClicker() {
        super("AutoClicker", "Clicks for you while holding attack", Category.COMBAT);
    }

    @Override
    public void onTick() {
        if (mc.currentScreen != null || !mc.options.attackKey.isPressed()) { budget = 0; return; }
        if (!(mc.crosshairTarget instanceof EntityHitResult hit)) return;
        if (respectCooldown.isOn() && mc.player.getAttackCooldownProgress(0.5f) < 1f) return;

        int lo = minCps.getInt(), hi = Math.max(lo, maxCps.getInt());
        double cps = lo == hi ? lo : ThreadLocalRandom.current().nextDouble(lo, hi);
        budget += cps / 20.0;
        while (budget >= 1) {
            mc.interactionManager.attackEntity(mc.player, hit.getEntity());
            mc.player.swingHand(Hand.MAIN_HAND);
            budget--;
            if (respectCooldown.isOn()) { budget = 0; break; }
        }
    }
}
