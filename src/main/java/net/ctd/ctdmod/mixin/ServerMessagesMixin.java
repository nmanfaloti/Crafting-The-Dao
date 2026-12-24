package net.ctd.ctdmod.mixin;

import org.jetbrains.annotations.Nullable;
import org.spongepowered.asm.mixin.Mixin;

import com.llamalad7.mixinextras.injector.wrapmethod.WrapMethod;
import com.llamalad7.mixinextras.injector.wrapoperation.Operation;

import net.ctd.ctdmod.formation.concealment.ConcealedMessages;
import net.minecraft.network.PacketSendListener;
import net.minecraft.network.protocol.Packet;
import net.minecraft.server.network.ServerCommonPacketListenerImpl;
import net.minecraft.server.network.ServerGamePacketListenerImpl;

/** Changes what players are told about the zones hidden from them. */
@Mixin(ServerCommonPacketListenerImpl.class)
abstract class ServerMessagesMixin {
    @WrapMethod(method = "send(Lnet/minecraft/network/protocol/Packet;Lnet/minecraft/network/PacketSendListener;)V")
    private void ctdmod$conceal(Packet<?> message, @Nullable PacketSendListener listener, Operation<Void> original) {
        Packet<?> seen = (Object) this instanceof ServerGamePacketListenerImpl game
                ? ConcealedMessages.filter(game.player, message) : message;
        if (seen != null) {
            original.call(seen, listener);
        }
    }
}
