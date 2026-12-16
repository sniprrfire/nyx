package dev.nyx.mixin;

import dev.nyx.Nyx;
import dev.nyx.module.render.NewChunks;
import net.minecraft.client.network.ClientPlayNetworkHandler;
import net.minecraft.network.packet.s2c.play.BlockUpdateS2CPacket;
import net.minecraft.network.packet.s2c.play.ChunkDeltaUpdateS2CPacket;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/**
 * TAIL is only reached on the main thread: vanilla first bounces the packet from the netty thread
 * to the render thread (forceMainThread throws on the netty side), so no extra sync is needed.
 */
@Mixin(ClientPlayNetworkHandler.class)
public abstract class ClientPlayNetworkHandlerMixin {
    private static NewChunks nyx$newChunks() {
        if (Nyx.modules() == null) return null;
        NewChunks nc = Nyx.modules().get(NewChunks.class);
        return nc != null && nc.isEnabled() ? nc : null;
    }

    // Block Entity Debug: live packets about block entities (sign edited, spawner data...) and block events (chest opened, note block, piston)
    @Inject(method = "onBlockEntityUpdate", at = @At("TAIL"), require = 0)
    private void nyx$blockEntityUpdate(net.minecraft.network.packet.s2c.play.BlockEntityUpdateS2CPacket packet, CallbackInfo ci) {
        if (Nyx.modules() != null && Nyx.modules().get(dev.nyx.module.render.BlockEntityDebug.class).isEnabled())
            dev.nyx.module.render.BlockEntityDebug.onPacket(packet.getPos());
    }

    @Inject(method = "onBlockEvent", at = @At("TAIL"), require = 0)
    private void nyx$blockEvent(net.minecraft.network.packet.s2c.play.BlockEventS2CPacket packet, CallbackInfo ci) {
        if (Nyx.modules() != null && Nyx.modules().get(dev.nyx.module.render.BlockEntityDebug.class).isEnabled())
            dev.nyx.module.render.BlockEntityDebug.onPacket(packet.getPos());
        dev.nyx.module.render.ActivityFinder.onBlockEvent(packet.getPos());
    }

    // ActivityFinder: compare the old block with the new one BEFORE the update is applied (main-thread pass only)
    @Inject(method = "onBlockUpdate", at = @At("HEAD"), require = 0)
    private void nyx$blockUpdateHead(BlockUpdateS2CPacket packet, CallbackInfo ci) {
        if (net.minecraft.client.MinecraftClient.getInstance().isOnThread())
            dev.nyx.module.render.ActivityFinder.onBlockChange(packet.getPos(), packet.getState());
    }

    @Inject(method = "onChunkDeltaUpdate", at = @At("HEAD"), require = 0)
    private void nyx$deltaUpdateHead(ChunkDeltaUpdateS2CPacket packet, CallbackInfo ci) {
        if (net.minecraft.client.MinecraftClient.getInstance().isOnThread())
            packet.visitUpdates(dev.nyx.module.render.ActivityFinder::onBlockChange);
    }

    /** SoundFinder: global world events (wither spawn 1023, dragon death 1028, end portal opened 1038). */
    @Inject(method = "onWorldEvent", at = @At("TAIL"), require = 0)
    private void nyx$worldEvent(net.minecraft.network.packet.s2c.play.WorldEventS2CPacket packet, CallbackInfo ci) {
        dev.nyx.module.render.SoundFinder.onWorldEvent(packet.getEventId(), packet.getPos(), packet.isGlobal());
    }

    @Inject(method = "onBlockUpdate", at = @At("TAIL"))
    private void nyx$blockUpdate(BlockUpdateS2CPacket packet, CallbackInfo ci) {
        NewChunks nc = nyx$newChunks();
        if (nc != null) nc.onBlockUpdate(packet.getPos(), packet.getState());
    }

    @Inject(method = "onChunkDeltaUpdate", at = @At("TAIL"))
    private void nyx$deltaUpdate(ChunkDeltaUpdateS2CPacket packet, CallbackInfo ci) {
        NewChunks nc = nyx$newChunks();
        if (nc != null) packet.visitUpdates(nc::onBlockUpdate);
    }

    @Inject(method = "onWorldTimeUpdate", at = @At("TAIL"), require = 0)
    private void nyx$tps(net.minecraft.network.packet.s2c.play.WorldTimeUpdateS2CPacket packet, CallbackInfo ci) {
        dev.nyx.util.TpsTracker.onTimeUpdate();
    }

    @Inject(method = "onGameJoin", at = @At("TAIL"), require = 0)
    private void nyx$join(net.minecraft.network.packet.s2c.play.GameJoinS2CPacket packet, CallbackInfo ci) {
        dev.nyx.util.TpsTracker.reset();
    }

    /** AutoFish: the bobber splash sound is the reliable "fish bites now" signal. */
    @Inject(method = "onPlaySound", at = @At("TAIL"), require = 0)
    private void nyx$sound(net.minecraft.network.packet.s2c.play.PlaySoundS2CPacket packet, CallbackInfo ci) {
        if (Nyx.modules() == null) return;
        dev.nyx.module.render.SoundFinder.onSound(packet.getSound().value().id().getPath(), packet.getCategory(),
                packet.getX(), packet.getY(), packet.getZ());
        dev.nyx.module.player.AutoFish af = Nyx.modules().get(dev.nyx.module.player.AutoFish.class);
        if (af == null || !af.isEnabled()) return;
        if (packet.getSound().value() == net.minecraft.sound.SoundEvents.ENTITY_FISHING_BOBBER_SPLASH)
            af.onSound(packet.getX(), packet.getY(), packet.getZ());
    }

    /** Notifier: entity status 35 = a totem of undying was used. */
    @Inject(method = "onEntityStatus", at = @At("TAIL"), require = 0)
    private void nyx$status(net.minecraft.network.packet.s2c.play.EntityStatusS2CPacket packet, CallbackInfo ci) {
        if (Nyx.modules() == null || packet.getStatus() != 35) return;
        var mc = net.minecraft.client.MinecraftClient.getInstance();
        if (mc.world == null) return;
        if (packet.getEntity(mc.world) instanceof net.minecraft.entity.player.PlayerEntity popped)
            dev.nyx.module.render.Nametags.onPop(popped); // always counted, so tags are right when you turn Nametags on
        dev.nyx.module.player.Notifier n = Nyx.modules().get(dev.nyx.module.player.Notifier.class);
        if (n != null && n.isEnabled() && packet.getEntity(mc.world) instanceof net.minecraft.entity.player.PlayerEntity p) n.onPop(p);
    }

    /** BreakIndicators: other players' mining progress. */
    @Inject(method = "onBlockBreakingProgress", at = @At("TAIL"), require = 0)
    private void nyx$breaking(net.minecraft.network.packet.s2c.play.BlockBreakingProgressS2CPacket packet, CallbackInfo ci) {
        if (Nyx.modules() == null) return;
        dev.nyx.module.render.BreakIndicators bi = Nyx.modules().get(dev.nyx.module.render.BreakIndicators.class);
        if (bi != null && bi.isEnabled()) bi.onProgress(packet.getEntityId(), packet.getPos(), packet.getProgress());
        dev.nyx.module.render.ActivityFinder.onBreaking(packet.getEntityId(), packet.getPos());
    }
}
