package dev.nyx.module.combat;

import dev.nyx.module.Category;
import dev.nyx.module.Module;
import dev.nyx.setting.BooleanSetting;
import dev.nyx.setting.NumberSetting;
import dev.nyx.util.PlaceUtil;
import dev.nyx.util.TargetUtil;
import net.minecraft.entity.player.PlayerEntity;
import net.minecraft.item.Items;
import net.minecraft.util.math.BlockPos;

import java.util.ArrayList;
import java.util.List;

/** Places cobwebs on nearby enemies to slow them down. */
public class AutoWeb extends Module {
    private final NumberSetting range = add(new NumberSetting("Range", "", 4.5, 2, 6, 0.5));
    private final BooleanSetting head = add(new BooleanSetting("Head", "Also web their head block", false));
    private final NumberSetting delay = add(new NumberSetting("Delay", "Ticks between webs", 4, 0, 20, 1));

    private int timer;

    public AutoWeb() {
        super("AutoWeb", "Webs nearby enemies", Category.COMBAT);
    }

    @Override
    public void onTick() {
        if (timer > 0) { timer--; return; }
        int slot = PlaceUtil.findBlock(Items.COBWEB);
        if (slot == -1) return;
        double r2 = range.get() * range.get();
        for (PlayerEntity p : mc.world.getPlayers()) {
            if (!TargetUtil.isTarget(p, true, false, false) || p.squaredDistanceTo(mc.player) > r2) continue;
            BlockPos f = p.getBlockPos();
            List<BlockPos> todo = new ArrayList<>(2);
            todo.add(f);
            if (head.isOn()) todo.add(f.up());
            if (PlaceUtil.placeBatch(todo, slot, 1, true) > 0) { timer = delay.getInt(); return; }
        }
    }
}
