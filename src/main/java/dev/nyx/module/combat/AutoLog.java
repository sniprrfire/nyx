package dev.nyx.module.combat;

import dev.nyx.module.Category;
import dev.nyx.module.Module;
import dev.nyx.setting.BooleanSetting;
import dev.nyx.setting.NumberSetting;
import dev.nyx.util.Friends;
import net.minecraft.entity.player.PlayerEntity;
import net.minecraft.item.Items;
import net.minecraft.text.Text;

/** Disconnects you when health is low, totems run out, or a non-friend player gets close. */
public class AutoLog extends Module {
    private final NumberSetting health = add(new NumberSetting("Health", "Log at or below (0 = off)", 6, 0, 19, 1));
    private final BooleanSetting noTotems = add(new BooleanSetting("No Totems", "Log when you have no totems left", false));
    private final BooleanSetting players = add(new BooleanSetting("Players", "Log when a player comes near", false));
    private final NumberSetting playerRange = add(new NumberSetting("Player Range", "", 32, 4, 128, 4)).visibleWhen(players::isOn);
    private final BooleanSetting toggleOff = add(new BooleanSetting("Toggle Off", "Turn AutoLog off after logging", true));

    public AutoLog() {
        super("AutoLog", "Disconnects you in dangerous situations", Category.COMBAT);
    }

    @Override
    public void onTick() {
        var p = mc.player;
        if (p.isCreative() || p.isSpectator()) return;
        String reason = null;
        if (health.getInt() > 0 && p.getHealth() <= health.get()) reason = "health " + (int) p.getHealth();
        else if (noTotems.isOn() && countTotems() == 0) reason = "no totems left";
        else if (players.isOn()) {
            double r2 = playerRange.get() * playerRange.get();
            for (PlayerEntity o : mc.world.getPlayers()) {
                if (o == p || Friends.is(o) || o.isSpectator()) continue;
                if (o.squaredDistanceTo(p) <= r2) { reason = o.getGameProfile().name() + " came near"; break; }
            }
        }
        if (reason == null) return;
        if (toggleOff.isOn()) setEnabled(false);
        var nh = mc.getNetworkHandler();
        if (nh != null) nh.getConnection().disconnect(Text.literal("[Nyx] AutoLog: " + reason));
    }

    private int countTotems() {
        int n = mc.player.getOffHandStack().isOf(Items.TOTEM_OF_UNDYING) ? 1 : 0;
        var inv = mc.player.getInventory();
        for (int i = 0; i < 36; i++) if (inv.getStack(i).isOf(Items.TOTEM_OF_UNDYING)) n++;
        return n;
    }
}
