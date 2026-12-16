package dev.nyx.module.combat;

import dev.nyx.module.Category;
import dev.nyx.module.Module;
import dev.nyx.setting.BooleanSetting;
import dev.nyx.setting.NumberSetting;
import net.minecraft.block.Blocks;
import net.minecraft.entity.decoration.EndCrystalEntity;
import net.minecraft.item.Items;
import net.minecraft.util.Hand;
import net.minecraft.util.hit.BlockHitResult;
import net.minecraft.util.hit.EntityHitResult;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.math.Direction;

/** Crosshair-based crystal helper: places crystals on the obsidian/bedrock you look at and breaks crystals you look at. */
public class AutoCrystal extends Module {
    private final BooleanSetting place = add(new BooleanSetting("Place", "Place crystals on obsidian/bedrock", true));
    private final NumberSetting placeDelay = add(new NumberSetting("Place Delay", "Ticks between places", 1, 0, 10, 1)).visibleWhen(place::isOn);
    private final BooleanSetting breakCrystals = add(new BooleanSetting("Break", "Attack crystals you look at", true));
    private final NumberSetting breakDelay = add(new NumberSetting("Break Delay", "Ticks between breaks", 1, 0, 10, 1)).visibleWhen(breakCrystals::isOn);
    private final BooleanSetting autoSwitch = add(new BooleanSetting("Auto Switch", "Switch to crystals in hotbar", false));
    private final BooleanSetting onRightClick = add(new BooleanSetting("Hold Right Click", "Only place while holding use", true)).visibleWhen(place::isOn);

    private int placeTimer, breakTimer;

    public AutoCrystal() {
        super("AutoCrystal", "Places and breaks end crystals at your crosshair", Category.COMBAT);
    }

    @Override
    public void onTick() {
        if (mc.currentScreen != null) return;
        if (placeTimer > 0) placeTimer--;
        if (breakTimer > 0) breakTimer--;

        if (breakCrystals.isOn() && breakTimer == 0
                && mc.crosshairTarget instanceof EntityHitResult ehr && ehr.getEntity() instanceof EndCrystalEntity crystal) {
            mc.interactionManager.attackEntity(mc.player, crystal);
            mc.player.swingHand(Hand.MAIN_HAND);
            breakTimer = breakDelay.getInt();
            return;
        }

        if (!place.isOn() || placeTimer > 0) return;
        if (onRightClick.isOn() && !mc.options.useKey.isPressed()) return;
        if (!(mc.crosshairTarget instanceof BlockHitResult bhr)) return;

        BlockPos pos = bhr.getBlockPos();
        var state = mc.world.getBlockState(pos);
        if (!state.isOf(Blocks.OBSIDIAN) && !state.isOf(Blocks.BEDROCK)) return;
        if (!mc.world.getBlockState(pos.up()).isAir()) return;

        if (!mc.player.getMainHandStack().isOf(Items.END_CRYSTAL)) {
            if (!autoSwitch.isOn()) return;
            int slot = -1;
            for (int i = 0; i < 9; i++) if (mc.player.getInventory().getStack(i).isOf(Items.END_CRYSTAL)) { slot = i; break; }
            if (slot == -1) return;
            mc.player.getInventory().setSelectedSlot(slot);
        }

        BlockHitResult top = new BlockHitResult(bhr.getPos(), Direction.UP, pos, false);
        mc.interactionManager.interactBlock(mc.player, Hand.MAIN_HAND, top);
        mc.player.swingHand(Hand.MAIN_HAND);
        placeTimer = placeDelay.getInt();
    }
}
