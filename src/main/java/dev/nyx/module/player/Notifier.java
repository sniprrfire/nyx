package dev.nyx.module.player;

import dev.nyx.module.Category;
import dev.nyx.module.Module;
import dev.nyx.setting.BooleanSetting;
import dev.nyx.util.ChatUtil;
import dev.nyx.util.Friends;
import net.minecraft.entity.player.PlayerEntity;

import java.util.HashMap;
import java.util.HashSet;
import java.util.Map;
import java.util.Set;
import java.util.UUID;

/** Chat alerts: players entering/leaving render distance and totem pops (with a per-player pop counter). */
public class Notifier extends Module {
    private final BooleanSetting visualRange = add(new BooleanSetting("Visual Range", "Players entering/leaving render distance", true));
    private final BooleanSetting friendsToo = add(new BooleanSetting("Friends", "Also announce friends", false)).visibleWhen(visualRange::isOn);
    private final BooleanSetting pops = add(new BooleanSetting("Totem Pops", "Announce totem pops", true));
    private final BooleanSetting deaths = add(new BooleanSetting("Pop Deaths", "Announce when someone dies after popping", true)).visibleWhen(pops::isOn);

    private final Set<UUID> seen = new HashSet<>();
    private final Map<UUID, String> names = new HashMap<>();
    private final Map<UUID, Integer> popCount = new HashMap<>();

    public Notifier() {
        super("Notifier", "Visual range and totem pop alerts", Category.PLAYER);
    }

    @Override
    protected void onEnable() {
        seen.clear(); names.clear(); popCount.clear();
        if (inGame()) for (PlayerEntity p : mc.world.getPlayers()) if (p != mc.player) { seen.add(p.getUuid()); names.put(p.getUuid(), p.getGameProfile().name()); }
    }

    public void onPop(PlayerEntity p) {
        if (!pops.isOn()) return;
        int n = popCount.merge(p.getUuid(), 1, Integer::sum);
        String who = p == mc.player ? "You" : p.getGameProfile().name();
        ChatUtil.info("§e" + who + " §7popped §c" + n + " §7totem" + (n == 1 ? "" : "s"));
    }

    @Override
    public void onTick() {
        Set<UUID> now = new HashSet<>();
        for (PlayerEntity p : mc.world.getPlayers()) {
            if (p == mc.player) continue;
            UUID id = p.getUuid();
            now.add(id);
            names.put(id, p.getGameProfile().name());
            if (deaths.isOn() && (p.isDead() || p.getHealth() <= 0) && popCount.containsKey(id)) {
                ChatUtil.info("§c" + names.get(id) + " §7died after popping §c" + popCount.remove(id) + " §7totems");
            }
            if (visualRange.isOn() && seen.add(id) && (friendsToo.isOn() || !Friends.is(p)))
                ChatUtil.info("§a" + names.get(id) + " §7entered render distance");
        }
        for (var it = seen.iterator(); it.hasNext(); ) {
            UUID id = it.next();
            if (now.contains(id)) continue;
            it.remove();
            if (visualRange.isOn()) ChatUtil.info("§c" + names.getOrDefault(id, "?") + " §7left render distance");
        }
    }
}
