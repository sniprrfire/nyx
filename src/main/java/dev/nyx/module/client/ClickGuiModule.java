package dev.nyx.module.client;

import dev.nyx.gui.ClickGui;
import dev.nyx.module.Category;
import dev.nyx.module.Module;
import dev.nyx.setting.BooleanSetting;
import dev.nyx.setting.ColorSetting;
import dev.nyx.setting.ModeSetting;
import dev.nyx.setting.NumberSetting;
import dev.nyx.util.ColorUtil;
import org.lwjgl.glfw.GLFW;

/** Opening the GUI is a "module" so its key and the whole theme are configurable like everything else. */
public class ClickGuiModule extends Module {
    // ---- presets
    public final ModeSetting preset = add(new ModeSetting("Theme Preset", "Pick a ready-made color theme (Custom = keep your own colors)",
            "Custom", "Custom", "Nyx", "Glass", "Neon", "Cyber", "Frost", "Void", "Synthwave", "Crimson", "Blood Moon", "Sunset",
            "Gold", "Lime", "Toxic", "Mint", "Arctic", "Lavender", "Royal", "Midnight", "Sakura", "Ocean", "Forest", "Ember",
            "Mono", "Candy", "Aurora"));
    private String appliedPreset = "Custom";

    // ---- colors
    public final ModeSetting accentMode = add(new ModeSetting("Accent Mode", "Static, Rainbow, or a Gradient between two colors",
            "Static", "Static", "Rainbow", "Gradient", "Pulse"));
    public final ColorSetting accent = add(new ColorSetting("Accent", "Main theme color", 0xFF8A5CFF));
    public final ColorSetting accent2 = add(new ColorSetting("Accent 2", "Second gradient color", 0xFF45C8FF))
            .visibleWhen(() -> accentMode.is("Gradient"));
    public final NumberSetting rainbowSpeed = add(new NumberSetting("Color Speed", "Rainbow / gradient / pulse speed", 1.0, 0.1, 5.0, 0.1))
            .visibleWhen(() -> !accentMode.is("Static"));
    public final NumberSetting saturation = add(new NumberSetting("Rainbow Saturation", "", 0.65, 0.1, 1.0, 0.05))
            .visibleWhen(() -> accentMode.is("Rainbow"));
    public final ColorSetting panelColor = add(new ColorSetting("Panel Color", "Module row color", 0xFF1A1A21));
    public final ColorSetting headerColor = add(new ColorSetting("Header Color", "Category header color", 0xFF121217));
    public final NumberSetting bgAlpha = add(new NumberSetting("Background", "Panel opacity", 200, 60, 255, 1));

    // ---- style
    public final ModeSetting style = add(new ModeSetting("Style", "Glass = translucent rounded panels, Flat = classic square look",
            "Glass", "Glass", "Flat"));
    public final NumberSetting cornerRadius = add(new NumberSetting("Corner Radius", "Roundness of panels, rows and widgets", 6, 0, 12, 0.5));
    public final BooleanSetting blur = add(new BooleanSetting("Blur", "Blur the world behind the GUI (uses the vanilla blur strength)", true));
    public final BooleanSetting shadows = add(new BooleanSetting("Shadows", "Soft drop shadow under panels", true));
    public final BooleanSetting glow = add(new BooleanSetting("Glow", "Accent glow on enabled modules, toggles and sliders", true));
    public final BooleanSetting icons = add(new BooleanSetting("Icons", "Category icons in the headers", true));
    public final NumberSetting glassOpacity = add(new NumberSetting("Glass Opacity", "How see-through the glass is", 150, 40, 255, 5));
    public final BooleanSetting glassHud = add(new BooleanSetting("Glass HUD", "Rounded glass boxes for the ArrayList, watermark and TargetHUD", true));

    // ---- layout
    public final NumberSetting panelWidth = add(new NumberSetting("Panel Width", "Wider panels fit longer names", 132, 90, 200, 2));
    public final NumberSetting rowHeight = add(new NumberSetting("Row Height", "Height of each module row", 15, 12, 22, 1));
    public final ModeSetting headerStyle = add(new ModeSetting("Header Style", "Dark = accent underline, Filled = accent header",
            "Dark", "Dark", "Filled", "Gradient"));
    public final ModeSetting enabledStyle = add(new ModeSetting("Enabled Style", "How enabled modules are shown",
            "Fill", "Fill", "Bar", "Text", "Full"));
    public final ModeSetting textAlign = add(new ModeSetting("Text Align", "Module name alignment", "Left", "Left", "Center"));
    public final BooleanSetting outline = add(new BooleanSetting("Outline", "Accent outline around panels", false));
    public final BooleanSetting textShadow = add(new BooleanSetting("Text Shadow", "", false));
    public final NumberSetting minTextScale = add(new NumberSetting("Min Text Scale", "How small long names may shrink before they scroll instead", 0.8, 0.5, 1.0, 0.05));
    public final BooleanSetting scrollText = add(new BooleanSetting("Scroll Long Text", "Long names scroll while you hover them", true));
    public final NumberSetting tooltipWidth = add(new NumberSetting("Tooltip Width", "Max tooltip line width before wrapping", 180, 100, 320, 10));
    public final BooleanSetting showCounts = add(new BooleanSetting("Show Counts", "enabled/total in the header", true));

    // ---- behaviour
    public final NumberSetting animSpeed = add(new NumberSetting("Anim Speed", "Expand/collapse animation speed", 14, 4, 40, 1));
    public final BooleanSetting dimScreen = add(new BooleanSetting("Dim Screen", "Darken the world behind the GUI", true));
    public final NumberSetting dimAlpha = add(new NumberSetting("Dim Amount", "", 136, 0, 240, 4)).visibleWhen(dimScreen::isOn);
    public final BooleanSetting openAnim = add(new BooleanSetting("Open Animation", "Panels drop in one after another, and fly out on close", true));
    public final ModeSetting backgroundFx = add(new ModeSetting("Background FX", "Animated effect behind the panels", "Aurora + Stars", "Aurora + Stars", "Aurora", "Stars", "None"));
    public final BooleanSetting ripples = add(new BooleanSetting("Click Ripples", "A ring ripples out where you click", true));
    public final BooleanSetting descriptions = add(new BooleanSetting("Descriptions", "Show tooltips on hover", true));
    public final BooleanSetting searchBar = add(new BooleanSetting("Search Bar", "Show the search box at the bottom", true));
    public final BooleanSetting resetLayout = add(new BooleanSetting("Reset Layout", "Click to put all panels back in a row", false));

    public ClickGuiModule() {
        super("ClickGUI", "Opens the click GUI", Category.CLIENT, GLFW.GLFW_KEY_RIGHT_SHIFT);
    }

    @Override
    protected void onEnable() {
        mc.setScreen(new ClickGui());
        // the module itself never stays "on"; it just acts like a button
        setEnabled(false);
    }

    /** Applies a theme preset once when the "Theme Preset" setting changes (called while the GUI is open). */
    public void applyPresetIfChanged() {
        String p = preset.get();
        if (p.equals(appliedPreset)) return;
        appliedPreset = p;
        // {mode, accent, accent2, panel, header}
        Object[] t = switch (p) {
            case "Nyx" -> new Object[]{"Static", 0xFF8A5CFF, 0xFF45C8FF, 0xFF1A1A21, 0xFF121217};
            case "Midnight" -> new Object[]{"Gradient", 0xFF4F7BFF, 0xFF9B5CFF, 0xFF11131C, 0xFF0B0D14};
            case "Sakura" -> new Object[]{"Gradient", 0xFFFF8FB8, 0xFFFFC2D6, 0xFF241A20, 0xFF1A1217};
            case "Ocean" -> new Object[]{"Gradient", 0xFF2EC4D6, 0xFF2E7BD6, 0xFF0F1B22, 0xFF0A1318};
            case "Forest" -> new Object[]{"Gradient", 0xFF4CC777, 0xFFB5E36A, 0xFF131C16, 0xFF0D140F};
            case "Ember" -> new Object[]{"Gradient", 0xFFFF6A3D, 0xFFFFB347, 0xFF1F1512, 0xFF160E0B};
            case "Mono" -> new Object[]{"Static", 0xFFE8E8EE, 0xFF9A9AA8, 0xFF18181B, 0xFF0F0F11};
            case "Candy" -> new Object[]{"Rainbow", 0xFFFF7AD9, 0xFF7AD9FF, 0xFF1E1A24, 0xFF15121A};
            case "Aurora" -> new Object[]{"Gradient", 0xFF3DFFB4, 0xFFB45CFF, 0xFF101A1A, 0xFF0A1212};
            case "Glass" -> new Object[]{"Gradient", 0xFF7F6BFF, 0xFF4FD8FF, 0xFF161A2A, 0xFF10131F};
            case "Neon" -> new Object[]{"Gradient", 0xFFFF2BD6, 0xFF2BFFF0, 0xFF140F1E, 0xFF0D0A14};
            case "Cyber" -> new Object[]{"Gradient", 0xFFFFE600, 0xFF00F0FF, 0xFF0F1218, 0xFF090B10};
            case "Frost" -> new Object[]{"Gradient", 0xFFBFE9FF, 0xFF7FB2FF, 0xFF1C2433, 0xFF131A26};
            case "Void" -> new Object[]{"Gradient", 0xFF8A4DFF, 0xFF3A1E8C, 0xFF0C0A14, 0xFF07060C};
            case "Synthwave" -> new Object[]{"Gradient", 0xFFFF6AD5, 0xFF8C5CFF, 0xFF1A1030, 0xFF120A22};
            case "Crimson" -> new Object[]{"Gradient", 0xFFFF2E4D, 0xFFFF7A59, 0xFF1C1012, 0xFF140A0C};
            case "Blood Moon" -> new Object[]{"Pulse", 0xFFD01A3A, 0xFF5A0A1A, 0xFF170A0D, 0xFF100608};
            case "Sunset" -> new Object[]{"Gradient", 0xFFFF7E5F, 0xFFFEB47B, 0xFF201614, 0xFF170F0D};
            case "Gold" -> new Object[]{"Gradient", 0xFFFFC24D, 0xFFFF8A3D, 0xFF1C1810, 0xFF14110A};
            case "Lime" -> new Object[]{"Gradient", 0xFFA6FF3D, 0xFF3DFF8F, 0xFF121A10, 0xFF0C120A};
            case "Toxic" -> new Object[]{"Pulse", 0xFF7CFF3D, 0xFFD9FF3D, 0xFF101A0C, 0xFF0A1208};
            case "Mint" -> new Object[]{"Gradient", 0xFF5CFFC8, 0xFF5CC8FF, 0xFF0F1C1A, 0xFF0A1412};
            case "Arctic" -> new Object[]{"Static", 0xFF66E0FF, 0xFFFFFFFF, 0xFF141C24, 0xFF0D131A};
            case "Lavender" -> new Object[]{"Gradient", 0xFFC8A2FF, 0xFFFFA2E0, 0xFF1C1724, 0xFF14101A};
            case "Royal" -> new Object[]{"Gradient", 0xFF5C7CFF, 0xFFFFD45C, 0xFF12142A, 0xFF0C0E1E};
            default -> null;
        };
        if (t == null) return;
        accentMode.set((String) t[0]);
        accent.set((Integer) t[1]);
        accent2.set((Integer) t[2]);
        panelColor.set((Integer) t[3]);
        headerColor.set((Integer) t[4]);
    }

    /** @param offset usually the y position, so colors flow down the panels */
    public int accentColor(int offset) {
        double t = System.currentTimeMillis() * rainbowSpeed.get() / 4000.0;
        return switch (accentMode.get()) {
            case "Rainbow" -> ColorUtil.hsb((float) ((t + offset / 300.0) % 1.0), saturation.getFloat(), 1f, 255);
            case "Gradient" -> {
                double phase = (Math.sin((t + offset / 300.0) * Math.PI * 2) + 1) / 2;
                yield ColorUtil.blend(accent.get(), accent2.get(), (float) phase);
            }
            case "Pulse" -> {
                double phase = (Math.sin(t * Math.PI * 2) + 1) / 2;
                yield ColorUtil.blend(accent.get(), ColorUtil.blend(accent.get(), 0xFF000000, 0.55f), (float) phase);
            }
            default -> accent.get();
        };
    }
}
