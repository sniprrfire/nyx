package dev.nyx.module.render;

import dev.nyx.gui.RenderUtil;
import dev.nyx.gui.Theme;
import dev.nyx.module.Category;
import dev.nyx.module.Module;
import dev.nyx.setting.BooleanSetting;
import dev.nyx.setting.ModeSetting;
import dev.nyx.setting.NumberSetting;
import dev.nyx.util.ColorUtil;
import dev.nyx.util.Friends;
import dev.nyx.util.Projection;
import net.minecraft.client.gui.DrawContext;
import net.minecraft.entity.EquipmentSlot;
import net.minecraft.entity.player.PlayerEntity;
import net.minecraft.item.ItemStack;
import net.minecraft.util.math.Vec3d;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;

/**
 * Nametags: a glass card with name, health (number / hearts / %), animated health bar with absorption,
 * ping, distance, gamemode and totem pops, plus armor + held items with durability bars and enchant
 * levels. Readable through walls, scales with distance if you want.
 */
public class Nametags extends Module {
    private static final EquipmentSlot[] SLOTS = {EquipmentSlot.MAINHAND, EquipmentSlot.HEAD, EquipmentSlot.CHEST,
            EquipmentSlot.LEGS, EquipmentSlot.FEET, EquipmentSlot.OFFHAND};

    // look
    private final ModeSetting style = add(new ModeSetting("Style", "", "Glass", "Glass", "Flat", "Minimal"));
    private final NumberSetting bgAlpha = add(new NumberSetting("Background", "Card opacity", 170, 40, 255, 5)).visibleWhen(() -> !style.is("Minimal"));
    private final NumberSetting scale = add(new NumberSetting("Scale", "", 1.0, 0.5, 2.0, 0.05));
    private final BooleanSetting distScale = add(new BooleanSetting("Distance Scaling", "Close tags bigger, far tags smaller (like real nametags)", false));
    private final BooleanSetting accentBorder = add(new BooleanSetting("Accent Border", "Theme-colored outline (friends always get one)", false)).visibleWhen(() -> style.is("Glass"));

    // info
    private final ModeSetting healthMode = add(new ModeSetting("Health", "", "Number", "Number", "Hearts", "Percent", "Off"));
    private final BooleanSetting healthBar = add(new BooleanSetting("Health Bar", "Animated bar under the name, gold = absorption", true));
    private final BooleanSetting ping = add(new BooleanSetting("Ping", "Colored by how laggy they are", true));
    private final BooleanSetting distance = add(new BooleanSetting("Distance", "", true));
    private final BooleanSetting gamemode = add(new BooleanSetting("Gamemode", "S / C / A / SP badge", false));
    private final BooleanSetting pops = add(new BooleanSetting("Totem Pops", "How many totems they used since their last death", true));

    // gear
    private final BooleanSetting items = add(new BooleanSetting("Items", "Armor and held items", true));
    private final ModeSetting durability = add(new ModeSetting("Durability", "", "Bar", "Bar", "Percent", "Off")).visibleWhen(items::isOn);
    private final BooleanSetting enchants = add(new BooleanSetting("Enchants", "Short enchant levels above each item (P4, S5, M...)", true)).visibleWhen(items::isOn);
    private final BooleanSetting heldName = add(new BooleanSetting("Held Item Name", "Name of the item in their hand", false));

    // who
    public final BooleanSetting hideVanilla = add(new BooleanSetting("Hide Vanilla", "Hide the normal Minecraft name above players", true));
    private final BooleanSetting self = add(new BooleanSetting("Self", "Your own tag in third person", false));
    private final NumberSetting range = add(new NumberSetting("Range", "Max distance (0 = unlimited)", 0, 0, 512, 16));

    private static final Map<UUID, Integer> popCount = new ConcurrentHashMap<>();
    private final Map<UUID, Float> shownHealth = new HashMap<>();
    private long lastFrame;

    public Nametags() {
        super("Nametags", "Glass nametags with health bar, ping, pops, gear and enchants", Category.RENDER);
    }

    @Override public boolean rendersWorld() { return true; }

    /** From the network mixin: entity status 35 = totem popped. */
    public static void onPop(PlayerEntity p) { popCount.merge(p.getUuid(), 1, Integer::sum); }

    @Override
    public void onWorldOverlay(DrawContext ctx, float td, int sw, int sh) {
        long now = System.currentTimeMillis();
        float dt = lastFrame == 0 ? 0.016f : Math.min(0.1f, (now - lastFrame) / 1000f);
        lastFrame = now;
        List<PlayerEntity> list = new ArrayList<>();
        double r2 = range.get() <= 0 ? Double.MAX_VALUE : range.get() * range.get();
        boolean thirdPerson = !mc.options.getPerspective().isFirstPerson();
        for (PlayerEntity p : mc.world.getPlayers()) {
            if (p.isDead() || p.getHealth() <= 0) { popCount.remove(p.getUuid()); continue; } // pops reset on death
            if (p == mc.player && !(self.isOn() && thirdPerson)) continue;
            if (p.isInvisible() && !p.isGlowing()) continue;
            if (p.squaredDistanceTo(mc.player) > r2) continue;
            list.add(p);
        }
        // far ones first so close tags are drawn on top
        list.sort((a, b) -> Double.compare(b.squaredDistanceTo(mc.player), a.squaredDistanceTo(mc.player)));
        for (PlayerEntity p : list) draw(ctx, p, td, dt);
    }

    private static int healthColor(float frac) {
        frac = Math.max(0, Math.min(1, frac));
        return frac > 0.5f ? ColorUtil.blend(0xFFFFE14D, 0xFF4DFF88, (frac - 0.5f) * 2) : ColorUtil.blend(0xFFFF4D5E, 0xFFFFE14D, frac * 2);
    }

    private static int pingColor(int ms) {
        return ms < 80 ? 0xFF4DFF88 : ms < 150 ? 0xFFFFE14D : ms < 300 ? 0xFFFFA040 : 0xFFFF4D5E;
    }

    private void draw(DrawContext ctx, PlayerEntity p, float td, float dt) {
        Vec3d pos = p.getLerpedPos(td);
        if (!Projection.project(pos.x, pos.y + p.getHeight() + 0.45, pos.z)) return;
        var font = mc.textRenderer;
        boolean friend = Friends.is(p);
        float max = Math.max(1, p.getMaxHealth());
        float hp = p.getHealth(), abs = p.getAbsorptionAmount();

        // --- line 1: name + health ---
        String name = p.getGameProfile().name();
        String hpText = switch (healthMode.get()) {
            case "Hearts" -> String.format("%.1f❤", (hp + abs) / 2f);
            case "Percent" -> Math.round(100 * hp / max) + "%";
            case "Off" -> null;
            default -> Integer.toString((int) Math.ceil(hp + abs));
        };
        int hpCol = abs > 0 ? 0xFFFFC94D : healthColor(hp / max);

        // --- line 2: small info ---
        List<String> infoParts = new ArrayList<>();
        List<Integer> infoCols = new ArrayList<>();
        net.minecraft.client.network.PlayerListEntry entry = mc.getNetworkHandler() == null ? null : mc.getNetworkHandler().getPlayerListEntry(p.getUuid());
        if (gamemode.isOn() && entry != null && entry.getGameMode() != null) {
            String gm = switch (entry.getGameMode()) { case CREATIVE -> "C"; case ADVENTURE -> "A"; case SPECTATOR -> "SP"; default -> "S"; };
            infoParts.add(gm); infoCols.add(0xFFB0B4C0);
        }
        if (ping.isOn() && entry != null) { infoParts.add(entry.getLatency() + "ms"); infoCols.add(pingColor(entry.getLatency())); }
        if (distance.isOn()) { infoParts.add((int) Math.sqrt(p.squaredDistanceTo(mc.player)) + "m"); infoCols.add(0xFFB0B4C0); }
        int popN = popCount.getOrDefault(p.getUuid(), 0);
        if (pops.isOn() && popN > 0) { infoParts.add("-" + popN + " totem" + (popN == 1 ? "" : "s")); infoCols.add(0xFFFFB347); }

        int nameW = font.getWidth(name) + (hpText != null ? font.getWidth(" " + hpText) : 0);
        int infoW = 0;
        for (String s : infoParts) infoW += font.getWidth(s) + 6;
        float infoScale = 0.75f;
        int w = (int) Math.max(nameW, infoW * infoScale) + 10;
        boolean hasInfo = !infoParts.isEmpty();
        int h = 13 + (healthBar.isOn() ? 4 : 0) + (hasInfo ? 8 : 0);

        float s = scale.getFloat();
        if (distScale.isOn()) {
            double d = Math.sqrt(p.squaredDistanceTo(mc.player));
            s *= (float) Math.max(0.55, Math.min(1.6, 9.0 / Math.max(4, d) + 0.45));
        }
        var m = ctx.getMatrices();
        m.pushMatrix();
        m.translate((float) Projection.sx, (float) Projection.sy);
        m.scale(s, s);

        float x0 = -w / 2f, y0 = -h;
        int a = bgAlpha.getInt();
        switch (style.get()) {
            case "Glass" -> {
                RenderUtil.roundRectGradient(ctx, x0, y0, w, h, 4,
                        ColorUtil.withAlpha(ColorUtil.blend(0xFF1A1A24, 0xFFFFFFFF, 0.04f), a), ColorUtil.withAlpha(0xFF0B0B10, Math.min(255, a + 20)));
                int border = friend ? Theme.accent(0, 230) : accentBorder.isOn() ? Theme.accent(0, 160) : 0x30FFFFFF;
                RenderUtil.roundOutline(ctx, x0, y0, w, h, 4, friend ? 1f : 0.5f, border);
            }
            case "Flat" -> {
                ctx.fill((int) x0, (int) y0, (int) (x0 + w), 0, ColorUtil.withAlpha(0xFF000000, a));
                if (friend) ctx.fill((int) x0, (int) y0, (int) (x0 + w), (int) y0 + 1, Theme.accent());
            }
            default -> {}
        }
        boolean shadow = style.is("Minimal");
        int tx = (int) (-nameW / 2f), ty = (int) y0 + 3;
        ctx.drawText(font, name, tx, ty, friend ? Theme.accent() : 0xFFFFFFFF, shadow);
        if (hpText != null) ctx.drawText(font, " " + hpText, tx + font.getWidth(name), ty, hpCol, shadow);
        int cy = ty + 10;

        if (healthBar.isOn()) {
            UUID id = p.getUuid();
            float target = hp / max;
            float cur = shownHealth.getOrDefault(id, target);
            cur += (target - cur) * (1 - (float) Math.exp(-10 * dt));
            shownHealth.put(id, cur);
            float bx = x0 + 4, bw = w - 8;
            RenderUtil.roundRect(ctx, bx, cy, bw, 2.5f, 1.25f, 0x50FFFFFF);
            // lost-health "ghost" (white) shrinking behind the real bar
            if (cur > target) RenderUtil.roundRect(ctx, bx, cy, bw * Math.min(1, cur), 2.5f, 1.25f, 0xB0FFFFFF);
            RenderUtil.roundRect(ctx, bx, cy, bw * Math.min(1, target), 2.5f, 1.25f, healthColor(target));
            if (abs > 0) RenderUtil.roundRect(ctx, bx, cy, bw * Math.min(1, abs / max), 2.5f, 1.25f, 0xE0FFC94D);
            cy += 4;
        }
        if (hasInfo) {
            m.pushMatrix();
            m.translate(0, cy);
            m.scale(infoScale, infoScale);
            int ix = -infoW / 2;
            for (int i = 0; i < infoParts.size(); i++) {
                ctx.drawText(font, infoParts.get(i), ix, 0, infoCols.get(i), shadow);
                ix += font.getWidth(infoParts.get(i)) + 6;
            }
            m.popMatrix();
        }

        // --- gear above the card ---
        float gy = y0 - 19;
        if (heldName.isOn() && !p.getMainHandStack().isEmpty()) {
            String hn = p.getMainHandStack().getName().getString();
            m.pushMatrix();
            m.translate(0, gy - (items.isOn() ? 10 : -8));
            m.scale(0.75f, 0.75f);
            ctx.drawText(font, hn, -font.getWidth(hn) / 2, 0, 0xFFE0E0E8, true);
            m.popMatrix();
        }
        if (items.isOn()) drawGear(ctx, p, gy);
        m.popMatrix();
    }

    private void drawGear(DrawContext ctx, PlayerEntity p, float gy) {
        var font = mc.textRenderer;
        var m = ctx.getMatrices();
        List<ItemStack> gear = new ArrayList<>(6);
        for (EquipmentSlot slot : SLOTS) {
            ItemStack st = p.getEquippedStack(slot);
            if (!st.isEmpty()) gear.add(st);
        }
        int x = -gear.size() * 9, y = (int) gy;
        for (ItemStack st : gear) {
            ctx.drawItem(st, x, y);
            if (st.getCount() > 1) {
                String c = Integer.toString(st.getCount());
                ctx.drawText(font, c, x + 17 - font.getWidth(c), y + 9, 0xFFFFFFFF, true);
            }
            if (st.isDamageable() && st.getMaxDamage() > 0 && !durability.is("Off")) {
                float frac = (st.getMaxDamage() - st.getDamage()) / (float) st.getMaxDamage();
                int col = healthColor(frac);
                if (durability.is("Bar")) {
                    ctx.fill(x + 2, y + 16, x + 16, y + 17, 0xA0000000);
                    ctx.fill(x + 2, y + 16, x + 2 + Math.round(14 * frac), y + 17, col);
                } else {
                    String d = Math.round(frac * 100) + "%";
                    m.pushMatrix();
                    m.translate(x + 8, y + 17);
                    m.scale(0.55f, 0.55f);
                    ctx.drawText(font, d, -font.getWidth(d) / 2, 0, col, true);
                    m.popMatrix();
                }
            }
            if (enchants.isOn()) {
                List<String> ench = enchantTags(st);
                int ey = y - 5;
                for (int i = ench.size() - 1; i >= 0; i--) {
                    m.pushMatrix();
                    m.translate(x + 8, ey);
                    m.scale(0.5f, 0.5f);
                    String e = ench.get(i);
                    boolean curse = e.startsWith("!");
                    if (curse) e = e.substring(1);
                    ctx.drawText(font, e, -font.getWidth(e) / 2, 0, curse ? 0xFFFF6B78 : 0xFFC9A8FF, true);
                    m.popMatrix();
                    ey -= 5;
                }
            }
            x += 18;
        }
    }

    private static final Map<String, String> SHORT = Map.ofEntries(
            Map.entry("protection", "P"), Map.entry("blast_protection", "BP"), Map.entry("fire_protection", "FP"),
            Map.entry("projectile_protection", "PP"), Map.entry("sharpness", "S"), Map.entry("unbreaking", "U"),
            Map.entry("mending", "M"), Map.entry("efficiency", "E"), Map.entry("fortune", "F"), Map.entry("silk_touch", "ST"),
            Map.entry("fire_aspect", "FA"), Map.entry("knockback", "K"), Map.entry("looting", "L"), Map.entry("feather_falling", "FF"),
            Map.entry("thorns", "T"), Map.entry("power", "Pw"), Map.entry("punch", "Pu"), Map.entry("flame", "Fl"),
            Map.entry("infinity", "I"), Map.entry("density", "D"), Map.entry("breach", "Br"), Map.entry("wind_burst", "WB"),
            Map.entry("sweeping_edge", "SE"), Map.entry("depth_strider", "DS"), Map.entry("swift_sneak", "SS"),
            Map.entry("soul_speed", "SoS"), Map.entry("respiration", "R"), Map.entry("aqua_affinity", "AA"),
            Map.entry("smite", "Sm"), Map.entry("bane_of_arthropods", "BA"), Map.entry("loyalty", "Lo"),
            Map.entry("riptide", "Ri"), Map.entry("channeling", "Ch"), Map.entry("impaling", "Im"),
            Map.entry("multishot", "MS"), Map.entry("piercing", "Pi"), Map.entry("quick_charge", "QC"), Map.entry("lunge", "Lu"));

    /** Up to 3 short tags like "P4", "U3", "M". Curses get a marker (shown red). */
    private static List<String> enchantTags(ItemStack st) {
        List<String> out = new ArrayList<>(3);
        for (var e : st.getEnchantments().getEnchantmentEntries()) {
            String path = e.getKey().getKey().map(k -> k.getValue().getPath()).orElse("?");
            int lvl = e.getIntValue();
            boolean curse = path.endsWith("_curse");
            String tag = curse ? "!" + (path.startsWith("binding") ? "Bind" : "Van")
                    : SHORT.getOrDefault(path, path.length() > 2 ? Character.toUpperCase(path.charAt(0)) + path.substring(1, 2) : path)
                      + (lvl > 1 ? Integer.toString(lvl) : "");
            out.add(tag);
            if (out.size() == 3) break;
        }
        return out;
    }

    @Override protected void onDisable() { shownHealth.clear(); }
}
