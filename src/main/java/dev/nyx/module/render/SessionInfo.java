package dev.nyx.module.render;

import dev.nyx.gui.Theme;
import dev.nyx.module.Category;
import dev.nyx.module.Module;
import dev.nyx.setting.BooleanSetting;
import dev.nyx.setting.NumberSetting;
import net.minecraft.client.gui.DrawContext;
import net.minecraft.util.math.Vec3d;

/** Play time, distance travelled, current speed and deaths for this session. */
public class SessionInfo extends Module {
    private final NumberSetting xPos = add(new NumberSetting("X", "", 4, 0, 600, 1));
    private final dev.nyx.setting.BooleanSetting background = add(new dev.nyx.setting.BooleanSetting("Background", "Glass box behind the text", true));
    private final NumberSetting yPos = add(new NumberSetting("Y", "", 140, 0, 400, 1));
    private final BooleanSetting speed = add(new BooleanSetting("Speed", "Current speed in blocks/second", true));

    private long start;
    private double distance, currentSpeed;
    private int deaths;
    private Vec3d last;
    private boolean wasDead;
    private Object world;

    public SessionInfo() {
        super("SessionInfo", "Play time, distance and speed", Category.RENDER);
    }

    @Override
    protected void onEnable() { start = System.currentTimeMillis(); distance = 0; deaths = 0; last = null; }

    @Override
    public void onTick() {
        if (world != mc.world) { world = mc.world; last = null; } // teleports between worlds shouldn't count
        Vec3d now = new Vec3d(mc.player.getX(), mc.player.getY(), mc.player.getZ());
        if (last != null) {
            double d = Math.hypot(now.x - last.x, now.z - last.z);
            currentSpeed = d * 20;
            if (d < 20) distance += d; // ignore teleports
        }
        last = now;
        boolean dead = mc.player.isDead();
        if (dead && !wasDead) deaths++;
        wasDead = dead;
    }

    private String[] cached;
    private long nextUpdate;

    @Override
    public void onHud(DrawContext ctx, float td) {
        long now = System.currentTimeMillis();
        if (cached == null || now >= nextUpdate) { // strings rebuilt 4x per second, not every frame
            long s = (now - start) / 1000;
            cached = new String[]{
                    "Session " + String.format("%d:%02d:%02d", s / 3600, s / 60 % 60, s % 60),
                    "Travelled " + (distance >= 1000 ? String.format("%.2fk", distance / 1000) : (int) distance + "") + " blocks",
                    speed.isOn() ? String.format("Speed %.1f b/s", currentSpeed) : null,
                    "Deaths " + deaths};
            nextUpdate = now + 250;
        }
        HudText.box(ctx, xPos.getInt(), yPos.getInt(), background.isOn(), cached);
    }
}
