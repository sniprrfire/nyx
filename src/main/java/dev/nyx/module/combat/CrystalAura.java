package dev.nyx.module.combat;

import dev.nyx.module.Category;
import dev.nyx.module.Module;
import dev.nyx.setting.BooleanSetting;
import dev.nyx.setting.NumberSetting;
import dev.nyx.util.Projection;
import dev.nyx.util.TargetUtil;
import net.minecraft.block.Blocks;
import net.minecraft.client.gui.DrawContext;
import net.minecraft.entity.Entity;
import net.minecraft.entity.LivingEntity;
import net.minecraft.entity.decoration.EndCrystalEntity;
import net.minecraft.entity.player.PlayerEntity;
import net.minecraft.item.Items;
import net.minecraft.util.Hand;
import net.minecraft.util.hit.BlockHitResult;
import net.minecraft.util.hit.HitResult;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.math.Box;
import net.minecraft.util.math.Direction;
import net.minecraft.util.math.Vec3d;
import net.minecraft.world.RaycastContext;

/**
 * Automatic crystal PvP: places end crystals where they hurt the nearest enemy most and breaks crystals that are
 * worth breaking, while keeping the damage to you below a limit. Damage values are estimates (distance, line of
 * sight and armor), not the exact server calculation.
 */
public class CrystalAura extends Module {
    private final NumberSetting targetRange = add(new NumberSetting("Target Range", "", 10, 4, 16, 0.5));
    private final NumberSetting placeRange = add(new NumberSetting("Place Range", "", 4.5, 2, 6, 0.25));
    private final NumberSetting breakRange = add(new NumberSetting("Break Range", "", 4.5, 2, 6, 0.25));
    private final NumberSetting minDamage = add(new NumberSetting("Min Damage", "Least damage to the target worth placing", 6, 0, 36, 0.5));
    private final NumberSetting maxSelf = add(new NumberSetting("Max Self Damage", "", 8, 0, 36, 0.5));
    private final BooleanSetting antiSuicide = add(new BooleanSetting("Anti Suicide", "Never place/break if it could kill you", true));
    private final NumberSetting placeDelay = add(new NumberSetting("Place Delay", "Ticks", 1, 0, 10, 1));
    private final NumberSetting breakDelay = add(new NumberSetting("Break Delay", "Ticks", 1, 0, 10, 1));
    private final BooleanSetting autoSwitch = add(new BooleanSetting("Auto Switch", "Switch to crystals in the hotbar", true));
    private final BooleanSetting pauseEating = add(new BooleanSetting("Pause Eating", "", true));
    private final BooleanSetting render = add(new BooleanSetting("Render", "Box + damage at the place position", true));

    private int placeTimer, breakTimer;
    private BlockPos renderPos;
    private float renderDmg;
    private PlayerEntity target;

    public CrystalAura() {
        super("CrystalAura", "Places and breaks crystals on enemies", Category.COMBAT);
    }

    @Override public String getSuffix() { return target == null ? null : target.getGameProfile().name(); }
    @Override public boolean rendersWorld() { return render.isOn(); }

    @Override
    public void onTick() {
        var p = mc.player;
        if (placeTimer > 0) placeTimer--;
        if (breakTimer > 0) breakTimer--;
        if (pauseEating.isOn() && p.isUsingItem()) return;

        target = null;
        double best = targetRange.get() * targetRange.get();
        for (PlayerEntity o : mc.world.getPlayers()) {
            if (!TargetUtil.isTarget(o, true, false, false)) continue;
            double d = o.squaredDistanceTo(p);
            if (d < best) { best = d; target = o; }
        }
        if (target == null) { renderPos = null; return; }

        if (breakTimer == 0 && doBreak()) { breakTimer = breakDelay.getInt(); return; }
        if (placeTimer == 0 && doPlace()) placeTimer = placeDelay.getInt();
    }

    private boolean doBreak() {
        var p = mc.player;
        double r2 = breakRange.get() * breakRange.get();
        EndCrystalEntity bestC = null;
        float bestDmg = 0;
        for (Entity e : mc.world.getEntities()) {
            if (!(e instanceof EndCrystalEntity c)) continue;
            Vec3d pos = new Vec3d(c.getX(), c.getY(), c.getZ());
            if (p.getEyePos().squaredDistanceTo(pos) > r2) continue;
            float dmg = damage(pos, target), self = damage(pos, p);
            if (!safe(self)) continue;
            if (dmg > bestDmg) { bestDmg = dmg; bestC = c; }
        }
        if (bestC == null || bestDmg < Math.min(minDamage.get(), 2)) return false;
        mc.interactionManager.attackEntity(p, bestC);
        p.swingHand(Hand.MAIN_HAND);
        return true;
    }

    private boolean doPlace() {
        var p = mc.player;
        boolean offhand = p.getOffHandStack().isOf(Items.END_CRYSTAL);
        int slot = offhand ? -1 : TargetUtil.findHotbar(s -> s.isOf(Items.END_CRYSTAL));
        if (!offhand && slot == -1) { renderPos = null; return false; }

        int r = (int) Math.ceil(placeRange.get());
        double r2 = placeRange.get() * placeRange.get();
        Vec3d eye = p.getEyePos();
        BlockPos c = p.getBlockPos(), bestPos = null;
        float bestDmg = 0;
        for (int x = -r; x <= r; x++)
            for (int y = -r; y <= r; y++)
                for (int z = -r; z <= r; z++) {
                    BlockPos b = c.add(x, y, z);
                    if (b.toCenterPos().squaredDistanceTo(eye) > r2 || !canPlaceCrystal(b)) continue;
                    Vec3d cp = new Vec3d(b.getX() + 0.5, b.getY() + 1, b.getZ() + 0.5);
                    if (target.squaredDistanceTo(cp) > 144) continue;
                    float dmg = damage(cp, target);
                    if (dmg < minDamage.get() || dmg <= bestDmg) continue;
                    if (!safe(damage(cp, p))) continue;
                    bestDmg = dmg; bestPos = b;
                }
        renderPos = bestPos;
        renderDmg = bestDmg;
        if (bestPos == null) return false;

        Hand hand = offhand ? Hand.OFF_HAND : Hand.MAIN_HAND;
        if (!offhand && !p.getMainHandStack().isOf(Items.END_CRYSTAL)) {
            if (!autoSwitch.isOn()) return false;
            p.getInventory().setSelectedSlot(slot);
        }
        BlockHitResult hit = new BlockHitResult(Vec3d.ofCenter(bestPos).add(0, 0.5, 0), Direction.UP, bestPos, false);
        mc.interactionManager.interactBlock(p, hand, hit);
        p.swingHand(hand);
        return true;
    }

    private boolean canPlaceCrystal(BlockPos b) {
        var st = mc.world.getBlockState(b);
        if (!st.isOf(Blocks.OBSIDIAN) && !st.isOf(Blocks.BEDROCK)) return false;
        BlockPos up = b.up();
        if (!mc.world.getBlockState(up).isAir()) return false;
        Box box = new Box(up.getX(), up.getY(), up.getZ(), up.getX() + 1, up.getY() + 2, up.getZ() + 1);
        return mc.world.getOtherEntities(null, box).isEmpty();
    }

    private boolean safe(float self) {
        if (self > maxSelf.get()) return false;
        return !antiSuicide.isOn() || mc.player.getHealth() + mc.player.getAbsorptionAmount() - self > 1.5f;
    }

    /** Estimated crystal damage (power 6) to an entity: distance falloff × exposure, reduced by armor. */
    private float damage(Vec3d pos, LivingEntity e) {
        double dist = Math.sqrt(e.squaredDistanceTo(pos)) / 12.0;
        if (dist > 1) return 0;
        double exposure = exposure(pos, e);
        double impact = (1 - dist) * exposure;
        float raw = (float) ((impact * impact + impact) / 2 * 7 * 12 + 1);
        float armor = Math.min(20, e.getArmor());
        return raw * (1 - armor / 25f);
    }

    private double exposure(Vec3d pos, Entity e) {
        Box b = e.getBoundingBox();
        int hit = 0, total = 0;
        double[] ys = {b.minY + 0.1, (b.minY + b.maxY) / 2, b.maxY - 0.1};
        for (double y : ys) {
            total++;
            Vec3d to = new Vec3d((b.minX + b.maxX) / 2, y, (b.minZ + b.maxZ) / 2);
            var r = mc.world.raycast(new RaycastContext(pos, to, RaycastContext.ShapeType.COLLIDER, RaycastContext.FluidHandling.NONE, e));
            if (r.getType() == HitResult.Type.MISS) hit++;
        }
        return hit / (double) total;
    }

    @Override
    public void onWorldOverlay(DrawContext ctx, float td, int sw, int sh) {
        BlockPos b = renderPos;
        if (b == null) return;
        int c = dev.nyx.gui.Theme.accent();
        Projection.box3D(ctx, b.getX(), b.getY(), b.getZ(), b.getX() + 1, b.getY() + 1, b.getZ() + 1, 1.5f, c);
        Projection.label(ctx, String.format("%.1f", renderDmg), b.getX() + 0.5, b.getY() + 1.4, b.getZ() + 0.5, 0xFFFFFFFF);
    }

    @Override protected void onDisable() { renderPos = null; target = null; }
}
