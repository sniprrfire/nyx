package dev.nyx.module.render;

import dev.nyx.gui.Theme;
import dev.nyx.module.Category;
import dev.nyx.module.Module;
import dev.nyx.setting.BooleanSetting;
import dev.nyx.setting.ColorSetting;
import dev.nyx.setting.NumberSetting;
import dev.nyx.util.ColorUtil;
import dev.nyx.util.Projection;
import net.minecraft.client.gui.DrawContext;
import net.minecraft.util.math.Vec3d;

import java.util.ArrayList;
import java.util.List;

/** Expanding, fading rings on the ground every time you jump. */
public class JumpCircles extends Module {
    private final NumberSetting radius = add(new NumberSetting("Radius", "Max ring size", 1.2, 0.5, 3.0, 0.1));
    private final NumberSetting duration = add(new NumberSetting("Duration", "Seconds a ring lasts", 1.0, 0.3, 3.0, 0.1));
    private final BooleanSetting useAccent = add(new BooleanSetting("Theme Color", "", true));
    private final ColorSetting color = add(new ColorSetting("Color", "", 0xFF8A5CFF)).visibleWhen(() -> !useAccent.isOn());

    private record Ring(Vec3d pos, long start) {}
    private final List<Ring> rings = new ArrayList<>();
    private boolean wasOnGround = true;

    public JumpCircles() {
        super("JumpCircles", "Rings on the ground when you jump", Category.RENDER);
    }

    @Override public boolean rendersWorld() { return true; }

    @Override
    public void onTick() {
        var p = mc.player;
        if (wasOnGround && !p.isOnGround() && p.getVelocity().y > 0.2)
            rings.add(new Ring(new Vec3d(p.getX(), Math.floor(p.getY() * 16) / 16 + 0.02, p.getZ()), System.currentTimeMillis()));
        wasOnGround = p.isOnGround();
        if (rings.size() > 16) rings.remove(0);
    }

    @Override
    public void onWorldOverlay(DrawContext ctx, float td, int sw, int sh) {
        long now = System.currentTimeMillis(), life = (long) (duration.get() * 1000);
        rings.removeIf(r -> now - r.start() > life);
        int base = useAccent.isOn() ? Theme.accent() : color.get();
        for (Ring r : rings) {
            float t = (now - r.start()) / (float) life;           // 0..1
            float ease = 1 - (1 - t) * (1 - t) * (1 - t);           // ease-out
            double rad = 0.2 + radius.get() * ease;
            int c = ColorUtil.withAlpha(base, (int) (255 * (1 - t)));
            int seg = 32;
            for (int i = 0; i < seg; i++) {
                double a0 = Math.PI * 2 * i / seg, a1 = Math.PI * 2 * (i + 1) / seg;
                Projection.line3D(ctx, r.pos().x + Math.cos(a0) * rad, r.pos().y, r.pos().z + Math.sin(a0) * rad,
                        r.pos().x + Math.cos(a1) * rad, r.pos().y, r.pos().z + Math.sin(a1) * rad, 1.5f, c);
            }
        }
    }

    @Override protected void onDisable() { rings.clear(); }
}
