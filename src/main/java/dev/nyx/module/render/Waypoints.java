package dev.nyx.module.render;

import com.google.gson.*;
import dev.nyx.Nyx;
import dev.nyx.module.Category;
import dev.nyx.module.Module;
import dev.nyx.setting.BooleanSetting;
import dev.nyx.setting.ColorSetting;
import dev.nyx.util.ChatUtil;
import dev.nyx.util.ColorUtil;
import dev.nyx.util.Projection;
import net.fabricmc.loader.api.FabricLoader;
import net.minecraft.client.gui.DrawContext;

import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;

/**
 * Waypoints per server + dimension, saved to config/nyx/waypoints.json.
 * Add them with ".wp add &lt;name&gt; [x y z]"; a death waypoint is created automatically.
 */
public class Waypoints extends Module {
    private final BooleanSetting tracers = add(new BooleanSetting("Tracers", "Lines to waypoints", false));
    private final BooleanSetting deathPoints = add(new BooleanSetting("Death Waypoints", "Mark where you died", true));
    private final ColorSetting color = add(new ColorSetting("Color", "", 0xFF55FFFF));

    public record Point(String name, String server, String dim, int x, int y, int z) {}

    private final List<Point> points = new ArrayList<>();
    private static final Gson GSON = new GsonBuilder().setPrettyPrinting().create();
    private boolean loaded, wasDead;

    public Waypoints() {
        super("Waypoints", "Saved locations with labels (.wp add)", Category.RENDER);
    }

    private static Path file() { return FabricLoader.getInstance().getConfigDir().resolve("nyx").resolve("waypoints.json"); }

    private String server() {
        return mc.getCurrentServerEntry() != null ? mc.getCurrentServerEntry().address.toLowerCase() : "singleplayer";
    }

    private String dim() { return mc.world.getRegistryKey().getValue().toString(); }

    private void ensureLoaded() {
        if (loaded) return;
        loaded = true;
        try {
            if (!Files.exists(file())) return;
            JsonArray arr = JsonParser.parseString(Files.readString(file(), StandardCharsets.UTF_8)).getAsJsonArray();
            for (JsonElement e : arr) {
                JsonObject o = e.getAsJsonObject();
                points.add(new Point(o.get("name").getAsString(), o.get("server").getAsString(), o.get("dim").getAsString(),
                        o.get("x").getAsInt(), o.get("y").getAsInt(), o.get("z").getAsInt()));
            }
        } catch (Exception e) { Nyx.LOGGER.warn("Could not read waypoints", e); }
    }

    private void save() {
        JsonArray arr = new JsonArray();
        for (Point p : points) {
            JsonObject o = new JsonObject();
            o.addProperty("name", p.name()); o.addProperty("server", p.server()); o.addProperty("dim", p.dim());
            o.addProperty("x", p.x()); o.addProperty("y", p.y()); o.addProperty("z", p.z());
            arr.add(o);
        }
        try {
            Files.createDirectories(file().getParent());
            Files.writeString(file(), GSON.toJson(arr), StandardCharsets.UTF_8);
        } catch (Exception e) { Nyx.LOGGER.warn("Could not save waypoints", e); }
    }

    public void add(String name, int x, int y, int z) {
        ensureLoaded();
        points.removeIf(p -> p.name().equalsIgnoreCase(name) && p.server().equals(server()) && p.dim().equals(dim()));
        points.add(new Point(name, server(), dim(), x, y, z));
        save();
    }

    public boolean remove(String name) {
        ensureLoaded();
        boolean r = points.removeIf(p -> p.name().equalsIgnoreCase(name) && p.server().equals(server()));
        if (r) save();
        return r;
    }

    public List<Point> here() {
        ensureLoaded();
        List<Point> out = new ArrayList<>();
        for (Point p : points) if (p.server().equals(server()) && p.dim().equals(dim())) out.add(p);
        return out;
    }

    public void clearHere() {
        ensureLoaded();
        points.removeIf(p -> p.server().equals(server()) && p.dim().equals(dim()));
        save();
    }

    @Override
    public void onTick() {
        boolean dead = mc.player.isDead() || mc.player.getHealth() <= 0;
        if (dead && !wasDead && deathPoints.isOn()) {
            var b = mc.player.getBlockPos();
            add("Death", b.getX(), b.getY(), b.getZ());
            ChatUtil.info("Death waypoint at §f" + b.getX() + " " + b.getY() + " " + b.getZ());
        }
        wasDead = dead;
    }

    public void render2D(DrawContext ctx, int sw, int sh) {
        int c = color.get();
        for (Point p : here()) {
            double cx = p.x() + 0.5, cz = p.z() + 0.5;
            Projection.box3D(ctx, p.x(), p.y(), p.z(), p.x() + 1, p.y() + 2, p.z() + 1, 1.5f, c);
            double d = Math.sqrt(mc.player.squaredDistanceTo(cx, p.y(), cz));
            Projection.label(ctx, p.name() + " " + (d >= 1000 ? String.format("%.1fk", d / 1000) : (int) d + "m"), cx, p.y() + 2.5, cz, c);
            if (tracers.isOn()) Projection.tracer(ctx, sw / 2.0, sh / 2.0, cx, p.y() + 1, cz, 1f, ColorUtil.withAlpha(c, 170));
        }
    }
}
