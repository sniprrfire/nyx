package dev.nyx.module.render;

import dev.nyx.module.Category;
import dev.nyx.module.Module;
import dev.nyx.setting.BooleanSetting;
import dev.nyx.util.ColorUtil;
import dev.nyx.util.Projection;
import net.minecraft.client.gui.DrawContext;
import net.minecraft.entity.Entity;
import net.minecraft.entity.player.PlayerEntity;
import net.minecraft.util.math.BlockPos;

import java.util.HashMap;
import java.util.Map;

/** Shows blocks other players are mining, with a growing box and % (red → green as it nears breaking). */
public class BreakIndicators extends Module {
    private final BooleanSetting showName = add(new BooleanSetting("Names", "Who is mining it", true));
    private final BooleanSetting percent = add(new BooleanSetting("Percent", "", true));

    private record Entry(BlockPos pos, int progress, long time) {}

    private final Map<Integer, Entry> breaking = new HashMap<>();

    public BreakIndicators() {
        super("BreakIndicators", "Shows blocks others are breaking", Category.RENDER);
    }

    @Override public boolean rendersWorld() { return true; }

    /** Main thread, from ClientPlayNetworkHandlerMixin. progress 0-9, anything else = stopped. */
    public void onProgress(int entityId, BlockPos pos, int progress) {
        if (mc.player != null && entityId == mc.player.getId()) return;
        if (progress < 0 || progress > 9) breaking.remove(entityId);
        else breaking.put(entityId, new Entry(pos.toImmutable(), progress, System.currentTimeMillis()));
    }

    @Override
    public void onTick() {
        long now = System.currentTimeMillis();
        breaking.values().removeIf(e -> now - e.time() > 10_000 || mc.world.getBlockState(e.pos()).isAir());
    }

    @Override
    public void onWorldOverlay(DrawContext ctx, float td, int sw, int sh) {
        for (var en : breaking.entrySet()) {
            Entry e = en.getValue();
            float t = (e.progress() + 1) / 10f;
            double s = 0.5 * t;
            BlockPos b = e.pos();
            double cx = b.getX() + 0.5, cy = b.getY() + 0.5, cz = b.getZ() + 0.5;
            int col = ColorUtil.blend(0xFFFF4040, 0xFF40FF60, t);
            Projection.box3D(ctx, cx - s, cy - s, cz - s, cx + s, cy + s, cz + s, 1.5f, col);
            StringBuilder label = new StringBuilder();
            if (showName.isOn()) {
                Entity who = mc.world.getEntityById(en.getKey());
                if (who instanceof PlayerEntity p) label.append(p.getGameProfile().name());
            }
            if (percent.isOn()) label.append(label.isEmpty() ? "" : " ").append((int) (t * 100)).append('%');
            if (!label.isEmpty()) Projection.label(ctx, label.toString(), cx, b.getY() + 1.3, cz, col);
        }
    }

    @Override protected void onDisable() { breaking.clear(); }
}
