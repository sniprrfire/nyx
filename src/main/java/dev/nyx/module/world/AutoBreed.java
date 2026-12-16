package dev.nyx.module.world;

import dev.nyx.module.Category;
import dev.nyx.module.Module;
import dev.nyx.setting.NumberSetting;
import net.minecraft.entity.Entity;
import net.minecraft.entity.passive.AnimalEntity;
import net.minecraft.util.Hand;

import java.util.HashMap;
import java.util.Map;

/** Feeds the item in your hand to nearby adult animals that can breed with it. */
public class AutoBreed extends Module {
    private final NumberSetting range = add(new NumberSetting("Range", "", 4.5, 1, 6, 0.5));
    private final NumberSetting delay = add(new NumberSetting("Delay", "Ticks between feeds", 4, 0, 20, 1));

    private final Map<Integer, Long> fed = new HashMap<>();
    private int timer;

    public AutoBreed() {
        super("AutoBreed", "Breeds animals around you", Category.WORLD);
    }

    @Override protected void onEnable() { fed.clear(); }

    @Override
    public void onTick() {
        if (timer > 0) { timer--; return; }
        var p = mc.player;
        var held = p.getMainHandStack();
        if (held.isEmpty()) return;
        long now = mc.world.getTime();
        fed.values().removeIf(t -> now - t > 6000); // 5 min breeding cooldown
        double r2 = range.get() * range.get();
        for (Entity e : mc.world.getEntities()) {
            if (!(e instanceof AnimalEntity a) || a.isBaby() || a.isInLove() || fed.containsKey(a.getId())) continue;
            if (a.squaredDistanceTo(p) > r2 || !a.isBreedingItem(held)) continue;
            mc.interactionManager.interactEntity(p, a, Hand.MAIN_HAND);
            p.swingHand(Hand.MAIN_HAND);
            fed.put(a.getId(), now);
            timer = delay.getInt();
            return;
        }
    }
}
