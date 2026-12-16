package dev.nyx.util;

import net.minecraft.client.MinecraftClient;
import net.minecraft.entity.Entity;
import net.minecraft.entity.LivingEntity;
import net.minecraft.entity.mob.Monster;
import net.minecraft.entity.passive.AnimalEntity;
import net.minecraft.entity.player.PlayerEntity;
import net.minecraft.util.math.MathHelper;
import net.minecraft.util.math.Vec3d;

/** Shared target filtering + rotation math for combat modules. */
public final class TargetUtil {
    private TargetUtil() {}

    public static boolean isTarget(Entity e, boolean players, boolean hostiles, boolean passives) {
        MinecraftClient mc = MinecraftClient.getInstance();
        if (e == mc.player || !(e instanceof LivingEntity l) || !l.isAlive() || l.isDead()) return false;
        if (e instanceof PlayerEntity p) return players && !p.isSpectator() && !p.isCreative() && !Friends.is(p) && !dev.nyx.module.combat.AntiBot.isBot(p);
        if (e instanceof Monster) return hostiles;
        if (e instanceof AnimalEntity) return passives;
        return false;
    }

    /** {yaw, pitch} the player would need to look at the given point. */
    public static float[] rotationsTo(Vec3d eye, double x, double y, double z) {
        double dx = x - eye.x, dy = y - eye.y, dz = z - eye.z;
        double horiz = Math.sqrt(dx * dx + dz * dz);
        float yaw = (float) Math.toDegrees(Math.atan2(dz, dx)) - 90f;
        float pitch = (float) -Math.toDegrees(Math.atan2(dy, horiz));
        return new float[]{yaw, MathHelper.clamp(pitch, -90f, 90f)};
    }

    /** Angle (degrees) between where the player looks and the given rotation. */
    public static float angleTo(float yaw, float pitch, float[] rot) {
        float dy = MathHelper.wrapDegrees(rot[0] - yaw);
        float dp = rot[1] - pitch;
        return (float) Math.sqrt(dy * dy + dp * dp);
    }

    /** First hotbar slot whose item id path matches the predicate, -1 if none. */
    public static int findHotbar(java.util.function.Predicate<net.minecraft.item.ItemStack> p) {
        var inv = MinecraftClient.getInstance().player.getInventory();
        for (int i = 0; i < 9; i++) if (p.test(inv.getStack(i))) return i;
        return -1;
    }

    public static String itemId(net.minecraft.item.ItemStack s) {
        return net.minecraft.registry.Registries.ITEM.getId(s.getItem()).getPath();
    }
}
