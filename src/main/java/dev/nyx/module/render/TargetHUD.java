package dev.nyx.module.render;

import dev.nyx.gui.Theme;
import dev.nyx.module.Category;
import dev.nyx.module.Module;
import dev.nyx.setting.BooleanSetting;
import dev.nyx.setting.NumberSetting;
import dev.nyx.util.ColorUtil;
import net.minecraft.client.gui.DrawContext;
import net.minecraft.entity.Entity;
import net.minecraft.entity.EquipmentSlot;
import net.minecraft.entity.LivingEntity;
import net.minecraft.entity.player.PlayerEntity;
import net.minecraft.util.hit.EntityHitResult;

/** Krypton-style card with the current target's name, health, distance and gear. */
public class TargetHUD extends Module {
    private final NumberSetting xOff = add(new NumberSetting("X", "Offset from screen center", 20, -300, 300, 1));
    private final NumberSetting yOff = add(new NumberSetting("Y", "Offset from screen center", 20, -200, 200, 1));
    private final NumberSetting timeout = add(new NumberSetting("Timeout", "Seconds to keep showing after the last hit", 3, 1, 10, 0.5));
    private final BooleanSetting crosshair = add(new BooleanSetting("Crosshair", "Also show what you're aiming at", true));
    private final BooleanSetting armor = add(new BooleanSetting("Armor", "Show armor + held items", true));

    private static final EquipmentSlot[] GEAR = {
            EquipmentSlot.HEAD, EquipmentSlot.CHEST, EquipmentSlot.LEGS, EquipmentSlot.FEET,
            EquipmentSlot.MAINHAND, EquipmentSlot.OFFHAND
    };

    private LivingEntity target;
    private long lastSeen;
    private float shownHealth = -1;
    private long lastFrame;

    public TargetHUD() {
        super("TargetHUD", "Info card about your current target", Category.RENDER);
    }

    @Override
    public void onPreAttack(Entity e) {
        if (e instanceof LivingEntity l) { target = l; lastSeen = System.currentTimeMillis(); }
    }

    public void render(DrawContext ctx, float td) {
        long now = System.currentTimeMillis();
        if (crosshair.isOn() && mc.crosshairTarget instanceof EntityHitResult ehr && ehr.getEntity() instanceof LivingEntity l
                && l != mc.player) {
            if (l != target) shownHealth = -1;
            target = l; lastSeen = now;
        }
        // HUD editor open and nothing targeted: preview the card with yourself
        if (dev.nyx.gui.hud.HudEditor.isOpen() && (target == null || target.isRemoved())) { target = mc.player; lastSeen = now; }
        if (target == null || target.isRemoved() || now - lastSeen > timeout.get() * 1000) { target = null; shownHealth = -1; return; }

        var font = mc.textRenderer;
        int w = 140, h = armor.isOn() ? 52 : 34;
        int x = ctx.getScaledWindowWidth() / 2 + xOff.getInt();
        int y = ctx.getScaledWindowHeight() / 2 + yOff.getInt();

        float max = Math.max(1, target.getMaxHealth());
        float hp = target.getHealth() + target.getAbsorptionAmount();
        float dt = lastFrame == 0 ? 0 : Math.min(0.1f, (now - lastFrame) / 1000f);
        lastFrame = now;
        if (shownHealth < 0) shownHealth = hp;
        shownHealth += (hp - shownHealth) * (float) (1 - Math.exp(-10 * dt));

        // card
        boolean glass = Theme.glass() && Theme.gui().glassHud.isOn();
        dev.nyx.gui.hud.HudElement.report(x, y, w, h);
        if (glass) {
            dev.nyx.gui.RenderUtil.hudBox(ctx, x, y, w, h);
        } else {
            ctx.fill(x, y, x + w, y + h, Theme.panel());
            ctx.fill(x, y, x + w, y + 1, Theme.accent());
        }

        String name = target instanceof PlayerEntity p ? p.getGameProfile().name() : target.getName().getString();
        ctx.drawText(font, name, x + 5, y + 5, Theme.TEXT, true);
        String dist = String.format("%.1fm", mc.player.distanceTo(target));
        ctx.drawText(font, dist, x + w - 5 - font.getWidth(dist), y + 5, Theme.TEXT_DIM, true);

        // health bar
        int barX = x + 5, barY = y + 18, barW = w - 10;
        float pct = Math.max(0, Math.min(1, shownHealth / max));
        int hpColor = ColorUtil.blend(0xFFFF4444, 0xFF44FF66, pct);
        if (glass) {
            dev.nyx.gui.RenderUtil.bar(ctx, barX, barY, barW, 4, pct, hpColor);
        } else {
            ctx.fill(barX, barY, barX + barW, barY + 4, Theme.TRACK);
            ctx.fill(barX, barY, barX + (int) (barW * pct), barY + 4, hpColor);
        }
        String hpText = String.format("%.1f ❤", hp / 2f);
        ctx.drawText(font, hpText, x + 5, y + 24, hpColor, true);
        if (mc.player.getHealth() > 0) {
            boolean winning = mc.player.getHealth() + mc.player.getAbsorptionAmount() >= hp;
            String verdict = winning ? "Winning" : "Losing";
            ctx.drawText(font, verdict, x + w - 5 - font.getWidth(verdict), y + 24, winning ? 0xFF44FF66 : 0xFFFF4444, true);
        }

        if (armor.isOn()) {
            int ix = x + 5;
            for (EquipmentSlot slot : GEAR) {
                var stack = target.getEquippedStack(slot);
                if (!stack.isEmpty()) {
                    ctx.drawItem(stack, ix, y + 34);
                    ctx.drawStackOverlay(font, stack, ix, y + 34);
                }
                ix += 18;
            }
        }
    }

    @Override
    protected void onDisable() { target = null; shownHealth = -1; lastFrame = 0; }
}
