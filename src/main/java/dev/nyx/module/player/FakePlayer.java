package dev.nyx.module.player;

import com.mojang.authlib.GameProfile;
import dev.nyx.module.Category;
import dev.nyx.module.Module;
import dev.nyx.setting.BooleanSetting;
import net.minecraft.client.network.OtherClientPlayerEntity;
import net.minecraft.entity.Entity;
import net.minecraft.entity.EquipmentSlot;

import java.util.UUID;

/**
 * Spawns a client-side copy of you where you stand – a dummy for testing ESP, TargetHUD, nametags or
 * screenshots. Only exists on your screen; nobody else (and not the server) can see it.
 */
public class FakePlayer extends Module {
    private final BooleanSetting copyGear = add(new BooleanSetting("Copy Gear", "Give it your armor and held items", true));

    private static final int ID = -133742;
    private OtherClientPlayerEntity fake;

    public FakePlayer() {
        super("FakePlayer", "Client-side dummy player for testing", Category.PLAYER);
    }

    @Override
    protected void onEnable() {
        if (!inGame()) { setEnabled(false); return; }
        fake = new OtherClientPlayerEntity(mc.world, new GameProfile(UUID.randomUUID(), "FakePlayer"));
        fake.setId(ID);
        fake.copyPositionAndRotation(mc.player);
        fake.setHeadYaw(mc.player.getHeadYaw());
        fake.setBodyYaw(mc.player.getBodyYaw());
        if (copyGear.isOn())
            for (EquipmentSlot slot : EquipmentSlot.values())
                fake.equipStack(slot, mc.player.getEquippedStack(slot).copy());
        mc.world.addEntity(fake);
    }

    @Override
    public void onTick() {
        if (fake == null || mc.world.getEntityById(ID) != fake) { fake = null; setEnabled(false); } // gone after a world change
    }

    @Override
    protected void onDisable() {
        if (fake != null && mc.world != null) mc.world.removeEntity(ID, Entity.RemovalReason.DISCARDED);
        fake = null;
    }
}
