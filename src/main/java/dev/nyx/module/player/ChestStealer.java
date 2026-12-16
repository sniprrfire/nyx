package dev.nyx.module.player;

import dev.nyx.module.Category;
import dev.nyx.module.Module;
import dev.nyx.setting.BooleanSetting;
import dev.nyx.setting.NumberSetting;
import net.minecraft.client.gui.screen.ingame.GenericContainerScreen;
import net.minecraft.client.gui.screen.ingame.ShulkerBoxScreen;
import net.minecraft.screen.ScreenHandler;
import net.minecraft.screen.slot.SlotActionType;

/** Shift-clicks everything out of an opened chest / barrel / shulker. */
public class ChestStealer extends Module {
    private final NumberSetting delay = add(new NumberSetting("Delay", "Ticks between items", 1, 0, 10, 1));
    private final BooleanSetting autoClose = add(new BooleanSetting("Auto Close", "Close the container when empty", true));

    private int timer;

    public ChestStealer() {
        super("ChestStealer", "Takes all items from containers", Category.PLAYER);
    }

    @Override
    public void onTick() {
        ScreenHandler handler;
        int size;
        if (mc.currentScreen instanceof GenericContainerScreen s) {
            handler = s.getScreenHandler();
            size = s.getScreenHandler().getRows() * 9;
        } else if (mc.currentScreen instanceof ShulkerBoxScreen s) {
            handler = s.getScreenHandler();
            size = 27;
        } else {
            timer = delay.getInt(); // small grace period after opening
            return;
        }

        if (timer > 0) { timer--; return; }
        for (int i = 0; i < size; i++) {
            if (!handler.getSlot(i).hasStack()) continue;
            mc.interactionManager.clickSlot(handler.syncId, i, 0, SlotActionType.QUICK_MOVE, mc.player);
            timer = delay.getInt();
            if (timer > 0) return; // delay 0 = take everything in one tick
        }
        if (autoClose.isOn() && isEmpty(handler, size)) mc.player.closeHandledScreen();
    }

    private static boolean isEmpty(ScreenHandler h, int size) {
        for (int i = 0; i < size; i++) if (h.getSlot(i).hasStack()) return false;
        return true;
    }
}
