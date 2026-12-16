package dev.nyx.module.render;

import dev.nyx.gui.Theme;
import dev.nyx.module.Category;
import dev.nyx.module.Module;
import dev.nyx.setting.BooleanSetting;
import dev.nyx.setting.ColorSetting;
import dev.nyx.setting.ModeSetting;
import dev.nyx.setting.NumberSetting;
import net.minecraft.client.gui.DrawContext;

/** Custom crosshair (the vanilla one is hidden by InGameHudMixin while this is on). */
public class Crosshair extends Module {
    private final ModeSetting style = add(new ModeSetting("Style", "", "Cross", "Cross", "Dot", "Circle", "T"));
    private final NumberSetting size = add(new NumberSetting("Size", "Arm length", 4, 1, 12, 1));
    private final NumberSetting gap = add(new NumberSetting("Gap", "Space in the middle", 2, 0, 8, 1));
    private final NumberSetting thickness = add(new NumberSetting("Thickness", "", 1, 1, 3, 1));
    private final BooleanSetting useAccent = add(new BooleanSetting("Theme Color", "Use the GUI accent color", true));
    private final ColorSetting color = add(new ColorSetting("Color", "", 0xFFFFFFFF)).visibleWhen(() -> !useAccent.isOn());
    private final BooleanSetting outline = add(new BooleanSetting("Outline", "Black outline for contrast", true));
    private final BooleanSetting dynamic = add(new BooleanSetting("Dynamic", "Gap opens while moving", false));

    public Crosshair() {
        super("Crosshair", "Custom crosshair", Category.RENDER);
    }

    @Override
    public void onHud(DrawContext ctx, float td) {
        if (!mc.options.getPerspective().isFirstPerson()) return;
        int cx = ctx.getScaledWindowWidth() / 2, cy = ctx.getScaledWindowHeight() / 2;
        int c = useAccent.isOn() ? Theme.accent() : color.get();
        int s = size.getInt(), t = thickness.getInt();
        int g = gap.getInt() + (dynamic.isOn() && mc.player.getVelocity().horizontalLengthSquared() > 0.003 ? 2 : 0);
        int lo = -(t / 2), hi = lo + t; // centred thickness

        switch (style.get()) {
            case "Dot" -> rect(ctx, cx + lo, cy + lo, cx + hi + 1, cy + hi + 1, c);
            case "Circle" -> {
                int r = s + g;
                for (int a = 0; a < 360; a += 10) {
                    double rad = Math.toRadians(a);
                    int px = cx + (int) Math.round(Math.cos(rad) * r), py = cy + (int) Math.round(Math.sin(rad) * r);
                    rect(ctx, px, py, px + t, py + t, c);
                }
            }
            default -> {
                if (!style.is("T")) rect(ctx, cx + lo, cy - g - s, cx + hi, cy - g, c); // up
                rect(ctx, cx + lo, cy + g + 1, cx + hi, cy + g + 1 + s, c);                // down
                rect(ctx, cx - g - s, cy + lo, cx - g, cy + hi, c);                        // left
                rect(ctx, cx + g + 1, cy + lo, cx + g + 1 + s, cy + hi, c);                // right
            }
        }
    }

    private void rect(DrawContext ctx, int x1, int y1, int x2, int y2, int c) {
        if (outline.isOn()) ctx.fill(x1 - 1, y1 - 1, x2 + 1, y2 + 1, 0xC0000000);
        ctx.fill(x1, y1, x2, y2, c);
    }
}
