package dev.nyx.guard;

/** What Server Guard allows on a server. */
public enum GuardMode {
    SAFE("Safe", "Only visuals, HUD and cosmetics", 0xFF4DFF88),
    INFO("Info", "Visuals plus ESP / finders (your own risk)", 0xFFFFC94D),
    OPEN("Open", "Everything (your server, anarchy, cheats allowed)", 0xFFFF4D5E);

    public final String label, description;
    public final int color;

    GuardMode(String label, String description, int color) { this.label = label; this.description = description; this.color = color; }

    public static GuardMode parse(String s) {
        if (s == null) return null;
        return switch (s.toLowerCase()) {
            case "safe", "legit", "visual", "visuals" -> SAFE;
            case "info", "esp" -> INFO;
            case "open", "all", "everything", "off" -> OPEN;
            default -> null;
        };
    }
}
