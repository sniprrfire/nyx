package dev.nyx.module.render;

import dev.nyx.module.Category;
import dev.nyx.module.Module;
import dev.nyx.setting.BooleanSetting;
import dev.nyx.setting.ColorSetting;
import dev.nyx.setting.ModeSetting;
import dev.nyx.setting.NumberSetting;
import dev.nyx.util.ColorUtil;
import dev.nyx.util.Friends;
import dev.nyx.util.Projection;
import dev.nyx.util.RenderOrigin;
import net.minecraft.client.gui.DrawContext;
import net.minecraft.entity.Entity;
import net.minecraft.entity.ItemEntity;
import net.minecraft.entity.decoration.ArmorStandEntity;
import net.minecraft.entity.decoration.ItemFrameEntity;
import net.minecraft.entity.mob.Monster;
import net.minecraft.entity.passive.AnimalEntity;
import net.minecraft.entity.player.PlayerEntity;
import net.minecraft.entity.vehicle.StorageMinecartEntity;
import net.minecraft.util.math.Box;
import net.minecraft.util.math.Vec3d;

/**
 * Entity ESP: 3D wireframe boxes and/or vanilla glow, plus tracers and name labels.
 * No range limit – everything the client has loaded is shown.
 */
public class ESP extends Module {
    public final ModeSetting mode = add(new ModeSetting("Mode", "3D Box, Glow outline or both", "3D Box", "3D Box", "Glow", "Both"));
    public final NumberSetting lineWidth = add(new NumberSetting("Line Width", "Box line thickness", 1.0, 0.5, 3.0, 0.25))
            .visibleWhen(() -> !mode.is("Glow"));
    public final BooleanSetting labels = add(new BooleanSetting("Labels", "Name + distance above players", true));

    public final BooleanSetting players = add(new BooleanSetting("Players", "Show players", true));
    public final BooleanSetting playerTracers = add(new BooleanSetting("Player Tracers", "", true)).visibleWhen(players::isOn);
    public final ColorSetting playerColor = add(new ColorSetting("Player Color", "", 0xFFFF5555)).visibleWhen(players::isOn);
    public final ColorSetting friendColor = add(new ColorSetting("Friend Color", "", 0xFF55FFFF)).visibleWhen(players::isOn);

    public final BooleanSetting hostiles = add(new BooleanSetting("Hostiles", "Show monsters", true));
    public final BooleanSetting hostileTracers = add(new BooleanSetting("Hostile Tracers", "", false)).visibleWhen(hostiles::isOn);
    public final ColorSetting hostileColor = add(new ColorSetting("Hostile Color", "", 0xFFFFAA00)).visibleWhen(hostiles::isOn);

    public final BooleanSetting passives = add(new BooleanSetting("Passives", "Show animals", false));
    public final BooleanSetting passiveTracers = add(new BooleanSetting("Passive Tracers", "", false)).visibleWhen(passives::isOn);
    public final ColorSetting passiveColor = add(new ColorSetting("Passive Color", "", 0xFF55FF55)).visibleWhen(passives::isOn);

    public final BooleanSetting items = add(new BooleanSetting("Items", "Show dropped items", false));
    public final BooleanSetting itemTracers = add(new BooleanSetting("Item Tracers", "", false)).visibleWhen(items::isOn);
    public final ColorSetting itemColor = add(new ColorSetting("Item Color", "", 0xFFFFFFFF)).visibleWhen(items::isOn);

    public final BooleanSetting baseEntities = add(new BooleanSetting("Base Entities", "Item frames, armor stands, storage minecarts", false));
    public final BooleanSetting baseTracers = add(new BooleanSetting("Base Tracers", "", false)).visibleWhen(baseEntities::isOn);
    public final ColorSetting baseColor = add(new ColorSetting("Base Color", "", 0xFFFFFF55)).visibleWhen(baseEntities::isOn);

    public final ModeSetting tracerOrigin = add(new ModeSetting("Tracer Origin", "Where tracers start", "Crosshair", "Crosshair", "Bottom", "Top"));
    public final NumberSetting tracerWidth = add(new NumberSetting("Tracer Width", "Line thickness", 1.0, 0.5, 3.0, 0.25));
    public final NumberSetting tracerAlpha = add(new NumberSetting("Tracer Alpha", "Line opacity", 200, 40, 255, 5));

    public ESP() {
        super("ESP", "Highlights entities through walls", Category.RENDER);
    }

    @Override
    public String getSuffix() { return mode.get(); }

    private static boolean isBaseEntity(Entity e) {
        return e instanceof ItemFrameEntity || e instanceof ArmorStandEntity || e instanceof StorageMinecartEntity;
    }

    private boolean typeEnabled(Entity e) {
        if (e == mc.player || !e.isAlive()) return false;
        if (e instanceof PlayerEntity) return players.isOn();
        if (e instanceof Monster) return hostiles.isOn();
        if (e instanceof AnimalEntity) return passives.isOn();
        if (e instanceof ItemEntity) return items.isOn();
        if (isBaseEntity(e)) return baseEntities.isOn();
        return false;
    }

    private boolean tracerEnabled(Entity e) {
        if (e instanceof PlayerEntity) return playerTracers.isOn();
        if (e instanceof Monster) return hostileTracers.isOn();
        if (e instanceof AnimalEntity) return passiveTracers.isOn();
        if (e instanceof ItemEntity) return itemTracers.isOn();
        if (isBaseEntity(e)) return baseTracers.isOn();
        return false;
    }

    /** Called from the outline mixin for every rendered entity each frame. */
    public boolean shouldOutline(Entity e) {
        return !mode.is("3D Box") && typeEnabled(e);
    }

    public int colorFor(Entity e) {
        if (e instanceof PlayerEntity p) return Friends.is(p) ? friendColor.get() : playerColor.get();
        if (e instanceof Monster) return hostileColor.get();
        if (e instanceof AnimalEntity) return passiveColor.get();
        if (e instanceof ItemEntity) return itemColor.get();
        if (isBaseEntity(e)) return baseColor.get();
        return -1;
    }

    public void render2D(DrawContext ctx, float td, int sw, int sh) {
        boolean boxes = !mode.is("Glow");
        double ox = sw / 2.0, oy = RenderOrigin.y(tracerOrigin, sh);
        float bw = lineWidth.getFloat(), tw = tracerWidth.getFloat();
        int alpha = tracerAlpha.getInt();

        for (Entity e : mc.world.getEntities()) {
            if (!typeEnabled(e)) continue;
            int color = colorFor(e);
            Vec3d lerp = e.getLerpedPos(td);
            Box b = e.getBoundingBox().offset(lerp.x - e.getX(), lerp.y - e.getY(), lerp.z - e.getZ());

            if (boxes) Projection.box3D(ctx, b, bw, color);
            if (tracerEnabled(e))
                Projection.tracer(ctx, ox, oy, lerp.x, lerp.y + e.getHeight() / 2, lerp.z, tw, ColorUtil.withAlpha(color, alpha));
            if (labels.isOn() && e instanceof PlayerEntity p) {
                int dist = (int) Math.sqrt(Projection.distanceSq(lerp.x, lerp.y, lerp.z));
                String text = p.getGameProfile().name() + " §7" + dist + "m §c" + (int) Math.ceil(p.getHealth() + p.getAbsorptionAmount()) + "❤";
                Projection.label(ctx, text, lerp.x, b.maxY + 0.3, lerp.z, color);
            }
        }
    }
}
