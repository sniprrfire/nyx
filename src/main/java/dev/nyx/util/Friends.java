package dev.nyx.util;

import net.minecraft.entity.player.PlayerEntity;

import java.util.HashSet;
import java.util.Set;

/** Simple in-memory friend list (excluded from TriggerBot, separate ESP color). */
public final class Friends {
    private static final Set<String> names = new HashSet<>();

    private Friends() {}

    public static boolean is(PlayerEntity p) { return !names.isEmpty() && names.contains(p.getGameProfile().name().toLowerCase()); }
    public static void add(String name) { names.add(name.toLowerCase()); }
    public static void remove(String name) { names.remove(name.toLowerCase()); }
    public static boolean toggle(String name) {
        String n = name.toLowerCase();
        if (!names.remove(n)) { names.add(n); return true; }
        return false;
    }
    public static Set<String> all() { return names; }
}
