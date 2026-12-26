package net.ctd.ctdmod.formation.guest;

import java.util.Set;
import java.util.UUID;
import java.util.stream.Collectors;

import net.ctd.ctdmod.CTDMod;
import net.ctd.ctdmod.data.CTDAttachments;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.event.entity.player.PlayerEvent;

/** Tells the players who are invited, or not any more, also when it changed while they were away. */
@EventBusSubscriber(modid = CTDMod.MODID)
public final class InvitationHandler {
    private static final String MESSAGE = "message.ctdmod.formation.guest.";

    private InvitationHandler() {
    }

    @SubscribeEvent
    public static void onLogin(PlayerEvent.PlayerLoggedInEvent event) {
        if (event.getEntity() instanceof ServerPlayer player) {
            GuestLists.of(player.server).rename(player.getUUID(), player.getGameProfile().getName());
            refresh(player);
        }
    }

    /** Makes what a player knows follow the lists. */
    static void refresh(ServerPlayer guest) {
        GuestLists lists = GuestLists.of(guest.server);
        Set<UUID> hosts = lists.hostsOf(guest.getUUID()).collect(Collectors.toSet());
        long time = guest.level().getGameTime();
        Invitations known = Invitations.of(guest);
        Invitations changed = known.current(time);
        for (UUID host : hosts) {
            changed = changed.with(host, lists.guestsOf(host).get(guest.getUUID()).rights());
            if (!known.holds(host)) {
                guest.sendSystemMessage(Component.translatable(MESSAGE + "invited", lists.ownerName(host)));
            }
        }
        for (UUID host : known.byHost().keySet()) {
            if (known.holds(host) && !hosts.contains(host)) {
                changed = changed.ending(host, time);
                guest.sendSystemMessage(Component.translatable(MESSAGE + "ended", lists.ownerName(host),
                        Invitations.GRACE_SECONDS));
            }
        }
        if (!changed.equals(known)) {
            guest.setData(CTDAttachments.INVITATIONS, changed);
        }
    }
}
