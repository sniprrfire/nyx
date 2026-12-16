package dev.nyx.module.render;

import dev.nyx.module.Category;
import dev.nyx.module.Module;
import dev.nyx.setting.BooleanSetting;
import dev.nyx.setting.ColorSetting;
import dev.nyx.setting.NumberSetting;
import dev.nyx.util.Projection;
import net.minecraft.client.gui.DrawContext;
import net.minecraft.util.math.BlockPos;

import java.util.ArrayList;
import java.util.List;

/** Shows 1×1 "safe holes" for crystal PvP: green = all bedrock, yellow = mixed, red = all obsidian. */
public class HoleESP extends Module {
    private final NumberSetting range = add(new NumberSetting("Range", "Horizontal radius", 10, 3, 24, 1));
    private final NumberSetting vRange = add(new NumberSetting("Vertical", "Blocks up/down", 5, 2, 12, 1));
    private final NumberSetting height = add(new NumberSetting("Height", "Box height", 0.1, 0.0, 1.0, 0.05));
    private final BooleanSetting showObby = add(new BooleanSetting("Obsidian Holes", "", true));
    private final BooleanSetting showMixed = add(new BooleanSetting("Mixed Holes", "", true));
    private final ColorSetting bedrockColor = add(new ColorSetting("Bedrock Color", "", 0xFF40FF60));
    private final ColorSetting mixedColor = add(new ColorSetting("Mixed Color", "", 0xFFFFD040)).visibleWhen(showMixed::isOn);
    private final ColorSetting obbyColor = add(new ColorSetting("Obsidian Color", "", 0xFFFF4040)).visibleWhen(showObby::isOn);

    private record Hole(BlockPos pos, int color) {}

    private List<Hole> holes = new ArrayList<>();
    private int timer;

    public HoleESP() {
        super("HoleESP", "Highlights safe holes for crystal PvP", Category.RENDER);
    }

    @Override public boolean rendersWorld() { return true; }
    @Override public String getSuffix() { return String.valueOf(holes.size()); }

    @Override
    public void onTick() {
        if (--timer > 0) return;
        timer = 10;
        List<Hole> found = new ArrayList<>();
        BlockPos c = mc.player.getBlockPos();
        int r = range.getInt(), v = vRange.getInt();
        BlockPos.Mutable p = new BlockPos.Mutable();
        for (int x = -r; x <= r; x++)
            for (int z = -r; z <= r; z++)
                for (int y = -v; y <= v; y++) {
                    p.set(c.getX() + x, c.getY() + y, c.getZ() + z);
                    int type = dev.nyx.util.HoleUtil.holeType(p, true);
                    int color = switch (type) {
                        case 3 -> bedrockColor.get();
                        case 2 -> showMixed.isOn() ? mixedColor.get() : 0;
                        case 1 -> showObby.isOn() ? obbyColor.get() : 0;
                        default -> 0;
                    };
                    if (color != 0) found.add(new Hole(p.toImmutable(), color));
                }
        holes = found;
    }

    @Override
    public void onWorldOverlay(DrawContext ctx, float td, int sw, int sh) {
        double h = height.get();
        for (Hole hole : holes) {
            BlockPos p = hole.pos();
            Projection.box3D(ctx, p.getX(), p.getY(), p.getZ(), p.getX() + 1, p.getY() + h, p.getZ() + 1, 1.5f, hole.color());
        }
    }

    @Override protected void onDisable() { holes = new ArrayList<>(); }
}
