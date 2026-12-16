package dev.nyx.license;

import dev.nyx.Nyx;
import net.fabricmc.loader.api.FabricLoader;

import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.security.KeyFactory;
import java.security.MessageDigest;
import java.security.PublicKey;
import java.security.Signature;
import java.security.spec.X509EncodedKeySpec;
import java.util.Base64;

/**
 * Offline license keys. A key looks like  NYX-<payload>.<signature>  (both base64url).
 * payload = "v1|name|issuedEpochSec|expiresEpochSec(0 = lifetime)|hwid or *|keyId"
 * The signature is Ed25519 over the payload bytes, made by keygen.bat with the private key.
 * The client only has the public key, so it can check keys but never create them.
 */
public final class License {
    public enum Status { VALID, NONE, MALFORMED, BAD_SIGNATURE, EXPIRED, WRONG_PC, REVOKED, CLOCK, NO_PUBLIC_KEY }

    public record Info(String name, long issued, long expires, String hwid, String id) {
        public boolean lifetime() { return expires == 0; }
    }

    private static final Path DIR = FabricLoader.getInstance().getConfigDir().resolve("nyx");
    private static final Path KEY_FILE = DIR.resolve("license.key");
    private static final Path SEEN_FILE = DIR.resolve("license.dat");

    private static Status status = Status.NONE;
    private static Info info;
    private static String hwid;
    private static long nextCheck;

    private License() {}

    // ---------------- public API ----------------

    public static boolean valid() { return status == Status.VALID; }
    public static Status status() { return status; }
    public static Info info() { return info; }

    /** Reads config/nyx/license.key at startup. */
    public static void init() {
        try {
            if (Files.exists(KEY_FILE)) check(Files.readString(KEY_FILE, StandardCharsets.UTF_8).trim(), false);
            else status = LicenseKeys.PUBLIC_KEY.isEmpty() ? Status.NO_PUBLIC_KEY : Status.NONE;
        } catch (Exception e) {
            status = Status.MALFORMED;
        }
        Nyx.LOGGER.info("[Nyx] License: {}", status);
    }

    /** Checks a key typed into the lock screen; saves it when it is valid. */
    public static Status activate(String key) {
        Status s = check(key == null ? "" : key.trim(), true);
        if (s == Status.VALID) {
            try {
                Files.createDirectories(DIR);
                Files.writeString(KEY_FILE, key.trim(), StandardCharsets.UTF_8);
            } catch (Exception e) { Nyx.LOGGER.error("Could not save license key", e); }
        }
        return s;
    }

    /** Forget the stored key (".license remove"). */
    public static void remove() {
        try { Files.deleteIfExists(KEY_FILE); } catch (Exception ignored) {}
        status = Status.NONE;
        info = null;
    }

    /** Called every tick; re-checks expiry about every 15 seconds. Returns true if the key just ran out. */
    public static boolean tickExpired() {
        if (status != Status.VALID) return false;
        long now = System.currentTimeMillis();
        if (now < nextCheck) return false;
        nextCheck = now + 15_000;
        long sec = now / 1000;
        rememberTime(sec);
        if (!info.lifetime() && sec >= info.expires()) {
            status = Status.EXPIRED;
            return true;
        }
        return false;
    }

    /** Seconds left, or -1 for lifetime keys. */
    public static long secondsLeft() {
        if (info == null) return 0;
        if (info.lifetime()) return -1;
        return Math.max(0, info.expires() - System.currentTimeMillis() / 1000);
    }

    public static String formatLeft() {
        long s = secondsLeft();
        if (s < 0) return "Lifetime";
        long d = s / 86400, h = s / 3600 % 24, m = s / 60 % 60;
        if (d > 0) return d + "d " + h + "h";
        if (h > 0) return h + "h " + m + "m";
        return m + "m " + (s % 60) + "s";
    }

    public static String message(Status s) {
        return switch (s) {
            case VALID -> "Key accepted";
            case NONE -> "Enter your Nyx key";
            case MALFORMED -> "That is not a Nyx key";
            case BAD_SIGNATURE -> "Invalid key (not signed by the Nyx owner)";
            case EXPIRED -> "This key has expired";
            case WRONG_PC -> "This key belongs to a different PC";
            case REVOKED -> "This key was revoked";
            case CLOCK -> "Your system clock looks wrong";
            case NO_PUBLIC_KEY -> "This build has no public key: run keygen.bat, then rebuild";
        };
    }

    /** This PC's hardware id, shown on the lock screen so the owner can make a PC-locked key. */
    public static String hwid() {
        if (hwid != null) return hwid;
        StringBuilder sb = new StringBuilder();
        sb.append(System.getProperty("user.name")).append('|')
          .append(System.getProperty("os.name")).append('|')
          .append(System.getProperty("os.arch")).append('|')
          .append(System.getenv("COMPUTERNAME")).append('|')
          .append(System.getenv("PROCESSOR_IDENTIFIER")).append('|')
          .append(System.getenv("NUMBER_OF_PROCESSORS")).append('|')
          .append(Runtime.getRuntime().availableProcessors());
        try {
            byte[] h = MessageDigest.getInstance("SHA-256").digest(sb.toString().getBytes(StandardCharsets.UTF_8));
            StringBuilder hex = new StringBuilder();
            for (int i = 0; i < 8; i++) {
                if (i > 0 && i % 2 == 0) hex.append('-');
                hex.append(String.format("%02X", h[i]));
            }
            hwid = hex.toString();
        } catch (Exception e) { hwid = "UNKNOWN"; }
        return hwid;
    }

    // ---------------- verification ----------------

    private static Status check(String key, boolean fromScreen) {
        Status s = verify(key);
        if (s == Status.VALID || !fromScreen) status = s;
        return s;
    }

    static Status verify(String key) {
        if (LicenseKeys.PUBLIC_KEY.isEmpty()) return Status.NO_PUBLIC_KEY;
        key = key.replaceAll("\\s+", "");
        if (!key.startsWith("NYX-") || key.indexOf('.') < 0) return Status.MALFORMED;
        String body = key.substring(4);
        int dot = body.lastIndexOf('.');
        byte[] payload, sig;
        try {
            payload = Base64.getUrlDecoder().decode(body.substring(0, dot));
            sig = Base64.getUrlDecoder().decode(body.substring(dot + 1));
        } catch (IllegalArgumentException e) { return Status.MALFORMED; }

        try {
            PublicKey pub = KeyFactory.getInstance("Ed25519")
                    .generatePublic(new X509EncodedKeySpec(Base64.getDecoder().decode(LicenseKeys.PUBLIC_KEY)));
            Signature v = Signature.getInstance("Ed25519");
            v.initVerify(pub);
            v.update(payload);
            if (!v.verify(sig)) return Status.BAD_SIGNATURE;
        } catch (Exception e) {
            return Status.BAD_SIGNATURE;
        }

        String[] f = new String(payload, StandardCharsets.UTF_8).split("\\|", -1);
        if (f.length != 6 || !f[0].equals("v1")) return Status.MALFORMED;
        Info in;
        try { in = new Info(f[1], Long.parseLong(f[2]), Long.parseLong(f[3]), f[4], f[5]); }
        catch (NumberFormatException e) { return Status.MALFORMED; }

        for (String r : LicenseKeys.REVOKED) if (r.equalsIgnoreCase(in.id())) return Status.REVOKED;
        if (!in.hwid().equals("*") && !in.hwid().equalsIgnoreCase(hwid())) return Status.WRONG_PC;
        long now = System.currentTimeMillis() / 1000;
        if (!in.lifetime() && now >= in.expires()) return Status.EXPIRED;
        // clock turned back a lot (to stretch a timed key)? allow 1 day of slack for time zones
        if (!in.lifetime() && now < lastSeen() - 86400) return Status.CLOCK;
        info = in;
        rememberTime(now);
        return Status.VALID;
    }

    private static long lastSeen() {
        try { return Long.parseLong(Files.readString(SEEN_FILE).trim()); } catch (Exception e) { return 0; }
    }

    private static void rememberTime(long now) {
        try {
            if (now > lastSeen()) { Files.createDirectories(DIR); Files.writeString(SEEN_FILE, Long.toString(now)); }
        } catch (Exception ignored) {}
    }
}
