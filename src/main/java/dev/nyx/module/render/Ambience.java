package dev.nyx.module.render;

import dev.nyx.module.Category;
import dev.nyx.module.Module;
import dev.nyx.setting.BooleanSetting;
import dev.nyx.setting.ColorSetting;
import dev.nyx.setting.ModeSetting;
import dev.nyx.setting.NumberSetting;
import dev.nyx.util.ColorUtil;
import net.minecraft.client.gui.DrawContext;

/**
 * Client-side atmosphere: your own time of day, weather, and a color filter over the world.
 * Only you see it – the server's time and weather are untouched (WorldMixin fakes the values on your client).
 */
public class Ambience extends Module {
    // time
    private final BooleanSetting changeTime = add(new BooleanSetting("Change Time", "Use your own time of day", true));
    private final ModeSetting timePreset = add(new ModeSetting("Time", "Preset or Custom", "Sunset", "Day", "Sunset", "Night", "Midnight", "Sunrise", "Custom", "Cycle"))
            .visibleWhen(changeTime::isOn);
    private final NumberSetting customTime = add(new NumberSetting("Custom Time", "0 = sunrise, 6000 = noon, 18000 = midnight", 13000, 0, 24000, 250))
            .visibleWhen(() -> changeTime.isOn() && timePreset.is("Custom"));
    private final NumberSetting cycleSpeed = add(new NumberSetting("Cycle Speed", "Speed multiplier for Cycle", 20, 1, 200, 1))
            .visibleWhen(() -> changeTime.isOn() && timePreset.is("Cycle"));

    // weather
    private final ModeSetting weather = add(new ModeSetting("Weather", "Server = don't change", "Clear", "Server", "Clear", "Rain", "Thunder"));

    // color filter
    private final ModeSetting filter = add(new ModeSetting("Filter", "Color tint over the world", "None", "None", "Tint", "Gradient", "Vignette"));
    private final ColorSetting color1 = add(new ColorSetting("Filter Color", "", 0xFF8A5CFF)).visibleWhen(() -> !filter.is("None"));
    private final ColorSetting color2 = add(new ColorSetting("Filter Color 2", "Bottom color for Gradient", 0xFFFF7A45))
            .visibleWhen(() -> filter.is("Gradient"));
    private final NumberSetting strength = add(new NumberSetting("Filter Strength", "", 40, 5, 160, 5)).visibleWhen(() -> !filter.is("None"));

    private long cycleStart;

    public Ambience() {
        super("Ambience", "Your own time, weather and color filter", Category.RENDER);
    }

    @Override
    public String getSuffix() { return changeTime.isOn() ? timePreset.get() : weather.get(); }

    @Override
    protected void onEnable() { cycleStart = System.currentTimeMillis(); }

    // ---- read by WorldMixin -------------------------------------------------

    /** @return fake time of day, or -1 to keep the server's */
    public long timeOverride() {
        if (!isEnabled() || !changeTime.isOn()) return -1;
        return switch (timePreset.get()) {
            case "Day" -> 6000;
            case "Sunset" -> 12500;
            case "Night" -> 15000;
            case "Midnight" -> 18000;
            case "Sunrise" -> 23300;
            case "Cycle" -> (long) ((System.currentTimeMillis() - cycleStart) / 50.0 * cycleSpeed.get()) % 24000;
            default -> customTime.getInt();
        };
    }

    /** @return rain gradient 0..1, or -1 to keep the server's */
    public float rainOverride() {
        if (!isEnabled()) return -1;
        return switch (weather.get()) { case "Clear" -> 0f; case "Rain", "Thunder" -> 1f; default -> -1f; };
    }

    public float thunderOverride() {
        if (!isEnabled()) return -1;
        return switch (weather.get()) { case "Clear", "Rain" -> 0f; case "Thunder" -> 1f; default -> -1f; };
    }

    // ---- color filter (drawn under the HUD) ---------------------------------

    public void renderFilter(DrawContext ctx) {
        if (filter.is("None") || mc.currentScreen != null && !(mc.currentScreen instanceof net.minecraft.client.gui.screen.ChatScreen)) return;
        int w = ctx.getScaledWindowWidth(), h = ctx.getScaledWindowHeight(), a = strength.getInt();
        int c1 = ColorUtil.withAlpha(color1.get(), a);
        switch (filter.get()) {
            case "Tint" -> ctx.fill(0, 0, w, h, c1);
            case "Gradient" -> ctx.fillGradient(0, 0, w, h, c1, ColorUtil.withAlpha(color2.get(), a));
            case "Vignette" -> {
                int band = Math.max(20, h / 4);
                int clear = ColorUtil.withAlpha(color1.get(), 0);
                ctx.fillGradient(0, 0, w, band, c1, clear);
                ctx.fillGradient(0, h - band, w, h, clear, c1);
                for (int i = 0; i < band; i += 2) { // sides: stepped columns, fading inwards
                    int ca = ColorUtil.withAlpha(color1.get(), a * (band - i) / band);
                    ctx.fill(i, 0, i + 2, h, ca);
                    ctx.fill(w - i - 2, 0, w - i, h, ca);
                }
            }
            default -> {}
        }
    }
}
