package dev.nyx.module.render;

import dev.nyx.module.Category;
import dev.nyx.module.Module;
import dev.nyx.setting.BooleanSetting;
import dev.nyx.setting.ColorSetting;
import dev.nyx.setting.NumberSetting;
import dev.nyx.util.ColorUtil;
import dev.nyx.util.Projection;
import net.minecraft.block.entity.*;
import net.minecraft.client.gui.DrawContext;
import net.minecraft.util.math.BlockPos;
import net.minecraft.world.chunk.WorldChunk;

import java.util.ArrayList;
import java.util.List;

/**
 * Highlights storage blocks in every loaded chunk (no range limit).
 * Chunks are scanned on a timer, not every frame, so it stays cheap.
 */
public class StorageESP extends Module {
    private final BooleanSetting chests = add(new BooleanSetting("Chests", "Chests + trapped chests", true));
    private final ColorSetting chestColor = add(new ColorSetting("Chest Color", "", 0xFFFFAA33)).visibleWhen(chests::isOn);
    private final BooleanSetting enderChests = add(new BooleanSetting("Ender Chests", "", true));
    private final ColorSetting enderColor = add(new ColorSetting("Ender Color", "", 0xFFAA55FF)).visibleWhen(enderChests::isOn);
    private final BooleanSetting shulkers = add(new BooleanSetting("Shulkers", "Shulker boxes", true));
    private final ColorSetting shulkerColor = add(new ColorSetting("Shulker Color", "", 0xFFFF55FF)).visibleWhen(shulkers::isOn);
    private final BooleanSetting barrels = add(new BooleanSetting("Barrels", "", true));
    private final ColorSetting barrelColor = add(new ColorSetting("Barrel Color", "", 0xFFCC8844)).visibleWhen(barrels::isOn);
    private final BooleanSetting spawners = add(new BooleanSetting("Spawners", "Mob spawners", true));
    private final ColorSetting spawnerColor = add(new ColorSetting("Spawner Color", "", 0xFFFF3333)).visibleWhen(spawners::isOn);
    private final BooleanSetting other = add(new BooleanSetting("Other", "Furnaces, hoppers, dispensers, droppers", false));
    private final ColorSetting otherColor = add(new ColorSetting("Other Color", "", 0xFFAAAAAA)).visibleWhen(other::isOn);

    private final BooleanSetting tracers = add(new BooleanSetting("Tracers", "Lines to storage blocks", false));
    private final NumberSetting tracerWidth = add(new NumberSetting("Tracer Width", "", 1.0, 0.5, 3.0, 0.25)).visibleWhen(tracers::isOn);
    private final NumberSetting lineWidth = add(new NumberSetting("Line Width", "Box line thickness", 1.0, 0.5, 3.0, 0.25));
    private final NumberSetting scanDelay = add(new NumberSetting("Scan Delay", "Ticks between chunk scans", 20, 5, 100, 5));

    private record Target(BlockPos pos, int color) {}

    private List<Target> targets = new ArrayList<>();
    private int timer;

    public StorageESP() {
        super("StorageESP", "Highlights chests, shulkers, spawners...", Category.RENDER);
    }

    @Override
    public String getSuffix() { return String.valueOf(targets.size()); }

    @Override
    protected void onEnable() { timer = 0; }

    @Override
    protected void onDisable() { targets = new ArrayList<>(); }

    @Override
    public void onTick() {
        if (timer-- > 0) return;
        timer = scanDelay.getInt();

        List<Target> found = new ArrayList<>(targets.size() + 16);
        int radius = mc.options.getClampedViewDistance() + 1; // = every chunk the client can have loaded
        int pcx = mc.player.getChunkPos().x, pcz = mc.player.getChunkPos().z;
        var cm = mc.world.getChunkManager();
        for (int cx = pcx - radius; cx <= pcx + radius; cx++) {
            for (int cz = pcz - radius; cz <= pcz + radius; cz++) {
                WorldChunk chunk = cm.getWorldChunk(cx, cz);
                if (chunk == null) continue;
                for (BlockEntity be : chunk.getBlockEntities().values()) {
                    int c = colorFor(be);
                    if (c != 0) found.add(new Target(be.getPos(), c));
                }
            }
        }
        targets = found; // swap; the render thread only ever sees a finished list
    }

    private int colorFor(BlockEntity be) {
        if (be instanceof ShulkerBoxBlockEntity) return shulkers.isOn() ? shulkerColor.get() : 0;
        if (be instanceof EnderChestBlockEntity) return enderChests.isOn() ? enderColor.get() : 0;
        if (be instanceof ChestBlockEntity) return chests.isOn() ? chestColor.get() : 0; // includes trapped
        if (be instanceof BarrelBlockEntity) return barrels.isOn() ? barrelColor.get() : 0;
        if (be instanceof MobSpawnerBlockEntity) return spawners.isOn() ? spawnerColor.get() : 0;
        if (be instanceof AbstractFurnaceBlockEntity || be instanceof HopperBlockEntity || be instanceof DispenserBlockEntity)
            return other.isOn() ? otherColor.get() : 0; // DropperBlockEntity extends DispenserBlockEntity
        return 0;
    }

    public void render2D(DrawContext ctx, int sw, int sh) {
        List<Target> list = targets;
        float w = tracerWidth.getFloat(), lw = lineWidth.getFloat();
        for (int i = 0, n = list.size(); i < n; i++) {
            Target t = list.get(i);
            BlockPos p = t.pos();
            Projection.box3D(ctx, p.getX(), p.getY(), p.getZ(), p.getX() + 1, p.getY() + 1, p.getZ() + 1, lw, t.color());
            if (tracers.isOn())
                Projection.tracer(ctx, sw / 2.0, sh / 2.0, p.getX() + 0.5, p.getY() + 0.5, p.getZ() + 0.5, w, ColorUtil.withAlpha(t.color(), 200));
        }
    }
}
