package net.ctd.ctdmod.formation.fusion.room;

import net.ctd.ctdmod.formation.sect.SectEdit;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.network.codec.StreamCodec;
import net.neoforged.neoforge.network.codec.NeoForgeStreamCodecs;

/** What the owner can do with their secret rooms. */
public enum RoomAction {
    /** The gate leads to it. */
    CHOOSE((portal, rooms, room, name) -> {
        if (rooms.openRoom(room.owner(), room.index()).equals(room)) {
            portal.choose(room.index());
        }
    }),
    CREATE((portal, rooms, room, name) -> portal.createRoom()),
    /** Without a name, it has its usual one again. */
    RENAME((portal, rooms, room, name) ->
            SectEdit.cleanName(name).ifPresent(clean -> rooms.rename(room, clean))),
    OPEN((portal, rooms, room, name) -> rooms.setOpen(room, true)),
    /** It keeps what it holds, but no gate leads there. */
    CLOSE((portal, rooms, room, name) -> rooms.setOpen(room, false));

    /** Does it. The room may not exist, as a client asks for it. */
    @FunctionalInterface
    private interface Change {
        void run(GrainPortal portal, SecretRooms rooms, SecretRooms.Key room, String name);
    }

    public static final StreamCodec<FriendlyByteBuf, RoomAction> STREAM_CODEC =
            NeoForgeStreamCodecs.enumCodec(RoomAction.class);

    private final Change change;

    RoomAction(Change change) {
        this.change = change;
    }

    void run(GrainPortal portal, SecretRooms.Key room, String name) {
        change.run(portal, SecretRooms.of(portal.level().getServer()), room, name);
    }
}
