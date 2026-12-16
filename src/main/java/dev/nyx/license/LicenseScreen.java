package dev.nyx.license;

import dev.nyx.Nyx;
import dev.nyx.gui.RenderUtil;
import dev.nyx.gui.Theme;
import dev.nyx.gui.menu.NyxBackground;
import dev.nyx.util.Animation;
import dev.nyx.util.ColorUtil;
import net.minecraft.client.gui.Click;
import net.minecraft.client.gui.DrawContext;
import net.minecraft.client.gui.screen.Screen;
import net.minecraft.client.gui.screen.TitleScreen;
import net.minecraft.client.input.CharInput;
import net.minecraft.client.input.KeyInput;
import net.minecraft.text.Text;
import org.lwjgl.glfw.GLFW;

import java.util.ArrayList;
import java.util.List;

/**
 * Lock screen shown instead of the title screen until a valid Nyx key is entered.
 * Without a key every module stays off; "Play without Nyx" continues as plain Minecraft.
 */
public class LicenseScreen extends Screen {
    /** Pressed "Play without Nyx": don't show the lock screen again this session. */
    public static boolean skipped;

    private record Btn(String label, Runnable action, Animation hover) {}

    private final List<Btn> buttons = new ArrayList<>();
    private String input = "";
    private String msg;
    private boolean msgGood;
    private long openedAt, shakeAt = -1, successAt = -1, copiedAt = -1;

    public LicenseScreen() {
        super(Text.literal("Nyx License"));
        License.Status s = License.status();
        msg = s == License.Status.NONE ? null : License.message(s);
    }

    @Override public boolean shouldCloseOnEsc() { return false; }

    @Override
    protected void init() {
        openedAt = System.currentTimeMillis();
        buttons.clear();
        buttons.add(new Btn("Paste", () -> {
            String c = client.keyboard.getClipboard();
            if (c != null) input = c.trim().replaceAll("\\s+", "");
            if (input.length() > 400) input = input.substring(0, 400);
        }, new Animation(0)));
        buttons.add(new Btn("Activate", this::activate, new Animation(0)));
        buttons.add(new Btn("Copy HWID", () -> { client.keyboard.setClipboard(License.hwid()); copiedAt = System.currentTimeMillis(); }, new Animation(0)));
        buttons.add(new Btn("Play without Nyx", () -> { skipped = true; client.setScreen(new TitleScreen()); }, new Animation(0)));
        buttons.add(new Btn("Quit", () -> client.scheduleStop(), new Animation(0)));
    }

    private void activate() {
        License.Status s = License.activate(input);
        msg = License.message(s);
        msgGood = s == License.Status.VALID;
        if (msgGood) {
            successAt = System.currentTimeMillis();
            // bring back the modules the user had on before (they were blocked while locked)
            Nyx.onLicensed();
        } else shakeAt = System.currentTimeMillis();
    }

    @Override
    public void renderBackground(DrawContext ctx, int mouseX, int mouseY, float delta) {
        NyxBackground.render(ctx, width, height);
    }

    private int cardW() { return 300; }
    private int cardX() { return width / 2 - cardW() / 2; }
    private int cardY() { return height / 2 - 92; }
    // button layout: row 1 = Paste | Activate, row 2 = Copy HWID | Play without Nyx, row 3 = Quit
    private int[] btnRect(int i) {
        int x = cardX() + 14, y = cardY() + 104, w = (cardW() - 28 - 6) / 2, h = 18;
        return switch (i) {
            case 0 -> new int[]{x, y, w, h};
            case 1 -> new int[]{x + w + 6, y, w, h};
            case 2 -> new int[]{x, y + 24, w, h};
            case 3 -> new int[]{x + w + 6, y + 24, w, h};
            default -> new int[]{x, y + 48, w * 2 + 6, h};
        };
    }

    @Override
    public void render(DrawContext ctx, int mx, int my, float delta) {
        super.render(ctx, mx, my, delta);
        long now = System.currentTimeMillis();
        if (successAt > 0 && now - successAt > 900) { client.setScreen(new TitleScreen()); return; }

        float intro = Math.min(1f, (now - openedAt) / 500f);
        float ease = 1 - (1 - intro) * (1 - intro) * (1 - intro);
        int alpha = (int) (255 * ease);
        float shake = 0;
        if (shakeAt > 0 && now - shakeAt < 400) {
            float t = (now - shakeAt) / 400f;
            shake = (float) Math.sin(t * Math.PI * 8) * 7 * (1 - t);
        }

        var m = ctx.getMatrices();
        m.pushMatrix();
        m.translate(shake, (1 - ease) * 16);

        int x = cardX(), y = cardY(), w = cardW(), h = 180;
        NyxBackground.logo(ctx, "NYX", width / 2, y - 52, 4f, alpha);

        RenderUtil.shadow(ctx, x, y, w, h, 10, 14, (int) (140 * ease));
        RenderUtil.roundRectGradient(ctx, x, y, w, h, 10, ColorUtil.withAlpha(0xFF1A1A24, (int) (225 * ease)), ColorUtil.withAlpha(0xFF0E0E14, (int) (240 * ease)));
        RenderUtil.roundOutline(ctx, x, y, w, h, 10, 0.75f, Theme.accent(0, (int) (160 * ease)));
        RenderUtil.accentLine(ctx, x + 12, y, w - 24, 1, (int) (220 * ease));

        String title = "License required";
        ctx.drawText(textRenderer, title, x + 14, y + 12, ColorUtil.withAlpha(0xFFFFFFFF, alpha), false);
        ctx.drawText(textRenderer, "Paste the key you got from the Nyx owner.", x + 14, y + 25, ColorUtil.withAlpha(Theme.TEXT_DIM, alpha), false);

        // input box
        int ix = x + 14, iy = y + 42, iw = w - 28, ih = 20;
        boolean bad = shakeAt > 0 && now - shakeAt < 1200 && !msgGood;
        int border = msgGood ? 0xFF4DFF88 : bad ? 0xFFFF4D5E : Theme.accent(0, 200);
        RenderUtil.roundRect(ctx, ix, iy, iw, ih, 5, ColorUtil.withAlpha(0xFF07070B, (int) (230 * ease)));
        RenderUtil.roundOutline(ctx, ix, iy, iw, ih, 5, 0.75f, ColorUtil.withAlpha(border, alpha));
        String shown;
        if (input.isEmpty()) shown = "NYX-xxxxxxxx.xxxxxxxx";
        else {
            int max = iw - 14;
            shown = input;
            while (textRenderer.getWidth("..." + shown) > max && shown.length() > 1) shown = shown.substring(1);
            if (!shown.equals(input)) shown = "..." + shown;
        }
        boolean caret = (now / 500) % 2 == 0;
        ctx.drawText(textRenderer, shown + (caret && !input.isEmpty() ? "_" : ""), ix + 6, iy + 6,
                ColorUtil.withAlpha(input.isEmpty() ? 0xFF55556A : 0xFFFFFFFF, alpha), false);

        // status line
        if (msg != null) {
            int c = msgGood ? 0xFF4DFF88 : 0xFFFF6B78;
            String sm = (msgGood ? "✔ " : "✖ ") + msg;
            ctx.drawText(textRenderer, sm, x + 14, y + 68, ColorUtil.withAlpha(c, alpha), false);
        }
        String hw = "Your HWID: " + License.hwid() + (copiedAt > 0 && now - copiedAt < 1500 ? "  (copied!)" : "");
        ctx.drawText(textRenderer, hw, x + 14, y + 84, ColorUtil.withAlpha(Theme.TEXT_DIM, alpha), false);

        float dt = 1 / 60f;
        for (int i = 0; i < buttons.size(); i++) {
            Btn b = buttons.get(i);
            int[] r = btnRect(i);
            boolean hov = mx - shake >= r[0] && mx - shake < r[0] + r[2] && my >= r[1] && my < r[1] + r[3];
            b.hover().setTarget(hov ? 1 : 0);
            float t = b.hover().update(dt, 14);
            boolean primary = i == 1;
            int base = primary ? ColorUtil.blend(0xFF20202C, Theme.accent(r[1]), 0.55f) : 0xFF1C1C26;
            int bg = ColorUtil.withAlpha(ColorUtil.blend(base, Theme.accent(r[1]), t * 0.4f), (int) (230 * ease));
            RenderUtil.roundRect(ctx, r[0], r[1], r[2], r[3], 5, bg);
            if (t > 0.05f && Theme.gui().glow.isOn()) RenderUtil.glow(ctx, r[0], r[1], r[2], r[3], 5, Theme.accent(r[1], (int) (90 * t)), 5);
            int tc = ColorUtil.withAlpha(ColorUtil.blend(Theme.TEXT_DIM, 0xFFFFFFFF, primary ? 1 : t), alpha);
            ctx.drawText(textRenderer, b.label(), r[0] + (r[2] - textRenderer.getWidth(b.label())) / 2, r[1] + 5, tc, false);
        }
        m.popMatrix();

        // success: green flash over everything
        if (successAt > 0) {
            float t = Math.min(1f, (now - successAt) / 900f);
            ctx.fill(0, 0, width, height, ColorUtil.withAlpha(0xFF0B0B10, (int) (255 * t * t)));
            String ok = "Welcome, " + (License.info() != null ? License.info().name() : "") + "!";
            ctx.drawText(textRenderer, ok, (width - textRenderer.getWidth(ok)) / 2, height / 2 - 4, ColorUtil.withAlpha(0xFF4DFF88, (int) (255 * Math.min(1, t * 2))), false);
        }

        String left = "Nyx " + Nyx.VERSION;
        ctx.drawText(textRenderer, left, 4, height - 12, ColorUtil.withAlpha(Theme.TEXT_DIM, alpha), false);
    }

    @Override
    public boolean mouseClicked(Click click, boolean doubled) {
        if (click.button() == 0 && successAt < 0) {
            for (int i = 0; i < buttons.size(); i++) {
                int[] r = btnRect(i);
                if (click.x() >= r[0] && click.x() < r[0] + r[2] && click.y() >= r[1] && click.y() < r[1] + r[3]) {
                    buttons.get(i).action().run();
                    return true;
                }
            }
        }
        return super.mouseClicked(click, doubled);
    }

    @Override
    public boolean keyPressed(KeyInput in) {
        int key = in.key();
        boolean ctrl = (in.modifiers() & GLFW.GLFW_MOD_CONTROL) != 0;
        if (ctrl && key == GLFW.GLFW_KEY_V) { buttons.get(0).action().run(); return true; }
        if (key == GLFW.GLFW_KEY_BACKSPACE && !input.isEmpty()) {
            input = ctrl ? "" : input.substring(0, input.length() - 1);
            return true;
        }
        if (key == GLFW.GLFW_KEY_ENTER || key == GLFW.GLFW_KEY_KP_ENTER) { activate(); return true; }
        return super.keyPressed(in);
    }

    @Override
    public boolean charTyped(CharInput in) {
        int cp = in.codepoint();
        if (cp > 32 && cp < 127 && input.length() < 400) { input += Character.toString(cp); return true; }
        return super.charTyped(in);
    }
}
