package net.ctd.ctdmod.mixin;

import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

import net.ctd.ctdmod.formation.trap.FakeMonster;
import net.minecraft.network.protocol.game.ServerboundInteractPacket;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.server.network.ServerGamePacketListenerImpl;

/** Tells when a player hits a monster that only they see: the game ignores it, as it is not in the world. */
@Mixin(ServerGamePacketListenerImpl.class)
abstract class PlayerInteractionMixin {
    @Shadow
    public ServerPlayer player;

    @Inject(method = "handleInteract", at = @At(value = "INVOKE",
            target = "Lnet/minecraft/server/level/ServerPlayer;resetLastActionTime()V"))
    private void ctdmod$hitFakeMonster(ServerboundInteractPacket packet, CallbackInfo ci) {
        FakeMonster.onHit(player, ((InteractPacketAccessor) packet).ctdmod$entityId());
    }
}
