package dev.nyx.util;

import com.google.gson.Gson;
import com.google.gson.GsonBuilder;
import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import dev.nyx.Nyx;
import net.fabricmc.loader.api.FabricLoader;

import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.HashMap;
import java.util.Map;

/**
 * DonutSMP overworld region grid, matching donut.auction/regions:
 * 9x9 squares of 50,000 blocks spanning -225k..225k on X and Z, numbered 1-81 left->right (X) and
 * top->bottom (Z), starting at -225k/-225k. Spawn (0,0) is region 41 (NA East).
 * The owning server region of every square is built in (from the donut.auction map); entries in
 * config/nyx/donut_regions.json or ".region set" override it if DonutSMP changes the layout.
 */
public final class DonutRegions {
    public static final int CELL = 50_000, HALF = 225_000, N = 9;

    /** SHARDS[row][col] = region number, row = Z (north->south), col = X (west->east). */
    public static final int[][] SHARDS = new int[N][N];
    static {
        for (int r = 0; r < N; r++) for (int c = 0; c < N; c++) SHARDS[r][c] = r * N + c + 1;
    }

    /** Built-in layout from donut.auction/regions, one letter per square, row by row.
     *  O = Oceania, W = NA West, E = NA East, A = Asia, G = EU West, C = EU Central. */
    private static final String[] LAYOUT = {
            "OWWWEEEEE", // 1-9
            "OWWWEEEEE", // 10-18
            "OWWWEEEEE", // 19-27
            "OOOWEEEEE", // 28-36
            "AAAAEEEEE", // 37-45
            "AGGCCCCCE", // 46-54
            "AGGCCCCCE", // 55-63
            "CGCCCCCCC", // 64-72
            "CGGGGGGCC", // 73-81
    };

    public enum Region {
        // colors match the donut.auction map
        NA_EAST("NA East", 0xFFDB5B26), NA_WEST("NA West", 0xFFE0A933), EU_CENTRAL("EU Central", 0xFF3A7BD5),
        EU_WEST("EU West", 0xFF3EA34C), ASIA("Asia", 0xFF7A4BD8), OCEANIA("Oceania", 0xFFD06262), UNKNOWN("Unknown", 0xFF5A5A66);

        public final String display;
        public final int color;
        Region(String d, int c) { display = d; color = c; }

        public static Region parse(String s) {
            String k = s.toLowerCase().replace("_", " ").replace("-", " ").trim();
            for (Region r : values()) if (r.display.toLowerCase().equals(k)) return r;
            return switch (k) {
                case "east", "na", "us east", "nae" -> NA_EAST;
                case "west", "us west", "naw" -> NA_WEST;
                case "eu", "europe", "central", "euc", "eu c" -> EU_CENTRAL;
                case "euw", "eu w" -> EU_WEST;
                case "oce", "oc", "australia" -> OCEANIA;
                case "as", "sea", "singapore" -> ASIA;
                case "unknown", "none", "?" -> UNKNOWN;
                default -> null;
            };
        }
    }

    private static final Map<Integer, Region> owner = new HashMap<>();
    private static final Map<Integer, Region> overrides = new HashMap<>();

    private static Region fromLetter(char ch) {
        return switch (ch) {
            case 'O' -> Region.OCEANIA; case 'W' -> Region.NA_WEST; case 'E' -> Region.NA_EAST;
            case 'A' -> Region.ASIA; case 'G' -> Region.EU_WEST; case 'C' -> Region.EU_CENTRAL;
            default -> Region.UNKNOWN;
        };
    }
    private static final Gson GSON = new GsonBuilder().setPrettyPrinting().create();
    private static boolean loaded;

    private DonutRegions() {}

    private static Path file() { return FabricLoader.getInstance().getConfigDir().resolve("nyx").resolve("donut_regions.json"); }

    /** Column (0-8) for a block X, or -1 outside the map. */
    public static int col(double x) { return inside(x) ? (int) Math.floor((x + HALF) / CELL) : -1; }
    public static int row(double z) { return inside(z) ? (int) Math.floor((z + HALF) / CELL) : -1; }
    private static boolean inside(double v) { return v >= -HALF && v < HALF; }

    public static int shardAt(double x, double z) {
        int c = col(x), r = row(z);
        return c < 0 || r < 0 ? -1 : SHARDS[r][c];
    }

    public static String square(int row, int col) { return (char) ('A' + col) + String.valueOf(row + 1); }

    /** {row, col} of a shard number, or null. */
    public static int[] find(int shard) {
        for (int r = 0; r < N; r++) for (int c = 0; c < N; c++) if (SHARDS[r][c] == shard) return new int[]{r, c};
        return null;
    }

    public static Region region(int shard) {
        ensureLoaded();
        return owner.getOrDefault(shard, Region.UNKNOWN);
    }

    /** Override one square (saved to the JSON). Setting it back to its built-in region removes the override. */
    public static void set(int shard, Region r) {
        ensureLoaded();
        Region builtIn = builtIn(shard);
        if (r == builtIn) overrides.remove(shard); else overrides.put(shard, r);
        owner.put(shard, r);
        save();
    }

    public static Region builtIn(int shard) {
        int i = shard - 1;
        return i < 0 || i >= N * N ? Region.UNKNOWN : fromLetter(LAYOUT[i / N].charAt(i % N));
    }

    public static int overrideCount() { ensureLoaded(); return overrides.size(); }

    public static int known() {
        ensureLoaded();
        int n = 0;
        for (Region r : owner.values()) if (r != Region.UNKNOWN) n++;
        return n;
    }

    private static void ensureLoaded() {
        if (loaded) return;
        loaded = true;
        owner.clear();
        overrides.clear();
        for (int i = 1; i <= N * N; i++) owner.put(i, builtIn(i));
        try {
            Path f = file();
            if (!Files.exists(f)) { save(); return; }
            JsonObject o = JsonParser.parseString(Files.readString(f, StandardCharsets.UTF_8)).getAsJsonObject();
            // files from 1.6 used donutmarket shard numbers – ignore them, the built-in map is complete now
            if (!o.has("version") || o.get("version").getAsInt() < 2) { save(); return; }
            JsonObject ov = o.has("overrides") ? o.getAsJsonObject("overrides") : new JsonObject();
            for (var e : ov.entrySet()) {
                try {
                    int n = Integer.parseInt(e.getKey());
                    Region r = Region.parse(e.getValue().getAsString());
                    if (r != null && n >= 1 && n <= N * N) { overrides.put(n, r); owner.put(n, r); }
                } catch (Exception ignored) {}
            }
        } catch (Exception e) {
            Nyx.LOGGER.warn("Could not read donut_regions.json", e);
        }
    }

    private static void save() {
        JsonObject root = new JsonObject();
        root.addProperty("version", 2);
        root.addProperty("_info", "Region numbers 1-81 as on donut.auction/regions. The full map is built in; "
                + "only put squares here that changed, e.g. \"41\": \"NA East\". In game: .region set <number|here> <region>");
        JsonObject ov = new JsonObject();
        for (var e : overrides.entrySet()) ov.addProperty(String.valueOf(e.getKey()), e.getValue().display);
        root.add("overrides", ov);
        try {
            Path f = file();
            Files.createDirectories(f.getParent());
            Files.writeString(f, GSON.toJson(root), StandardCharsets.UTF_8);
        } catch (Exception e) {
            Nyx.LOGGER.warn("Could not write donut_regions.json", e);
        }
    }

    /** Re-read the file (after editing it by hand). */
    public static void reload() { loaded = false; ensureLoaded(); }
}
