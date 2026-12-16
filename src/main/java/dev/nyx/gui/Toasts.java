package dev.nyx.gui;

import dev.nyx.Nyx;
import dev.nyx.module.Module;
import dev.nyx.module.client.Notifications;
import dev.nyx.util.ColorUtil;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.gui.DrawContext;

import java.util.ArrayList;
import java.util.List;

/** Glass toast notifications: slide in from the side, show a shrinking progress bar, slide out. */
public final class Toasts {
    private static final MinecraftClient mc = MinecraftClient.getInstance();

    private static final class Toast {
        final String title, sub;
        final int color;
        final long born;
        float y = -1; // smoothed stack position

        Toast(String title, String sub, int color) {
            this.title = title; this.sub = sub; this.color = color; this.born = System.currentTimeMillis();
        }
    }

    private static final List<Toast> toasts = new ArrayList<>();
    private static long lastFrame;
    /** Set while a profile loads so dozens of toggles don't flood the screen. */
    public static boolean muted;

    private Toasts() {}

    /** Always shown (Server Guard / config messages), even with the Notifications module off. */
    public static void pushForced(String title, String sub, int color) {
        toasts.removeIf(t -> t.title.equals(title));
        toasts.add(new Toast(title, sub, color));
        while (toasts.size() > 6) toasts.remove(0);
    }

    public static void push(String title, String sub, int color) {
        Notifications n = Nyx.modules() == null ? null : Nyx.modules().get(Notifications.class);
        if (n == null || !n.isEnabled()) return;
        // same module toggled again quickly: replace instead of stacking duplicates
        toasts.removeIf(t -> t.title.equals(title));
        toasts.add(new Toast(title, sub, color));
        while (toasts.size() > n.max()) toasts.remove(0);
    }

    /** Called from Module.setEnabled. */
    public static void onToggle(Module m, boolean on) {
        if (muted || !Nyx.ready() || mc.player == null || m instanceof Notifications) return;
        Notifications n = Nyx.modules().get(Notifications.class);
        if (n == null || !n.isEnabled() || !n.toggles()) return;
        if (m.getCategory() == dev.nyx.module.Category.CLIENT && !n.clientModules()) return;
        push(m.getName(), on ? "Enabled" : "Disabled", on ? 0xFF4DFF88 : 0xFFFF4D5E);
    }

    private static float easeOutBack(float t) {
        float c1 = 1.70158f, c3 = c1 + 1;
        return 1 + c3 * (float) Math.pow(t - 1, 3) + c1 * (float) Math.pow(t - 1, 2);
    }

    public static void render(DrawContext ctx) {
        if (toasts.isEmpty()) return;
        Notifications n = Nyx.modules().get(Notifications.class);
        if (n == null) return;
        long now = System.currentTimeMillis();
        float dt = lastFrame == 0 ? 0.016f : Math.min(0.1f, (now - lastFrame) / 1000f);
        lastFrame = now;
        long life = n.durationMs();
        var font = mc.textRenderer;
        int sw = ctx.getScaledWindowWidth(), sh = ctx.getScaledWindowHeight();
        boolean top = n.top();
        float h = 26, gap = 4, stackY = 0;

        for (int i = toasts.size() - 1; i >= 0; i--) {
            Toast t = toasts.get(i);
            long age = now - t.born;
            if (age > life + 400) { toasts.remove(i); continue; }
            // in: 0-300ms, out: last 300ms
            float in = Math.min(1f, age / 300f), out = age > life ? Math.min(1f, (age - life) / 300f) : 0f;
            float slide = easeOutBack(in) * (1 - out * out);
            String sub = t.sub;
            float w = Math.max(font.getWidth(t.title), font.getWidth(sub)) + 34;
            float x = sw - 6 - w * slide + (1 - slide) * 6;
            float targetY = top ? 6 + stackY : sh - 6 - h - stackY - 34;
            t.y = t.y < 0 ? targetY : t.y + (targetY - t.y) * (1 - (float) Math.exp(-14 * dt));
            float y = t.y;
            stackY += (h + gap) * (1 - out);

            RenderUtil.hudBox(ctx, x, y, w, h);
            // status dot with glow
            float cy = y + h / 2f;
            if (Theme.gui().glow.isOn()) RenderUtil.glow(ctx, x + 8, cy - 3, 6, 6, 3, t.color, 4);
            RenderUtil.circle(ctx, x + 11, cy, 3, t.color);
            ctx.drawText(font, t.title, (int) x + 20, (int) y + 4, 0xFFFFFFFF, false);
            ctx.drawText(font, sub, (int) x + 20, (int) y + 14, ColorUtil.withAlpha(t.color, 230), false);
            // time left
            float left = 1f - Math.min(1f, age / (float) life);
            if (left > 0) RenderUtil.roundRect(ctx, x + 4, y + h - 3, (w - 8) * left, 1.5f, 0.75f, Theme.accent((int) y, 220));
        }
    }
}
