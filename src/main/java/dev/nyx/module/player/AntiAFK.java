package dev.nyx.module.player;

import dev.nyx.module.Category;
import dev.nyx.module.Module;
import dev.nyx.setting.BooleanSetting;
import dev.nyx.setting.NumberSetting;
import net.minecraft.util.Hand;

import java.util.concurrent.ThreadLocalRandom;

/** Small random actions on a timer so you don't get kicked for being AFK. */
public class AntiAFK extends Module {
    private final NumberSetting interval = add(new NumberSetting("Interval", "Seconds between actions", 15, 2, 120, 1));
    private final BooleanSetting jump = add(new BooleanSetting("Jump", "", true));
    private final BooleanSetting swing = add(new BooleanSetting("Swing", "Swing your arm", true));
    private final BooleanSetting rotate = add(new BooleanSetting("Rotate", "Turn a little", true));
    private final BooleanSetting sneak = add(new BooleanSetting("Sneak", "Quick sneak tap", false));

    private int timer, sneakTicks;

    public AntiAFK() {
        super("AntiAFK", "Keeps you from being kicked for AFK", Category.PLAYER);
    }

    @Override protected void onEnable() { timer = 0; }

    @Override
    public void onTick() {
        var p = mc.player;
        if (sneakTicks > 0 && --sneakTicks == 0) mc.options.sneakKey.setPressed(false);
        if (timer-- > 0) return;
        var r = ThreadLocalRandom.current();
        timer = interval.getInt() * 20 + r.nextInt(40);
        if (jump.isOn() && p.isOnGround()) p.jump();
        if (swing.isOn()) p.swingHand(Hand.MAIN_HAND);
        if (rotate.isOn()) p.setYaw(p.getYaw() + (float) r.nextDouble(-35, 35));
        if (sneak.isOn()) { mc.options.sneakKey.setPressed(true); sneakTicks = 3; }
    }

    @Override protected void onDisable() { if (sneakTicks > 0) { mc.options.sneakKey.setPressed(false); sneakTicks = 0; } }
}
