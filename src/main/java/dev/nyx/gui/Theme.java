package dev.nyx.gui;

import dev.nyx.Nyx;
import dev.nyx.module.client.ClickGuiModule;
import dev.nyx.util.ColorUtil;

/** Central place for GUI colors and sizes; everything reads the ClickGUI module settings. */
public final class Theme {
    private Theme() {}

    public static final int TEXT = 0xFFE8E8EE;
    public static final int TEXT_DIM = 0xFF9A9AA8;
    public static final int TRACK = 0xFF2A2A33;
    /** Kept for old callers; prefer {@link #header()}. */
    public static final int HEADER = 0xFF121217;

    private static ClickGuiModule gui;

    public static ClickGuiModule gui() {
        if (gui == null) gui = Nyx.modules().get(ClickGuiModule.class);
        return gui;
    }

    public static int accent() { return gui().accentColor(0); }
    public static int accent(int offset) { return gui().accentColor(offset); }
    public static int accent(int offset, int alpha) { return ColorUtil.withAlpha(accent(offset), alpha); }

    private static int base() { return gui().panelColor.get(); }
    public static int panel() { return ColorUtil.withAlpha(base(), gui().bgAlpha.getInt()); }
    public static int panelHover() { return ColorUtil.withAlpha(ColorUtil.blend(base(), 0xFFFFFFFF, 0.07f), gui().bgAlpha.getInt()); }
    public static int setting() { if (glass()) return 0; return ColorUtil.withAlpha(ColorUtil.blend(base(), 0xFF000000, 0.25f), gui().bgAlpha.getInt()); }
    public static int header() { return ColorUtil.withAlpha(gui().headerColor.get(), Math.max(gui().bgAlpha.getInt(), 220)); }

    // ---- glass style
    public static boolean glass() { return gui().style.is("Glass"); }
    public static float radius() { return glass() ? gui().cornerRadius.getFloat() : 0f; }
    /** Glass body colors: the panel color, see-through, a bit lighter at the top. */
    public static int glassTop() { return ColorUtil.withAlpha(ColorUtil.blend(base(), 0xFFFFFFFF, 0.06f), gui().glassOpacity.getInt()); }
    public static int glassBottom() { return ColorUtil.withAlpha(ColorUtil.blend(base(), 0xFF000000, 0.15f), Math.min(255, gui().glassOpacity.getInt() + 20)); }
    /** Thin light border that sells the "glass edge". */
    public static int glassBorder() { return 0x2EFFFFFF; }
    public static int glassHighlight() { return 0x1CFFFFFF; }
    public static boolean glowOn() { return glass() && gui().glow.isOn(); }

    public static String icon(dev.nyx.module.Category c) {
        return switch (c) {
            case COMBAT -> "⚔";   // crossed swords
            case MOVEMENT -> "➤"; // arrow
            case RENDER -> "◉";   // eye-like circle
            case BASE -> "⌂";     // house
            case PLAYER -> "☺";   // face
            case WORLD -> "❀";    // flower
            case CLIENT -> "⚙";   // gear
        };
    }

    public static float animSpeed() { return gui().animSpeed.getFloat(); }
    public static int panelWidth() { return gui().panelWidth.getInt(); }
    public static int row() { return gui().rowHeight.getInt(); }
    public static boolean shadow() { return gui().textShadow.isOn(); }
}
