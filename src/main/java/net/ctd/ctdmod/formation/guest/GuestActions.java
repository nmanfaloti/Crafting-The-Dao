package net.ctd.ctdmod.formation.guest;

import java.util.Map;
import java.util.UUID;

import net.minecraft.network.chat.Component;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerPlayer;

/** Lets a player choose their guests. Each action returns what to tell them. */
public final class GuestActions {
    public static final int MAX_GUESTS = 50;
    private static final String MESSAGE = "message.ctdmod.formation.guest.";

    private GuestActions() {
    }

    /** Invites a player who is online, by their name. */
    public static Component add(ServerPlayer owner, String name) {
        ServerPlayer guest = owner.server.getPlayerList().getPlayerByName(name.strip());
        if (guest == null) {
            return message("not_online");
        }
        if (guest == owner) {
            return message("yourself");
        }
        GuestLists lists = GuestLists.of(owner.server);
        Map<UUID, Guest> guests = lists.guestsOf(owner.getUUID());
        String guestName = guest.getGameProfile().getName();
        if (guests.containsKey(guest.getUUID())) {
            return message("already", guestName);
        }
        if (guests.size() >= MAX_GUESTS) {
            return message("full", MAX_GUESTS);
        }
        lists.add(owner.getUUID(), owner.getGameProfile().getName(), guest.getUUID(), guestName);
        InvitationHandler.refresh(guest);
        return message("added", guestName);
    }

    /** Takes back the invitation of a player, even offline. */
    public static Component remove(ServerPlayer owner, UUID guest) {
        GuestLists lists = GuestLists.of(owner.server);
        Guest removed = lists.guestsOf(owner.getUUID()).get(guest);
        if (removed == null) {
            return message("unknown");
        }
        lists.remove(owner.getUUID(), guest);
        refresh(owner.server, guest);
        return message("removed", removed.name());
    }

    /** Gives a right to a guest, even offline, or takes it back. */
    public static Component toggle(ServerPlayer owner, UUID guest, GuestRight right) {
        GuestLists lists = GuestLists.of(owner.server);
        Guest changed = lists.guestsOf(owner.getUUID()).get(guest);
        if (changed == null) {
            return message("unknown");
        }
        lists.toggle(owner.getUUID(), guest, right);
        refresh(owner.server, guest);
        return Component.empty();
    }

    private static void refresh(MinecraftServer server, UUID guest) {
        ServerPlayer online = server.getPlayerList().getPlayer(guest);
        if (online != null) {
            InvitationHandler.refresh(online);
        }
    }

    private static Component message(String key, Object... args) {
        return Component.translatable(MESSAGE + key, args);
    }
}
