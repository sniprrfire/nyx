package dev.nyx.module.render;

import dev.nyx.gui.Theme;
import dev.nyx.module.Category;
import dev.nyx.module.Module;
import dev.nyx.setting.BooleanSetting;
import dev.nyx.setting.NumberSetting;
import dev.nyx.util.Animation;
import dev.nyx.util.ColorUtil;
import net.minecraft.client.gui.DrawContext;
import net.minecraft.client.option.KeyBinding;

import java.util.ArrayDeque;

/** WASD / mouse / space overlay with clicks-per-second, with a smooth press animation. */
public class Keystrokes extends Module {
    private final NumberSetting xPos = add(new NumberSetting("X", "Distance from the left edge", 4, 0, 600, 1));
    private final NumberSetting yPos = add(new NumberSetting("Y", "Distance from the top edge", 60, 0, 400, 1));
    private final BooleanSetting mouse = add(new BooleanSetting("Mouse", "LMB / RMB with CPS", true));
    private final BooleanSetting space = add(new BooleanSetting("Space", "Space bar", true));
    private final BooleanSetting cps = add(new BooleanSetting("Show CPS", "Clicks per second on LMB / RMB", true)).visibleWhen(mouse::isOn);
    private final NumberSetting keySize = add(new NumberSetting("Key Size", "", 18, 12, 32, 1));
    private final NumberSetting gap = add(new NumberSetting("Gap", "Space between keys", 2, 0, 8, 1));
    private final dev.nyx.setting.ModeSetting pressColor = add(new dev.nyx.setting.ModeSetting("Pressed Color", "", "Theme", "Theme", "Custom"));
    private final dev.nyx.setting.ColorSetting customColor = add(new dev.nyx.setting.ColorSetting("Color", "Pressed key color", 0xFF7AD7FF)).visibleWhen(() -> pressColor.is("Custom"));
    private final BooleanSetting arrows = add(new BooleanSetting("Arrows", "Show \u2191\u2190\u2193\u2192 instead of WASD", false));

    private final Animation[] anim = {new Animation(0), new Animation(0), new Animation(0), new Animation(0),
            new Animation(0), new Animation(0), new Animation(0)};
    private final ArrayDeque<Long> lClicks = new ArrayDeque<>(), rClicks = new ArrayDeque<>();
    private boolean lWas, rWas;
    private long lastFrame;

    public Keystrokes() {
        super("Keystrokes", "Shows your movement keys and CPS", Category.RENDER);
    }

    @Override
    public void onHud(DrawContext ctx, float td) {
        long now = System.currentTimeMillis();
        float dt = lastFrame == 0 ? 0.016f : Math.min(0.1f, (now - lastFrame) / 1000f);
        lastFrame = now;

        boolean l = mc.options.attackKey.isPressed(), r = mc.options.useKey.isPressed();
        if (l && !lWas) lClicks.add(now);
        if (r && !rWas) rClicks.add(now);
        lWas = l; rWas = r;
        while (!lClicks.isEmpty() && now - lClicks.peekFirst() > 1000) lClicks.pollFirst();
        while (!rClicks.isEmpty() && now - rClicks.peekFirst() > 1000) rClicks.pollFirst();

        int x = xPos.getInt(), y = yPos.getInt(), k = keySize.getInt(), g = gap.getInt();
        boolean ar = arrows.isOn();
        key(ctx, 0, ar ? "\u2191" : "W", mc.options.forwardKey, x + k + g, y, k, k, dt);
        key(ctx, 1, ar ? "\u2190" : "A", mc.options.leftKey, x, y + k + g, k, k, dt);
        key(ctx, 2, ar ? "\u2193" : "S", mc.options.backKey, x + k + g, y + k + g, k, k, dt);
        key(ctx, 3, ar ? "\u2192" : "D", mc.options.rightKey, x + 2 * (k + g), y + k + g, k, k, dt);
        int row = y + 2 * (k + g);
        int full = 3 * k + 2 * g;
        if (mouse.isOn()) {
            int half = (full - g) / 2;
            key(ctx, 4, cps.isOn() ? "LMB " + lClicks.size() : "LMB", mc.options.attackKey, x, row, half, k, dt);
            key(ctx, 5, cps.isOn() ? "RMB " + rClicks.size() : "RMB", mc.options.useKey, x + half + g, row, half, k, dt);
            row += k + g;
        }
        int sp = Math.max(8, k * 11 / 18);
        if (space.isOn()) { key(ctx, 6, "——", mc.options.jumpKey, x, row, full, sp, dt); row += sp + g; }
        dev.nyx.gui.hud.HudElement.report(x, y, full, row - y - g);
    }

    private void key(DrawContext ctx, int i, String label, KeyBinding kb, int x, int y, int w, int h, float dt) {
        anim[i].setTarget(kb.isPressed() ? 1 : 0);
        int pc = pressColor.is("Custom") ? customColor.get() : Theme.accent(y), pc2 = pressColor.is("Custom") ? customColor.get() : Theme.accent(y + 20);
        float t = anim[i].update(dt, 18);
        if (Theme.glass() && Theme.gui().glassHud.isOn()) {
            float r = Math.min(Math.max(3, Theme.radius() * 0.75f), h / 2f);
            int top = ColorUtil.blend(Theme.glassTop() | 0xB0000000, ColorUtil.withAlpha(pc, 210), t);
            int bot = ColorUtil.blend(Theme.glassBottom() | 0xC8000000, ColorUtil.withAlpha(pc2, 190), t);
            if (t > 0.05f && Theme.glowOn()) dev.nyx.gui.RenderUtil.glow(ctx, x, y, w, h, r, ColorUtil.withAlpha(pc, (int) (200 * t)), 4);
            dev.nyx.gui.RenderUtil.roundRectGradient(ctx, x, y, w, h, r, top, bot);
            dev.nyx.gui.RenderUtil.roundOutline(ctx, x, y, w, h, r, 0.5f, Theme.glassBorder());
        } else {
            int bg = ColorUtil.blend(0x99101014, ColorUtil.withAlpha(pc, 200), t);
            ctx.fill(x, y, x + w, y + h, bg);
        }
        var font = mc.textRenderer;
        ctx.drawText(font, label, x + (w - font.getWidth(label)) / 2, y + (h - 8) / 2 + 1,
                ColorUtil.blend(Theme.TEXT, 0xFFFFFFFF, t), false);
    }
}
