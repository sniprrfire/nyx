package dev.nyx.module.render;

import dev.nyx.gui.Theme;
import dev.nyx.module.Category;
import dev.nyx.module.Module;
import dev.nyx.setting.BooleanSetting;
import net.minecraft.client.gui.DrawContext;
import net.minecraft.entity.EquipmentSlot;
import net.minecraft.item.Items;
import net.minecraft.util.hit.HitResult;
import net.minecraft.util.math.Vec3d;
import net.minecraft.world.RaycastContext;

/** Elytra flight instruments: speed, altitude, height above ground, pitch, elytra durability and rockets left. */
public class FlightHUD extends Module {
    private final BooleanSetting onlyGliding = add(new BooleanSetting("Only Gliding", "Hide while not flying with an elytra", true));

    public FlightHUD() {
        super("FlightHUD", "Elytra speed, altitude and durability", Category.RENDER);
    }

    @Override
    public void onHud(DrawContext ctx, float td) {
        var p = mc.player;
        if (onlyGliding.isOn() && !p.isGliding()) return;
        var font = mc.textRenderer;
        int cx = ctx.getScaledWindowWidth() / 2, cy = ctx.getScaledWindowHeight() / 2;

        Vec3d v = p.getVelocity();
        double speed = v.length() * 20;
        Vec3d from = new Vec3d(p.getX(), p.getY(), p.getZ());
        var hit = mc.world.raycast(new RaycastContext(from, from.add(0, -256, 0), RaycastContext.ShapeType.COLLIDER,
                RaycastContext.FluidHandling.ANY, p));
        String ground = hit.getType() == HitResult.Type.MISS ? ">256" : String.valueOf((int) (p.getY() - hit.getPos().y));

        var chest = p.getEquippedStack(EquipmentSlot.CHEST);
        String dura = chest.isOf(Items.ELYTRA) && chest.isDamageable()
                ? (chest.getMaxDamage() - chest.getDamage()) * 100 / chest.getMaxDamage() + "%" : "-";
        int rockets = 0;
        var inv = p.getInventory();
        for (int i = 0; i < 36; i++) if (inv.getStack(i).isOf(Items.FIREWORK_ROCKET)) rockets += inv.getStack(i).getCount();
        if (p.getOffHandStack().isOf(Items.FIREWORK_ROCKET)) rockets += p.getOffHandStack().getCount();

        String left = String.format("%.1f b/s", speed), right = (int) p.getY() + " Y";
        ctx.drawText(font, left, cx - 40 - font.getWidth(left), cy - 4, Theme.TEXT, true);
        ctx.drawText(font, right, cx + 40, cy - 4, Theme.TEXT, true);
        String bottom = "Ground " + ground + "  ·  Pitch " + Math.round(p.getPitch()) + "°  ·  Elytra " + dura + "  ·  Rockets " + rockets;
        ctx.drawText(font, bottom, cx - font.getWidth(bottom) / 2, cy + 30, Theme.accent(), true);
        int fw = Math.max(80 + font.getWidth(left) * 2 + 10, font.getWidth(bottom));
        dev.nyx.gui.hud.HudElement.report(cx - fw / 2f - 2, cy - 32, fw + 4, 74);
        // vertical speed indicator
        double vs = v.y * 20;
        int bar = (int) Math.max(-30, Math.min(30, vs * 2));
        ctx.fill(cx + 34, cy, cx + 36, cy - bar, vs >= 0 ? 0xFF55FF77 : 0xFFFF5555);
    }
}
