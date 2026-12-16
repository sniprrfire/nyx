package dev.nyx.module.render;

import dev.nyx.Nyx;
import dev.nyx.module.Category;
import dev.nyx.module.Module;
import dev.nyx.setting.BooleanSetting;
import dev.nyx.setting.ColorSetting;
import dev.nyx.setting.NumberSetting;
import dev.nyx.util.ChatUtil;
import dev.nyx.util.ColorUtil;
import dev.nyx.util.Projection;
import net.fabricmc.loader.api.FabricLoader;
import net.minecraft.block.entity.*;
import net.minecraft.client.gui.DrawContext;
import net.minecraft.util.math.ChunkPos;
import net.minecraft.world.chunk.WorldChunk;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.StandardOpenOption;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.HashMap;
import java.util.Map;

/**
 * Flags chunks containing many storage blocks (a typical sign of a base or stash).
 * Found stashes are announced in chat, drawn as a 3D box and logged to config/nyx/stashes.txt.
 */
public class StashFinder extends Module {
    private final NumberSetting minCount = add(new NumberSetting("Min Storage", "Storage blocks per chunk to count as stash", 8, 2, 100, 1));
    private final BooleanSetting chests = add(new BooleanSetting("Chests", "", true));
    private final BooleanSetting barrels = add(new BooleanSetting("Barrels", "", true));
    private final BooleanSetting shulkers = add(new BooleanSetting("Shulkers", "", true));
    private final BooleanSetting hoppers = add(new BooleanSetting("Hoppers", "Hoppers, droppers, dispensers", false));
    private final BooleanSetting notify = add(new BooleanSetting("Notify", "Chat message when a stash is found", true));
    private final BooleanSetting logFile = add(new BooleanSetting("Log File", "Append to config/nyx/stashes.txt", true));
    private final BooleanSetting render = add(new BooleanSetting("Render", "3D box around each stash", true));
    private final BooleanSetting tracers = add(new BooleanSetting("Tracers", "Lines to stashes", true)).visibleWhen(render::isOn);
    private final ColorSetting color = add(new ColorSetting("Color", "", 0xFF33FFAA)).visibleWhen(render::isOn);
    private final NumberSetting scanDelay = add(new NumberSetting("Scan Delay", "Ticks between scans", 40, 10, 200, 10));

    private static final class Stash {
        int count, minX, minY, minZ, maxX, maxY, maxZ;
    }

    private final Map<Long, Stash> stashes = new HashMap<>();
    private Object lastWorld;
    private int timer;

    public StashFinder() {
        super("StashFinder", "Finds chunks full of storage blocks", Category.BASE);
    }

    @Override public String getSuffix() { return String.valueOf(stashes.size()); }
    @Override protected void onEnable() { timer = 0; }
    @Override protected void onDisable() { stashes.clear(); }

    @Override
    public void onTick() {
        if (lastWorld != mc.world) { stashes.clear(); lastWorld = mc.world; }
        if (timer-- > 0) return;
        timer = scanDelay.getInt();

        int radius = mc.options.getClampedViewDistance() + 1;
        int pcx = mc.player.getChunkPos().x, pcz = mc.player.getChunkPos().z;
        var cm = mc.world.getChunkManager();
        for (int cx = pcx - radius; cx <= pcx + radius; cx++) {
            for (int cz = pcz - radius; cz <= pcz + radius; cz++) {
                long key = ChunkPos.toLong(cx, cz);
                WorldChunk chunk = cm.getWorldChunk(cx, cz);
                if (chunk == null) continue;

                Stash s = null;
                for (BlockEntity be : chunk.getBlockEntities().values()) {
                    if (!counts(be)) continue;
                    var p = be.getPos();
                    if (s == null) {
                        s = new Stash();
                        s.minX = s.maxX = p.getX(); s.minY = s.maxY = p.getY(); s.minZ = s.maxZ = p.getZ();
                    }
                    s.count++;
                    s.minX = Math.min(s.minX, p.getX()); s.maxX = Math.max(s.maxX, p.getX());
                    s.minY = Math.min(s.minY, p.getY()); s.maxY = Math.max(s.maxY, p.getY());
                    s.minZ = Math.min(s.minZ, p.getZ()); s.maxZ = Math.max(s.maxZ, p.getZ());
                }
                if (s == null || s.count < minCount.getInt()) continue;

                Stash old = stashes.put(key, s);
                if (old == null) announce(s);
            }
        }
    }

    private boolean counts(BlockEntity be) {
        if (be instanceof ShulkerBoxBlockEntity) return shulkers.isOn();
        if (be instanceof ChestBlockEntity) return chests.isOn();
        if (be instanceof BarrelBlockEntity) return barrels.isOn();
        if (be instanceof HopperBlockEntity || be instanceof DispenserBlockEntity) return hoppers.isOn();
        return false;
    }

    private void announce(Stash s) {
        int x = (s.minX + s.maxX) / 2, y = (s.minY + s.maxY) / 2, z = (s.minZ + s.maxZ) / 2;
        if (notify.isOn()) ChatUtil.info("§aStash§7 with §f" + s.count + "§7 storage blocks at §f" + x + " " + y + " " + z);
        if (logFile.isOn()) {
            String dim = mc.world.getRegistryKey().getValue().toString();
            String server = mc.getCurrentServerEntry() != null ? mc.getCurrentServerEntry().address : "singleplayer";
            String line = LocalDateTime.now().format(DateTimeFormatter.ofPattern("yyyy-MM-dd HH:mm")) + " | " + server + " | " + dim
                    + " | " + x + " " + y + " " + z + " | " + s.count + " storage\n";
            try {
                Path file = FabricLoader.getInstance().getConfigDir().resolve("nyx").resolve("stashes.txt");
                Files.createDirectories(file.getParent());
                Files.writeString(file, line, StandardCharsets.UTF_8, StandardOpenOption.CREATE, StandardOpenOption.APPEND);
            } catch (IOException e) {
                Nyx.LOGGER.warn("Could not write stash log", e);
            }
        }
    }

    public void render2D(DrawContext ctx, int sw, int sh) {
        if (!render.isOn()) return;
        int c = color.get();
        for (Stash s : stashes.values()) {
            dev.nyx.util.ChunkDraw.glowBox(ctx, s.minX, s.minY, s.minZ, s.maxX + 1, s.maxY + 1, s.maxZ + 1, c, 35);
            double cx = (s.minX + s.maxX + 1) / 2.0, cz = (s.minZ + s.maxZ + 1) / 2.0;
            Projection.label(ctx, "Stash (" + s.count + ")", cx, s.maxY + 1.5, cz, c);
            if (tracers.isOn()) Projection.tracer(ctx, sw / 2.0, sh / 2.0, cx, (s.minY + s.maxY + 1) / 2.0, cz, 1f, ColorUtil.withAlpha(c, 200));
        }
    }
}
