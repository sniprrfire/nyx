package dev.nyx.gui.menu;

import dev.nyx.Nyx;
import dev.nyx.gui.Theme;
import dev.nyx.module.client.MainMenu;
import dev.nyx.util.Animation;
import dev.nyx.util.ColorUtil;
import net.minecraft.client.gui.Click;
import net.minecraft.client.gui.DrawContext;
import net.minecraft.client.gui.screen.Screen;
import net.minecraft.client.gui.screen.TitleScreen;
import net.minecraft.client.gui.screen.multiplayer.MultiplayerScreen;
import net.minecraft.client.gui.screen.option.OptionsScreen;
import net.minecraft.client.gui.screen.world.SelectWorldScreen;
import net.minecraft.text.Text;

import java.util.ArrayList;
import java.util.List;

/** Nyx main menu: animated background, logo, and custom animated buttons. */
public class NyxMainMenu extends Screen {
    private static final String[] TAGLINES = {
            "the night is young", "built different", "now with 100% more stars", "press right shift",
            "dark mode only", "certified moon enjoyer", "loading vibes...", "it's always night somewhere"
    };

    private record Btn(String label, Runnable action, Animation hover) {}

    private final List<Btn> buttons = new ArrayList<>();
    private final String tagline = TAGLINES[(int) (Math.random() * TAGLINES.length)];
    private long openedAt;

    public NyxMainMenu() {
        super(Text.literal("Nyx"));
    }

    @Override
    protected void init() {
        openedAt = System.currentTimeMillis();
        buttons.clear();
        buttons.add(new Btn("Singleplayer", () -> client.setScreen(new SelectWorldScreen(this)), new Animation(0)));
        buttons.add(new Btn("Multiplayer", () -> client.setScreen(new MultiplayerScreen(this)), new Animation(0)));
        buttons.add(new Btn("Options", () -> client.setScreen(new OptionsScreen(this, client.options)), new Animation(0)));
        buttons.add(new Btn("Vanilla Menu", () -> { MainMenu.skipOnce = true; client.setScreen(new TitleScreen()); }, new Animation(0)));
        buttons.add(new Btn("Quit", () -> client.scheduleStop(), new Animation(0)));
    }

    @Override public boolean shouldCloseOnEsc() { return false; }

    @Override
    public void renderBackground(DrawContext ctx, int mouseX, int mouseY, float delta) {
        NyxBackground.render(ctx, width, height);
    }

    private int bx() { return width / 2 - 70; }
    private int by(int i) { return height / 2 - 10 + i * 24; }

    @Override
    public void render(DrawContext ctx, int mx, int my, float delta) {
        super.render(ctx, mx, my, delta); // draws the background
        float intro = Math.min(1f, (System.currentTimeMillis() - openedAt) / 600f);
        float ease = 1 - (1 - intro) * (1 - intro);
        int alpha = (int) (255 * ease);

        int logoY = height / 2 - 92 + (int) ((1 - ease) * -20);
        NyxBackground.logo(ctx, "NYX", width / 2, logoY, 5f, alpha);
        String sub = tagline;
        ctx.drawText(textRenderer, sub, (width - textRenderer.getWidth(sub)) / 2, logoY + 46, ColorUtil.withAlpha(Theme.TEXT_DIM, alpha), false);

        float dt = 1 / 60f;
        for (int i = 0; i < buttons.size(); i++) {
            Btn b = buttons.get(i);
            int x = bx(), y = by(i) + (int) ((1 - ease) * 12 * (i + 1)), w = 140, h = 20;
            boolean hov = mx >= x && mx < x + w && my >= y && my < y + h;
            b.hover().setTarget(hov ? 1 : 0);
            float t = b.hover().update(dt, 14);
            int bg = ColorUtil.withAlpha(ColorUtil.blend(0xFF15151B, Theme.accent(y), t * 0.45f), (int) (210 * ease));
            ctx.fill(x, y, x + w, y + h, bg);
            ctx.fill(x, y, x + Math.max(1, Math.round(3 * t)), y + h, ColorUtil.withAlpha(Theme.accent(y), alpha)); // accent bar on hover
            int tc = ColorUtil.withAlpha(ColorUtil.blend(Theme.TEXT_DIM, 0xFFFFFFFF, t), alpha);
            String l = b.label();
            ctx.drawText(textRenderer, l, x + (w - textRenderer.getWidth(l)) / 2 + Math.round(t * 2), y + 6, tc, false);
        }

        var lic = dev.nyx.license.License.info();
        String left = "Nyx " + Nyx.VERSION + "  ·  Minecraft 1.21.11"
                + (dev.nyx.license.License.valid() && lic != null ? "  ·  " + lic.name() + " (" + dev.nyx.license.License.formatLeft() + ")" : "");
        ctx.drawText(textRenderer, left, 4, height - 12, ColorUtil.withAlpha(Theme.TEXT_DIM, alpha), false);
        String user = client.getSession().getUsername();
        ctx.drawText(textRenderer, user, width - textRenderer.getWidth(user) - 4, height - 12, ColorUtil.withAlpha(Theme.accent(), alpha), false);
    }

    @Override
    public boolean mouseClicked(Click click, boolean doubled) {
        if (click.button() == 0) {
            for (int i = 0; i < buttons.size(); i++) {
                int x = bx(), y = by(i);
                if (click.x() >= x && click.x() < x + 140 && click.y() >= y && click.y() < y + 20) {
                    buttons.get(i).action().run();
                    return true;
                }
            }
        }
        return super.mouseClicked(click, doubled);
    }
}
