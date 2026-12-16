package dev.nyx.module.render;

import dev.nyx.gui.Theme;
import dev.nyx.module.Category;
import dev.nyx.module.Module;
import dev.nyx.setting.BooleanSetting;
import dev.nyx.setting.ModeSetting;
import net.minecraft.client.gui.DrawContext;
import net.minecraft.entity.effect.StatusEffectInstance;

import java.util.ArrayList;
import java.util.List;

/** Active potion effects with level and time left; blinks when about to run out. */
public class PotionHUD extends Module {
    private final ModeSetting corner = add(new ModeSetting("Position", "", "Bottom Right", "Bottom Right", "Bottom Left", "Top Left"));
    private final BooleanSetting colors = add(new BooleanSetting("Effect Colors", "Name in the effect's color", true));
    private final BooleanSetting bars = add(new BooleanSetting("Duration Bars", "A draining bar under each effect", true));
    /** Longest duration seen per effect, so bars drain from full. */
    private final java.util.Map<Object, Integer> maxDur = new java.util.HashMap<>();

    public PotionHUD() {
        super("PotionHUD", "Lists your active effects", Category.RENDER);
    }

    @Override
    public void onHud(DrawContext ctx, float td) {
        List<StatusEffectInstance> list = new ArrayList<>(mc.player.getStatusEffects());
        if (list.isEmpty()) return;
        list.sort((a, b) -> Integer.compare(b.getDuration(), a.getDuration()));
        var font = mc.textRenderer;
        int sw = ctx.getScaledWindowWidth(), sh = ctx.getScaledWindowHeight();
        boolean right = corner.is("Bottom Right"), top = corner.is("Top Left");
        int rowH = bars.isOn() ? 13 : 10;
        int y = top ? 6 : sh - 6 - list.size() * rowH - (right ? 0 : 50);
        maxDur.keySet().removeIf(k -> list.stream().noneMatch(e -> e.getEffectType() == k));

        // measure first so the glass box fits the widest line
        int maxW = 0;
        String[] lines = new String[list.size()];
        for (int i = 0; i < list.size(); i++) {
            var e = list.get(i);
            var type = e.getEffectType().value();
            lines[i] = type.getName().getString() + (e.getAmplifier() > 0 ? " " + roman(e.getAmplifier() + 1) : "")
                    + " §7" + (e.isInfinite() ? "∞" : fmt(e.getDuration()));
            maxW = Math.max(maxW, font.getWidth(lines[i]));
        }
        boolean glass = dev.nyx.gui.Theme.glass() && dev.nyx.gui.Theme.gui().glassHud.isOn();
        dev.nyx.gui.hud.HudElement.report((right ? sw - maxW - 4 : 4) - 5, y - 5, maxW + 10, list.size() * rowH + 7 - (bars.isOn() ? 3 : 0));
        if (glass) dev.nyx.gui.RenderUtil.hudBox(ctx, (right ? sw - maxW - 4 : 4) - 5, y - 5, maxW + 10, list.size() * rowH + 7 - (bars.isOn() ? 3 : 0));
        int idx = 0;
        for (StatusEffectInstance e : list) {
            var type = e.getEffectType().value();
            String line = lines[idx++];
            int x = right ? sw - maxW - 4 : 4;
            boolean blink = !e.isInfinite() && e.getDuration() < 200 && (System.currentTimeMillis() / 300) % 2 == 0;
            int col = colors.isOn() ? (0xFF000000 | type.getColor()) : Theme.TEXT;
            if (!blink) ctx.drawText(font, line, x, y, col, !glass);
            if (bars.isOn()) {
                int max = maxDur.merge(e.getEffectType(), e.getDuration(), Math::max);
                float pct = e.isInfinite() ? 1f : e.getDuration() / (float) Math.max(1, max);
                int bc = colors.isOn() ? (0xFF000000 | type.getColor()) : Theme.accent();
                dev.nyx.gui.RenderUtil.bar(ctx, x, y + 9, maxW, 2, pct, bc);
            }
            y += rowH;
        }
    }

    private static String fmt(int ticks) {
        int s = ticks / 20;
        return s >= 3600 ? String.format("%d:%02d:%02d", s / 3600, s / 60 % 60, s % 60) : String.format("%d:%02d", s / 60, s % 60);
    }

    private static String roman(int n) {
        return switch (n) { case 2 -> "II"; case 3 -> "III"; case 4 -> "IV"; case 5 -> "V"; default -> String.valueOf(n); };
    }
}
