package dev.nyx.module.render;

import dev.nyx.gui.Theme;
import dev.nyx.module.Category;
import dev.nyx.module.Module;
import dev.nyx.setting.BooleanSetting;
import dev.nyx.setting.ColorSetting;
import dev.nyx.setting.ModeSetting;
import dev.nyx.setting.NumberSetting;
import dev.nyx.util.ColorUtil;
import dev.nyx.util.Projection;
import net.minecraft.client.gui.DrawContext;
import net.minecraft.util.math.Vec3d;

import java.util.ArrayList;
import java.util.List;

/**
 * A glowing crescent ribbon sweeps through the air in front of you every time you swing.
 * Alternates direction like a combo; the ribbon is thick at the blade edge and fades out.
 */
public class SlashTrails extends Module {
    private final ModeSetting style = add(new ModeSetting("Style", "", "Crescent", "Crescent", "Double", "Thin"));
    private final NumberSetting reach = add(new NumberSetting("Distance", "How far in front of you", 1.6, 0.8, 3.0, 0.1));
    private final NumberSetting arc = add(new NumberSetting("Arc", "Degrees the slash covers", 140, 60, 220, 5));
    private final NumberSetting duration = add(new NumberSetting("Duration", "Milliseconds", 260, 120, 700, 10));
    private final NumberSetting thickness = add(new NumberSetting("Thickness", "", 4, 1, 10, 0.5));
    private final NumberSetting height = add(new NumberSetting("Height", "Up / down offset from your eyes", 0, -1, 1, 0.05));
    private final BooleanSetting randomTilt = add(new BooleanSetting("Random Tilt", "Every slash at a slightly different angle", true));
    private final BooleanSetting alternate = add(new BooleanSetting("Alternate", "Every other swing goes the other way", true));
    private final BooleanSetting useAccent = add(new BooleanSetting("Theme Color", "", true));
    private final ColorSetting color = add(new ColorSetting("Color", "", 0xFF7AD7FF)).visibleWhen(() -> !useAccent.isOn());

    private record Slash(Vec3d eye, float yaw, float pitch, boolean flip, float tilt, long start) {}
    private final List<Slash> slashes = new ArrayList<>();
    private boolean wasSwinging, flip;

    public SlashTrails() {
        super("SlashTrails", "Glowing crescent slashes when you swing", Category.RENDER);
    }

    @Override public boolean rendersWorld() { return true; }

    @Override
    public void onTick() {
        var p = mc.player;
        boolean sw = p.handSwinging;
        if (sw && !wasSwinging) {
            if (alternate.isOn()) flip = !flip;
            float tilt = randomTilt.isOn() ? (float) (Math.random() * 30 - 15) : 0;
            slashes.add(new Slash(p.getEyePos().add(0, height.get(), 0), p.getYaw(), p.getPitch(), flip, tilt, System.currentTimeMillis()));
            if (slashes.size() > 6) slashes.remove(0);
        }
        wasSwinging = sw;
    }

    @Override
    public void onWorldOverlay(DrawContext ctx, float td, int sw, int sh) {
        long now = System.currentTimeMillis(), life = duration.getInt();
        slashes.removeIf(s -> now - s.start() > life);
        int base = useAccent.isOn() ? Theme.accent() : color.get();
        boolean dbl = style.is("Double");
        float thick = (float) (style.is("Thin") ? thickness.get() * 0.4 : thickness.get());
        for (Slash s : slashes) {
            float t = (now - s.start()) / (float) life;
            float sweep = 1 - (1 - Math.min(1, t * 1.6f)) * (1 - Math.min(1, t * 1.6f)); // head moves fast, ease-out
            float fade = 1 - t;
            drawArc(ctx, s, sweep, fade, base, thick, 0);
            if (dbl) drawArc(ctx, s, sweep, fade * 0.6f, ColorUtil.blend(base, 0xFFFFFFFF, 0.5f), thick * 0.6f, 0.25);
        }
    }

    /** Crescent around the eye in the player's look frame (rolled by tilt). */
    private void drawArc(DrawContext ctx, Slash s, float sweep, float fade, int base, float thick, double offset) {
        double yaw = Math.toRadians(s.yaw()), pitch = Math.toRadians(s.pitch()), roll = Math.toRadians(s.tilt());
        // basis: forward, right, up
        Vec3d fwd = new Vec3d(-Math.sin(yaw) * Math.cos(pitch), -Math.sin(pitch), Math.cos(yaw) * Math.cos(pitch));
        Vec3d right = new Vec3d(-Math.cos(yaw), 0, -Math.sin(yaw));
        Vec3d up = right.crossProduct(fwd).normalize();
        Vec3d r2 = right.multiply(Math.cos(roll)).add(up.multiply(Math.sin(roll)));
        Vec3d u2 = up.multiply(Math.cos(roll)).subtract(right.multiply(Math.sin(roll)));

        double half = Math.toRadians(arc.get()) / 2, R = reach.get() + offset;
        int seg = 24;
        int head = Math.max(1, (int) (seg * sweep));
        Vec3d prev = null;
        for (int i = 0; i <= head; i++) {
            double k = i / (double) seg;
            double a = s.flip() ? half - k * 2 * half : -half + k * 2 * half;
            // crescent: slightly closer at the ends, a little drop in the middle
            double rr = R * (0.85 + 0.15 * Math.sin(k * Math.PI));
            Vec3d pt = s.eye().add(fwd.multiply(Math.cos(a) * rr)).add(r2.multiply(Math.sin(a) * rr))
                    .add(u2.multiply(-0.15 * Math.sin(k * Math.PI)));
            if (prev != null) {
                // tail (start of arc) is thin and faint, blade head bright and thick
                float tail = (float) i / head;
                int alpha = (int) (255 * fade * tail);
                int c = ColorUtil.withAlpha(ColorUtil.blend(base, 0xFFFFFFFF, tail * 0.35f), alpha);
                Projection.line3D(ctx, prev.x, prev.y, prev.z, pt.x, pt.y, pt.z, 0.5f + thick * tail * fade, c);
            }
            prev = pt;
        }
    }

    @Override protected void onDisable() { slashes.clear(); }
}
