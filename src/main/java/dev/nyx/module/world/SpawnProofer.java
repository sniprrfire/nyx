package dev.nyx.module.world;

import dev.nyx.module.Category;
import dev.nyx.module.Module;
import dev.nyx.setting.BooleanSetting;
import dev.nyx.setting.NumberSetting;
import dev.nyx.util.PlaceUtil;
import dev.nyx.util.TargetUtil;
import net.minecraft.item.BlockItem;
import net.minecraft.registry.tag.ItemTags;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.math.Direction;
import net.minecraft.world.LightType;

import java.util.ArrayList;
import java.util.List;

/** Places slabs, buttons or carpets on every spot where hostile mobs could spawn (same check as LightOverlay). */
public class SpawnProofer extends Module {
    private final NumberSetting range = add(new NumberSetting("Range", "", 4.5, 1, 6, 0.5));
    private final BooleanSetting slabs = add(new BooleanSetting("Slabs", "", true));
    private final BooleanSetting buttons = add(new BooleanSetting("Buttons", "", true));
    private final BooleanSetting carpets = add(new BooleanSetting("Carpets", "", true));
    private final BooleanSetting nightToo = add(new BooleanSetting("Night Spots", "Also spots only dark at night", true));
    private final NumberSetting perTick = add(new NumberSetting("Blocks/Tick", "", 1, 1, 4, 1));

    public SpawnProofer() {
        super("SpawnProofer", "Spawn-proofs the area around you", Category.WORLD);
    }

    @Override
    public void onTick() {
        int slot = TargetUtil.findHotbar(s -> s.getItem() instanceof BlockItem
                && ((slabs.isOn() && s.isIn(ItemTags.SLABS)) || (buttons.isOn() && s.isIn(ItemTags.BUTTONS))
                || (carpets.isOn() && s.isIn(ItemTags.WOOL_CARPETS))));
        if (slot == -1) return;
        int r = (int) Math.ceil(range.get());
        double r2 = range.get() * range.get();
        var eye = mc.player.getEyePos();
        BlockPos c = mc.player.getBlockPos();
        List<BlockPos> todo = new ArrayList<>();
        for (int x = -r; x <= r; x++)
            for (int y = -r; y <= r; y++)
                for (int z = -r; z <= r; z++) {
                    BlockPos b = c.add(x, y, z);
                    if (b.toCenterPos().squaredDistanceTo(eye) > r2 || !spawnable(b)) continue;
                    todo.add(b);
                }
        PlaceUtil.placeBatch(todo, slot, perTick.getInt(), true);
    }

    private boolean spawnable(BlockPos p) {
        var w = mc.world;
        var st = w.getBlockState(p);
        if (!st.isAir()) return false;
        BlockPos below = p.down();
        if (!w.getBlockState(below).isSideSolidFullSquare(w, below, Direction.UP)) return false;
        if (w.getLightLevel(LightType.BLOCK, p) > 0) return false;
        return nightToo.isOn() || w.getLightLevel(LightType.SKY, p) <= 7;
    }
}
