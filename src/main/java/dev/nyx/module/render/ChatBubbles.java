package dev.nyx.module.render;

import dev.nyx.gui.RenderUtil;
import dev.nyx.gui.Theme;
import dev.nyx.module.Category;
import dev.nyx.module.Module;
import dev.nyx.setting.BooleanSetting;
import dev.nyx.setting.NumberSetting;
import dev.nyx.util.ColorUtil;
import dev.nyx.util.Projection;
import net.minecraft.client.gui.DrawContext;
import net.minecraft.entity.player.PlayerEntity;
import net.minecraft.util.math.Vec3d;

import java.util.Map;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;

/**
 * Glass speech bubbles above players' heads when they talk in chat. The sender is found
 * by matching chat lines like "<Name> hi", "Name: hi", "[Rank] Name » hi" against the
 * players around you. Bubbles pop in, float, then fade out.
 */
public class ChatBubbles extends Module {
    private final NumberSetting duration = add(new NumberSetting("Duration", "Seconds a bubble stays", 5, 1, 15, 0.5));
    private final NumberSetting maxWidth = add(new NumberSetting("Max Width", "Wrap long messages", 120, 60, 240, 5));
    private final NumberSetting range = add(new NumberSetting("Range", "Blocks", 48, 8, 128, 4));
    private final BooleanSetting self = add(new BooleanSetting("Self", "Bubble above you in third person", true));

    private record Bubble(String text, long start) {}
    private final Map<UUID, Bubble> bubbles = new ConcurrentHashMap<>();

    public ChatBubbles() {
        super("ChatBubbles", "Speech bubbles above players who chat", Category.RENDER);
    }

    @Override public boolean rendersWorld() { return true; }

    /** Called (render thread) for every chat line. */
    public void onChat(String raw) {
        if (mc.world == null) return;
        String line = raw.replaceAll("§.", "").trim();
        for (PlayerEntity p : mc.world.getPlayers()) {
            String name = p.getName().getString();
            int i = line.indexOf(name);
            if (i < 0 || i > 40) continue;
            // name must be a whole word followed by a chat separator
            if (i > 0 && Character.isLetterOrDigit(line.charAt(i - 1))) continue;
            String rest = line.substring(i + name.length());
            String msg = null;
            for (String sep : new String[]{"> ", ": ", " » ", " >> ", " -> ", "» ", " | "}) {
                if (rest.startsWith(sep)) { msg = rest.substring(sep.length()); break; }
            }
            if (msg == null || msg.isBlank()) continue;
            bubbles.put(p.getUuid(), new Bubble(msg.trim(), System.currentTimeMillis()));
            return;
        }
    }

    @Override
    public void onWorldOverlay(DrawContext ctx, float td, int sw, int sh) {
        if (bubbles.isEmpty()) return;
        long now = System.currentTimeMillis(), life = (long) (duration.get() * 1000);
        var font = mc.textRenderer;
        double r2 = range.get() * range.get();
        boolean firstPerson = mc.options.getPerspective().isFirstPerson();
        for (PlayerEntity p : mc.world.getPlayers()) {
            Bubble b = bubbles.get(p.getUuid());
            if (b == null) continue;
            long age = now - b.start();
            if (age > life) { bubbles.remove(p.getUuid()); continue; }
            if (p == mc.player && (!self.isOn() || firstPerson)) continue;
            if (p.squaredDistanceTo(mc.player) > r2) continue;

            float pop = Math.min(1f, age / 180f);
            float popS = 1 + 0.25f * (float) Math.sin(pop * Math.PI) * (1 - pop); // tiny overshoot
            float fade = age > life - 400 ? (life - age) / 400f : 1f;
            float floatUp = (float) Math.sin(age / 600.0) * 0.04f;

            Vec3d pos = p.getLerpedPos(td);
            if (!Projection.project(pos.x, pos.y + p.getHeight() + 0.75 + floatUp, pos.z)) continue;
            float x = (float) Projection.sx, y = (float) Projection.sy;

            var lines = font.wrapLines(net.minecraft.text.Text.literal(b.text()), maxWidth.getInt());
            if (lines.size() > 4) lines = lines.subList(0, 4);
            int w = 0;
            for (var l : lines) w = Math.max(w, font.getWidth(l));
            int h = lines.size() * 10 + 6;

            var m = ctx.getMatrices();
            m.pushMatrix();
            m.translate(x, y);
            float s = pop * popS;
            m.scale(s, s);
            float bx = -w / 2f - 5, by = -h - 5;
            int a = (int) (255 * fade);
            RenderUtil.shadow(ctx, bx, by, w + 10, h, 5, 5, (int) (90 * fade));
            RenderUtil.roundRectGradient(ctx, bx, by, w + 10, h, 5,
                    ColorUtil.withAlpha(Theme.glassTop() | 0xFF000000, (int) (210 * fade)),
                    ColorUtil.withAlpha(Theme.glassBottom() | 0xFF000000, (int) (230 * fade)));
            RenderUtil.roundOutline(ctx, bx, by, w + 10, h, 5, 0.75f, Theme.accent(0, (int) (200 * fade)));
            // tail
            int tail = ColorUtil.withAlpha(Theme.glassBottom() | 0xFF000000, (int) (230 * fade));
            for (int k = 0; k < 4; k++) ctx.fill(-3 + k, (int) (by + h + k), 3 - k, (int) (by + h + k + 1), tail);
            int ly = (int) by + 4;
            for (var l : lines) {
                ctx.drawText(font, l, (int) (-font.getWidth(l) / 2f), ly, ColorUtil.withAlpha(0xFFFFFFFF, Math.max(8, a)), false);
                ly += 10;
            }
            m.popMatrix();
        }
    }

    @Override protected void onDisable() { bubbles.clear(); }
}
