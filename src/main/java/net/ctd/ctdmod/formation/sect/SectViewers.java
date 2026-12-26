package net.ctd.ctdmod.formation.sect;

import java.util.Map;
import java.util.Optional;
import java.util.WeakHashMap;

import net.ctd.ctdmod.formation.guest.GuestLists;
import net.ctd.ctdmod.network.SectDetailPayload;
import net.ctd.ctdmod.network.SectPayload;
import net.minecraft.core.GlobalPos;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import net.neoforged.neoforge.network.PacketDistributor;

/** Sends the players the list of their formations while they look at it, only when it is not what they have. */
public final class SectViewers {
    private static final Map<ServerPlayer, SectPayload> LISTS = new WeakHashMap<>();
    private static final Map<ServerPlayer, SectDetailPayload> DETAILS = new WeakHashMap<>();

    private SectViewers() {
    }

    /**
     * @param opened whether the player just opened the list, and has nothing yet
     * @param chosen the formation they want to know more about
     */
    public static void refresh(ServerPlayer player, boolean opened, Optional<GlobalPos> chosen) {
        if (opened) {
            LISTS.remove(player);
            DETAILS.remove(player);
        }
        sendList(player, Optional.empty());
        chosen.flatMap(core -> SectRegistry.find(player, core)
                .map(formation -> new SectDetailPayload(core, SectDetail.of(formation)))).ifPresent(detail -> {
                    if (!detail.equals(DETAILS.put(player, detail))) {
                        PacketDistributor.sendToPlayer(player, detail);
                    }
                });
    }

    /** @param notice what to tell them */
    public static void sendList(ServerPlayer player, Optional<Component> notice) {
        SectRegistry registry = SectRegistry.of(player.server);
        SectPayload list = new SectPayload(registry.linesOf(player), registry.groupsOf(player),
                GuestLists.of(player.server).guestsOf(player.getUUID()).size(), Optional.empty());
        if (!list.equals(LISTS.put(player, list)) || notice.isPresent()) {
            PacketDistributor.sendToPlayer(player, new SectPayload(list.lines(), list.groups(), list.guests(), notice));
        }
    }
}
