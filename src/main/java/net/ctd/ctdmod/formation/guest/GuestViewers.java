package net.ctd.ctdmod.formation.guest;

import java.util.Map;
import java.util.Optional;

import net.ctd.ctdmod.network.SectGuestsPayload;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import net.neoforged.neoforge.network.PacketDistributor;

/** Sends the players the list of their guests when they open it, and each time they change it. */
public final class GuestViewers {
    private GuestViewers() {
    }

    /** @param told about what they asked, empty if there is nothing to say */
    public static void send(ServerPlayer player, Component told) {
        PacketDistributor.sendToPlayer(player, new SectGuestsPayload(
                Map.copyOf(GuestLists.of(player.server).guestsOf(player.getUUID())),
                Optional.of(told).filter(message -> !message.getString().isEmpty())));
    }
}
