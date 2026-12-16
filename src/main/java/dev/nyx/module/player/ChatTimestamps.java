package dev.nyx.module.player;

import dev.nyx.module.Category;
import dev.nyx.module.Module;
import dev.nyx.setting.BooleanSetting;
import net.minecraft.text.Text;
import net.minecraft.util.Formatting;

import java.time.LocalTime;
import java.time.format.DateTimeFormatter;

/** Puts the time in front of every chat message (ChatHudMixin). */
public class ChatTimestamps extends Module {
    private final BooleanSetting seconds = add(new BooleanSetting("Seconds", "", false));
    private final BooleanSetting h24 = add(new BooleanSetting("24 Hour", "", true));

    public ChatTimestamps() {
        super("ChatTimestamps", "Time in front of chat messages", Category.PLAYER);
    }

    public Text stamp(Text message) {
        String pattern = (h24.isOn() ? "HH:mm" : "h:mm") + (seconds.isOn() ? ":ss" : "");
        String t = LocalTime.now().format(DateTimeFormatter.ofPattern(pattern));
        return Text.literal("[" + t + "] ").formatted(Formatting.DARK_GRAY).append(message);
    }
}
