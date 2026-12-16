package dev.nyx.module.render;

import dev.nyx.module.Category;
import dev.nyx.module.Module;
import dev.nyx.setting.NumberSetting;
import dev.nyx.util.Friends;
import net.minecraft.client.gui.DrawContext;
import net.minecraft.entity.player.PlayerEntity;

import java.util.ArrayList;
import java.util.List;

/** Glass list of nearby players: name, health and distance, closest first. */
public class PlayerList extends Module {
    private final NumberSetting xPos = add(new NumberSetting("X", "", 4, 0, 1000, 1));
    private final NumberSetting yPos = add(new NumberSetting("Y", "", 60, 0, 1000, 1));
    private final NumberSetting max = add(new NumberSetting("Max", "Players shown", 8, 1, 20, 1));

    private String[] lines = new String[0];

    public PlayerList() {
        super("PlayerList", "Nearby players with health and distance", Category.RENDER);
    }

    @Override
    public void onTick() {
        List<PlayerEntity> ps = new ArrayList<>();
        for (PlayerEntity p : mc.world.getPlayers()) if (p != mc.player) ps.add(p);
        ps.sort((a, b) -> Double.compare(a.squaredDistanceTo(mc.player), b.squaredDistanceTo(mc.player)));
        int n = Math.min(ps.size(), max.getInt());
        String[] out = new String[n + 1];
        out[0] = "Players " + ps.size() + " nearby";
        for (int i = 0; i < n; i++) {
            PlayerEntity p = ps.get(i);
            float hp = p.getHealth() + p.getAbsorptionAmount();
            String hc = hp > 15 ? "§a" : hp > 8 ? "§e" : "§c";
            out[i + 1] = (Friends.is(p) ? "§b" : "§f") + p.getGameProfile().name() + " " + hc + (int) Math.ceil(hp)
                    + " §7" + (int) Math.sqrt(p.squaredDistanceTo(mc.player)) + "m";
        }
        lines = out;
    }

    @Override
    public void onHud(DrawContext ctx, float td) {
        if (lines.length <= 1) return;
        HudText.box(ctx, xPos.getInt(), yPos.getInt(), true, lines);
    }
}
