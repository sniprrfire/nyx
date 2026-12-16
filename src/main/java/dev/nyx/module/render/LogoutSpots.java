package dev.nyx.module.render;

import dev.nyx.module.Category;
import dev.nyx.module.Module;
import dev.nyx.setting.BooleanSetting;
import dev.nyx.setting.ColorSetting;
import dev.nyx.util.ChatUtil;
import dev.nyx.util.ColorUtil;
import dev.nyx.util.Projection;
import net.minecraft.client.gui.DrawContext;
import net.minecraft.entity.player.PlayerEntity;
import net.minecraft.util.math.Box;

import java.util.*;

/** Marks where nearby players disconnected (they usually log out at or near their base). */
public class LogoutSpots extends Module {
    private final BooleanSetting notify = add(new BooleanSetting("Notify", "Chat message on logout", true));
    private final BooleanSetting tracers = add(new BooleanSetting("Tracers", "Lines to logout spots", false));
    private final ColorSetting color = add(new ColorSetting("Color", "", 0xFFFF55AA));

    private record Seen(String name, Box box) {}
    private record Spot(String name, Box box, long time) {}

    private final Map<UUID, Seen> lastSeen = new HashMap<>();
    private final Map<UUID, Spot> spots = new LinkedHashMap<>();
    private final Set<UUID> present = new HashSet<>();
    private Object lastWorld;

    public LogoutSpots() {
        super("LogoutSpots", "Shows where players logged out", Category.BASE);
    }

    @Override public String getSuffix() { return String.valueOf(spots.size()); }
    @Override protected void onDisable() { lastSeen.clear(); spots.clear(); }

    @Override
    public void onTick() {
        if (lastWorld != mc.world) { lastSeen.clear(); spots.clear(); lastWorld = mc.world; }
        var net = mc.getNetworkHandler();
        if (net == null) return;
        Collection<UUID> online = net.getPlayerUuids();

        present.clear();
        for (PlayerEntity p : mc.world.getPlayers()) {
            if (p == mc.player) continue;
            present.add(p.getUuid());
            lastSeen.put(p.getUuid(), new Seen(p.getGameProfile().name(), p.getBoundingBox()));
        }

        // vanished from the world AND from the tab list = logged out (not just walked out of range)
        Iterator<Map.Entry<UUID, Seen>> it = lastSeen.entrySet().iterator();
        while (it.hasNext()) {
            var e = it.next();
            if (present.contains(e.getKey())) continue;
            if (!online.contains(e.getKey())) {
                Seen s = e.getValue();
                spots.put(e.getKey(), new Spot(s.name(), s.box(), System.currentTimeMillis()));
                if (notify.isOn()) {
                    var c = s.box().getCenter();
                    ChatUtil.info("§d" + s.name() + "§7 logged out at §f" + (int) c.x + " " + (int) s.box().minY + " " + (int) c.z);
                }
            }
            it.remove();
        }
        // player came back -> remove their spot
        spots.keySet().removeIf(online::contains);
    }

    public void render2D(DrawContext ctx, int sw, int sh) {
        int c = color.get();
        long now = System.currentTimeMillis();
        for (Spot s : spots.values()) {
            Box b = s.box();
            Projection.box3D(ctx, b, 1.5f, c);
            long mins = (now - s.time()) / 60000;
            var center = b.getCenter();
            Projection.label(ctx, s.name() + " §7(" + (mins < 1 ? "now" : mins + "m ago") + ")", center.x, b.maxY + 0.3, center.z, c);
            if (tracers.isOn()) Projection.tracer(ctx, sw / 2.0, sh / 2.0, center.x, center.y, center.z, 1f, ColorUtil.withAlpha(c, 200));
        }
    }
}
