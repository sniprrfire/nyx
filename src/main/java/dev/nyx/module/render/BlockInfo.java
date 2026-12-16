package dev.nyx.module.render;

import dev.nyx.module.Category;
import dev.nyx.module.Module;
import dev.nyx.setting.BooleanSetting;
import dev.nyx.setting.NumberSetting;
import net.minecraft.client.gui.DrawContext;
import net.minecraft.entity.LivingEntity;
import net.minecraft.item.ItemStack;
import net.minecraft.util.hit.BlockHitResult;
import net.minecraft.util.hit.EntityHitResult;
import net.minecraft.util.hit.HitResult;

/** Glass box under the crosshair with what you're looking at: block name, position, hardness / entity health. */
public class BlockInfo extends Module {
    private final NumberSetting yOff = add(new NumberSetting("Y Offset", "Distance below the crosshair", 20, -200, 200, 2));
    private final BooleanSetting icon = add(new BooleanSetting("Icon", "Show the block as an item", true));
    private final BooleanSetting entities = add(new BooleanSetting("Entities", "Also show entities", true));

    private String[] lines;
    private ItemStack iconStack = ItemStack.EMPTY;

    public BlockInfo() {
        super("BlockInfo", "Info about what you're looking at", Category.RENDER);
    }

    @Override
    public void onTick() {
        lines = null;
        iconStack = ItemStack.EMPTY;
        HitResult hr = mc.crosshairTarget;
        if (hr instanceof BlockHitResult b && b.getType() == HitResult.Type.BLOCK) {
            var pos = b.getBlockPos();
            var st = mc.world.getBlockState(pos);
            float hard = st.getHardness(mc.world, pos);
            iconStack = new ItemStack(st.getBlock().asItem());
            lines = new String[]{st.getBlock().getName().getString(),
                    "Pos " + pos.getX() + " " + pos.getY() + " " + pos.getZ(),
                    "Hardness " + (hard < 0 ? "unbreakable" : String.format("%.1f", hard))};
        } else if (entities.isOn() && hr instanceof EntityHitResult e) {
            var en = e.getEntity();
            String hp = en instanceof LivingEntity l ? "Health " + String.format("%.1f / %.0f", l.getHealth(), l.getMaxHealth()) : null;
            lines = new String[]{en.getName().getString(), hp, "Distance " + String.format("%.1f", mc.player.distanceTo(en))};
        }
    }

    @Override
    public void onHud(DrawContext ctx, float td) {
        String[] l = lines;
        if (l == null) return;
        int[] m = HudText.measure(l);
        boolean showIcon = icon.isOn() && !iconStack.isEmpty();
        int w = m[0] + (showIcon ? 20 : 0);
        int x = (ctx.getScaledWindowWidth() - w) / 2, y = ctx.getScaledWindowHeight() / 2 + yOff.getInt();
        dev.nyx.gui.RenderUtil.hudBox(ctx, x - 5, y - 5, w + 10, Math.max(m[1], showIcon ? 16 : 0) + 7);
        if (showIcon) ctx.drawItem(iconStack, x, y + (m[1] - 16) / 2);
        HudText.box(ctx, x + (showIcon ? 20 : 0), y, false, l);
    }
}
