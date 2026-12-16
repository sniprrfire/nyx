package dev.nyx.module.render;

import dev.nyx.module.Category;
import dev.nyx.module.Module;
import dev.nyx.setting.BooleanSetting;
import dev.nyx.setting.NumberSetting;
import net.minecraft.client.gui.DrawContext;

import java.time.LocalTime;
import java.time.format.DateTimeFormatter;

/** Real time, in-game time and day counter. */
public class Clock extends Module {
    private final NumberSetting xPos = add(new NumberSetting("X", "", 4, 0, 800, 1));
    private final NumberSetting yPos = add(new NumberSetting("Y", "", 190, 0, 500, 1));
    private final BooleanSetting h24 = add(new BooleanSetting("24 Hour", "", true));
    private final BooleanSetting seconds = add(new BooleanSetting("Seconds", "", false));
    private final BooleanSetting gameTime = add(new BooleanSetting("Game Time", "In-game time of day", true));
    private final BooleanSetting day = add(new BooleanSetting("Day Counter", "Which in-game day it is", true));
    private final BooleanSetting background = add(new BooleanSetting("Background", "", true));

    public Clock() {
        super("Clock", "Real time, game time and day", Category.RENDER);
    }

    private String[] cached;
    private long nextUpdate;
    private String lastPattern;
    private DateTimeFormatter formatter;

    @Override
    public void onHud(DrawContext ctx, float td) {
        long now = System.currentTimeMillis();
        if (cached != null && now < nextUpdate) {
            HudText.box(ctx, xPos.getInt(), yPos.getInt(), background.isOn(), cached);
            return;
        }
        nextUpdate = now + 250;
        String pattern = (h24.isOn() ? "HH:mm" : "h:mm") + (seconds.isOn() ? ":ss" : "") + (h24.isOn() ? "" : " a");
        if (!pattern.equals(lastPattern)) { formatter = DateTimeFormatter.ofPattern(pattern); lastPattern = pattern; }
        String real = "Time " + LocalTime.now().format(formatter);
        long tod = mc.world.getTimeOfDay();
        long t = Math.floorMod(tod, 24000L);
        int hour = (int) ((t / 1000 + 6) % 24), min = (int) (t % 1000 * 60 / 1000);
        String game = gameTime.isOn() ? String.format("Game %02d:%02d", hour, min) : null;
        String d = day.isOn() ? "Day " + (tod / 24000 + 1) : null;
        cached = new String[]{real, game, d};
        HudText.box(ctx, xPos.getInt(), yPos.getInt(), background.isOn(), cached);
    }
}
