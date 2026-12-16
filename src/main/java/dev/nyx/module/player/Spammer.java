package dev.nyx.module.player;

import dev.nyx.module.Category;
import dev.nyx.module.Module;
import dev.nyx.setting.BooleanSetting;
import dev.nyx.setting.NumberSetting;
import dev.nyx.util.ChatUtil;
import net.fabricmc.loader.api.FabricLoader;

import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;
import java.util.concurrent.ThreadLocalRandom;

/**
 * Sends lines from config/nyx/spam.txt on a timer (one message per line, lines starting with / are commands).
 * The file is created with an example on first use; use ".spam reload" after editing.
 */
public class Spammer extends Module {
    private final NumberSetting delay = add(new NumberSetting("Delay", "Seconds between messages", 30, 3, 600, 1));
    private final BooleanSetting random = add(new BooleanSetting("Random", "Random order instead of top to bottom", false));
    private final BooleanSetting antiSpam = add(new BooleanSetting("Bypass Filter", "Append a short random suffix", false));

    private static final Path FILE = FabricLoader.getInstance().getConfigDir().resolve("nyx").resolve("spam.txt");
    private List<String> lines = new ArrayList<>();
    private int timer, index;

    public Spammer() {
        super("Spammer", "Sends messages from spam.txt on a timer", Category.PLAYER);
    }

    @Override
    protected void onEnable() {
        reload();
        timer = 0;
        index = 0;
        if (lines.isEmpty()) ChatUtil.info("§cspam.txt is empty: " + FILE);
    }

    public void reload() {
        try {
            if (!Files.exists(FILE)) {
                Files.createDirectories(FILE.getParent());
                Files.writeString(FILE, "# one message per line, lines starting with # are ignored\n", StandardCharsets.UTF_8);
            }
            List<String> out = new ArrayList<>();
            for (String l : Files.readAllLines(FILE, StandardCharsets.UTF_8)) if (!l.isBlank() && !l.startsWith("#")) out.add(l.trim());
            lines = out;
        } catch (Exception e) {
            ChatUtil.info("§cCouldn't read spam.txt: " + e.getMessage());
        }
    }

    public int count() { return lines.size(); }

    @Override
    public void onTick() {
        if (lines.isEmpty() || timer-- > 0) return;
        timer = delay.getInt() * 20;
        var r = ThreadLocalRandom.current();
        String msg = random.isOn() ? lines.get(r.nextInt(lines.size())) : lines.get(index++ % lines.size());
        var nh = mc.getNetworkHandler();
        if (nh == null) return;
        if (msg.startsWith("/")) nh.sendChatCommand(msg.substring(1));
        else nh.sendChatMessage(antiSpam.isOn() ? msg + " " + Integer.toHexString(r.nextInt(0x1000, 0xFFFF)) : msg);
    }
}
