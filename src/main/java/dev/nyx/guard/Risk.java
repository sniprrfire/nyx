package dev.nyx.guard;

import dev.nyx.module.Category;
import dev.nyx.module.Module;

import java.util.Set;

/**
 * How much a module can get you in trouble on a normal server.
 *   SAFE     - only changes what you see, or copies a vanilla feature
 *   INFO     - shows things you shouldn't see (players/bases through walls...). Against most servers' rules.
 *   GAMEPLAY - changes what you send to the server (combat, movement, automation). Ban risk.
 */
public enum Risk {
    SAFE("Safe", 0xFF4DFF88),
    INFO("Info", 0xFFFFC94D),
    GAMEPLAY("Gameplay", 0xFFFF4D5E);

    public final String label;
    public final int color;

    Risk(String label, int color) { this.label = label; this.color = color; }

    private static final Set<String> SAFE_EXCEPTIONS = Set.of(
            // player / movement modules that only show info or copy vanilla options
            "ChatTimestamps", "Notifier", "ArmorAlert", "MiddleClickFriend", "FakePlayer", "AutoRespawn",
            "AutoReconnect", "Sprint", "ToggleSneak", "RegionMap");

    private static final Set<String> INFO_RENDER = Set.of(
            "BreakIndicators", "CityESP", "ESP", "Freecam", "Freelook", "HoleESP", "Nametags", "PearlTracker",
            "PlayerList", "Radar", "StorageESP", "BlockEntityDebug", "Trajectories", "VoidESP", "NoRender", "Tracers");

    public static Risk of(Module m) {
        String n = m.getName();
        if (SAFE_EXCEPTIONS.contains(n)) return SAFE;
        return switch (m.getCategory()) {
            case CLIENT -> SAFE;
            case RENDER -> INFO_RENDER.contains(n) ? INFO : SAFE;
            case BASE -> INFO;
            default -> GAMEPLAY; // COMBAT, MOVEMENT, PLAYER, WORLD
        };
    }

    /** Which risk levels a server mode allows. */
    public boolean allowedIn(GuardMode mode) {
        return switch (mode) {
            case SAFE -> this == SAFE;
            case INFO -> this != GAMEPLAY;
            case OPEN -> true;
        };
    }

}
