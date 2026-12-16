package dev.nyx.module.render;

import dev.nyx.gui.Theme;
import dev.nyx.module.Category;
import dev.nyx.module.Module;
import dev.nyx.setting.BooleanSetting;
import dev.nyx.setting.ColorSetting;
import dev.nyx.setting.NumberSetting;
import dev.nyx.util.Projection;
import net.minecraft.client.gui.DrawContext;
import net.minecraft.util.hit.BlockHitResult;
import net.minecraft.util.hit.HitResult;
import net.minecraft.util.math.Box;

/** Colored, thicker outline on the block you're looking at (fits the block's real shape). */
public class BlockHighlight extends Module {
    private final NumberSetting width = add(new NumberSetting("Width", "Line thickness", 2, 1, 4, 0.5));
    private final BooleanSetting useAccent = add(new BooleanSetting("Theme Color", "", true));
    private final ColorSetting color = add(new ColorSetting("Color", "", 0xFFFFFFFF)).visibleWhen(() -> !useAccent.isOn());

    public BlockHighlight() {
        super("BlockHighlight", "Custom outline on the block you look at", Category.RENDER);
    }

    @Override public boolean rendersWorld() { return true; }

    @Override
    public void onWorldOverlay(DrawContext ctx, float td, int sw, int sh) {
        if (!(mc.crosshairTarget instanceof BlockHitResult bhr) || bhr.getType() != HitResult.Type.BLOCK) return;
        var pos = bhr.getBlockPos();
        var shape = mc.world.getBlockState(pos).getOutlineShape(mc.world, pos);
        if (shape.isEmpty()) return;
        Box b = shape.getBoundingBox().offset(pos).expand(0.002);
        Projection.box3D(ctx, b.minX, b.minY, b.minZ, b.maxX, b.maxY, b.maxZ, width.getFloat(),
                useAccent.isOn() ? Theme.accent() : color.get());
    }
}
