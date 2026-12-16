package dev.nyx.module.render;

import dev.nyx.module.Category;
import dev.nyx.module.Module;
import dev.nyx.setting.BooleanSetting;
import dev.nyx.setting.ColorSetting;
import dev.nyx.setting.NumberSetting;
import dev.nyx.util.ColorUtil;
import dev.nyx.util.Projection;
import net.minecraft.client.gui.DrawContext;
import net.minecraft.entity.Entity;
import net.minecraft.entity.LivingEntity;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.concurrent.ThreadLocalRandom;

/** Floating numbers that pop out of entities when they take damage (or heal). */
public class DamageNumbers extends Module {
    private final NumberSetting range = add(new NumberSetting("Range", "", 24, 4, 64, 2));
    private final NumberSetting scale = add(new NumberSetting("Scale", "", 1.2, 0.5, 3, 0.1));
    private final BooleanSetting heals = add(new BooleanSetting("Heals", "Show healing too", true));
    private final BooleanSetting hearts = add(new BooleanSetting("Hearts", "Show as hearts (÷2) instead of HP", false));
    private final BooleanSetting onlyPlayers = add(new BooleanSetting("Only Players", "", false));
    private final ColorSetting damageColor = add(new ColorSetting("Damage Color", "", 0xFFFF4D5E));
    private final ColorSetting healColor = add(new ColorSetting("Heal Color", "", 0xFF4DFF88));

    private record Pop(double x, double y, double z, double vx, double vz, String text, int color, long born) {}

    private final Map<Integer, Float> lastHealth = new HashMap<>();
    private final List<Pop> pops = new ArrayList<>();

    public DamageNumbers() {
        super("DamageNumbers", "Floating damage numbers", Category.RENDER);
    }

    @Override public boolean rendersWorld() { return true; }

    @Override
    public void onTick() {
        double r2 = range.get() * range.get();
        var r = ThreadLocalRandom.current();
        Map<Integer, Float> seen = new HashMap<>();
        for (Entity e : mc.world.getEntities()) {
            if (!(e instanceof LivingEntity l) || e.squaredDistanceTo(mc.player) > r2) continue;
            if (onlyPlayers.isOn() && !(e instanceof net.minecraft.entity.player.PlayerEntity)) continue;
            float hp = l.getHealth() + l.getAbsorptionAmount();
            seen.put(e.getId(), hp);
            Float before = lastHealth.get(e.getId());
            if (before == null) continue;
            float diff = hp - before;
            if (Math.abs(diff) < 0.05f || (diff > 0 && !heals.isOn())) continue;
            float shown = hearts.isOn() ? Math.abs(diff) / 2f : Math.abs(diff);
            String t = (diff < 0 ? "-" : "+") + (shown % 1 == 0 ? String.valueOf((int) shown) : String.format("%.1f", shown));
            if (hearts.isOn()) t += "❤";
            pops.add(new Pop(e.getX() + r.nextDouble(-0.3, 0.3), e.getY() + e.getHeight() * 0.9, e.getZ() + r.nextDouble(-0.3, 0.3),
                    r.nextDouble(-0.6, 0.6), r.nextDouble(-0.6, 0.6), t, diff < 0 ? damageColor.get() : healColor.get(), System.currentTimeMillis()));
        }
        lastHealth.clear();
        lastHealth.putAll(seen);
        if (pops.size() > 200) pops.subList(0, pops.size() - 200).clear();
    }

    @Override
    public void onWorldOverlay(DrawContext ctx, float td, int sw, int sh) {
        long now = System.currentTimeMillis();
        pops.removeIf(p -> now - p.born() > 1200);
        var font = mc.textRenderer;
        var m = ctx.getMatrices();
        for (Pop p : pops) {
            float t = (now - p.born()) / 1200f;
            // rise with a little ease-out, drift sideways
            double up = 0.9 * (1 - (1 - t) * (1 - t));
            if (!Projection.project(p.x() + p.vx() * t * 0.5, p.y() + up, p.z() + p.vz() * t * 0.5)) continue;
            float pop = t < 0.12f ? 0.6f + t / 0.12f * 0.6f : 1.2f - Math.min(0.2f, (t - 0.12f));
            float s = (float) (scale.get() * pop * Math.max(0.35, Math.min(1.5, Projection.scale / 60)));
            int a = (int) (255 * (t < 0.7f ? 1 : 1 - (t - 0.7f) / 0.3f));
            m.pushMatrix();
            m.translate((float) Projection.sx, (float) Projection.sy);
            m.scale(s, s);
            ctx.drawText(font, p.text(), -font.getWidth(p.text()) / 2, -4, ColorUtil.withAlpha(p.color(), Math.max(4, a)), true);
            m.popMatrix();
        }
    }

    @Override protected void onDisable() { pops.clear(); lastHealth.clear(); }
}
