package dev.nyx.module.combat;

import dev.nyx.module.Category;
import dev.nyx.module.Module;
import dev.nyx.setting.BooleanSetting;
import dev.nyx.setting.NumberSetting;
import net.minecraft.entity.Entity;
import net.minecraft.entity.LivingEntity;
import net.minecraft.entity.mob.Monster;
import net.minecraft.entity.passive.AnimalEntity;
import net.minecraft.entity.player.PlayerEntity;
import net.minecraft.util.Hand;
import net.minecraft.util.hit.EntityHitResult;

import java.util.concurrent.ThreadLocalRandom;

/** Attacks whatever entity is under the crosshair once the attack cooldown is charged. */
public class TriggerBot extends Module {
    private final NumberSetting cooldown = add(new NumberSetting("Cooldown", "Min. attack charge (1.0 = full)", 0.95, 0.1, 1.0, 0.01));
    private final NumberSetting minDelay = add(new NumberSetting("Min Delay", "Extra random delay in ticks (min)", 0, 0, 10, 1));
    private final NumberSetting maxDelay = add(new NumberSetting("Max Delay", "Extra random delay in ticks (max)", 2, 0, 10, 1));
    private final BooleanSetting players = add(new BooleanSetting("Players", "Target players", true));
    private final BooleanSetting hostiles = add(new BooleanSetting("Hostiles", "Target monsters", true));
    private final BooleanSetting passives = add(new BooleanSetting("Passives", "Target animals", false));
    private final BooleanSetting onlyWeapon = add(new BooleanSetting("Only Weapon", "Only with sword/axe/mace in hand", false));

    private int wait;

    public TriggerBot() {
        super("TriggerBot", "Attacks the entity you are looking at", Category.COMBAT);
    }

    @Override
    public void onTick() {
        if (mc.currentScreen != null || mc.player.isUsingItem()) return;
        if (!(mc.crosshairTarget instanceof EntityHitResult hit)) { wait = 0; return; }

        Entity e = hit.getEntity();
        if (!(e instanceof LivingEntity living) || !living.isAlive() || !isTarget(e)) return;
        if (onlyWeapon.isOn() && !holdingWeapon()) return;
        if (mc.player.getAttackCooldownProgress(0.5f) < cooldown.getFloat()) return;

        if (wait > 0) { wait--; return; }

        mc.interactionManager.attackEntity(mc.player, e);
        mc.player.swingHand(Hand.MAIN_HAND);

        int lo = minDelay.getInt(), hi = Math.max(lo, maxDelay.getInt());
        wait = lo == hi ? lo : ThreadLocalRandom.current().nextInt(lo, hi + 1);
    }

    private boolean isTarget(Entity e) {
        if (e instanceof PlayerEntity p) return players.isOn() && !p.isSpectator() && !dev.nyx.util.Friends.is(p) && !dev.nyx.module.combat.AntiBot.isBot(p);
        if (e instanceof Monster) return hostiles.isOn();
        if (e instanceof AnimalEntity) return passives.isOn();
        return false;
    }

    private boolean holdingWeapon() {
        String id = net.minecraft.registry.Registries.ITEM.getId(mc.player.getMainHandStack().getItem()).getPath();
        return id.endsWith("_sword") || id.endsWith("_axe") || id.equals("mace") || id.equals("trident");
    }
}
