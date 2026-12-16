package dev.nyx.module.combat;

import dev.nyx.Nyx;
import dev.nyx.module.Category;
import dev.nyx.module.Module;
import dev.nyx.setting.BooleanSetting;
import net.minecraft.client.MinecraftClient;
import net.minecraft.entity.player.PlayerEntity;

import java.util.regex.Pattern;

/** Ignores fake/NPC players (anticheat bots, lobby NPCs) in KillAura, TriggerBot, AimAssist and other combat modules. */
public class AntiBot extends Module {
    private static final Pattern VALID_NAME = Pattern.compile("^[A-Za-z0-9_]{3,16}$");

    private final BooleanSetting tabList = add(new BooleanSetting("Tab List", "Bot if not in the player list", true));
    private final BooleanSetting badName = add(new BooleanSetting("Invalid Name", "Bot if the name isn't a valid Minecraft name", true));
    private final BooleanSetting noArmorInvisible = add(new BooleanSetting("Invisible No Gear", "Bot if invisible with no armor/items", false));

    public AntiBot() {
        super("AntiBot", "Ignores fake players in combat modules", Category.COMBAT);
    }

    public static boolean isBot(PlayerEntity p) {
        if (Nyx.modules() == null) return false;
        AntiBot ab = Nyx.modules().get(AntiBot.class);
        return ab != null && ab.isEnabled() && ab.check(p);
    }

    private boolean check(PlayerEntity p) {
        var mc = MinecraftClient.getInstance();
        if (p == mc.player) return false;
        if (tabList.isOn() && mc.getNetworkHandler() != null && mc.getNetworkHandler().getPlayerListEntry(p.getUuid()) == null) return true;
        if (badName.isOn() && !VALID_NAME.matcher(p.getGameProfile().name()).matches()) return true;
        if (noArmorInvisible.isOn() && p.isInvisible()) {
            boolean gear = false;
            for (var slot : net.minecraft.entity.EquipmentSlot.values()) if (!p.getEquippedStack(slot).isEmpty()) { gear = true; break; }
            return !gear;
        }
        return false;
    }
}
