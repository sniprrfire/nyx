package dev.nyx.util;

import dev.nyx.Nyx;
import net.fabricmc.loader.api.FabricLoader;
import net.minecraft.client.MinecraftClient;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.StandardOpenOption;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;

/** Appends finder hits to config/nyx/&lt;file&gt; with time, server and dimension. */
public final class FinderLog {
    private FinderLog() {}

    public static void append(String file, int x, int y, int z, String info) {
        MinecraftClient mc = MinecraftClient.getInstance();
        if (mc.world == null) return;
        String dim = mc.world.getRegistryKey().getValue().toString();
        String server = mc.getCurrentServerEntry() != null ? mc.getCurrentServerEntry().address : "singleplayer";
        String line = LocalDateTime.now().format(DateTimeFormatter.ofPattern("yyyy-MM-dd HH:mm")) + " | " + server + " | " + dim
                + " | " + x + " " + y + " " + z + " | " + info + "\n";
        try {
            Path p = FabricLoader.getInstance().getConfigDir().resolve("nyx").resolve(file);
            Files.createDirectories(p.getParent());
            Files.writeString(p, line, StandardCharsets.UTF_8, StandardOpenOption.CREATE, StandardOpenOption.APPEND);
        } catch (IOException e) {
            Nyx.LOGGER.warn("Could not write {}", file, e);
        }
    }
}
