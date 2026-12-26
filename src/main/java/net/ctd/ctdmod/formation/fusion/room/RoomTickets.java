package net.ctd.ctdmod.formation.fusion.room;

import java.util.Comparator;

import net.ctd.ctdmod.CTDMod;
import net.ctd.ctdmod.formation.teleportation.RiftView;
import net.minecraft.SharedConstants;
import net.minecraft.core.BlockPos;
import net.minecraft.core.SectionPos;
import net.minecraft.core.Vec3i;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.TicketType;
import net.minecraft.util.Mth;
import net.minecraft.world.level.ChunkPos;

/** Keeps loaded what the gates need, for a short while: it must be asked again and again, so nothing stays by mistake. */
final class RoomTickets {
    private static final int TICKS = 3 * SharedConstants.TICKS_PER_SECOND;
    private static final TicketType<ChunkPos> ROOM =
            TicketType.create(CTDMod.MODID + ":secret_room", Comparator.comparingLong(ChunkPos::toLong), TICKS);
    private static final TicketType<BlockPos> OUTSIDE =
            TicketType.create(CTDMod.MODID + ":secret_room_outside", Vec3i::compareTo, TICKS);
    /** Loaded, but nothing moves or grows there. */
    private static final int FROZEN = 0;
    /** Holds the whole view, where everything goes on as with a player. */
    private static final int ALIVE = Mth.positiveCeilDiv(RiftView.RADIUS, SectionPos.SECTION_SIZE) + 2;

    private RoomTickets() {
    }

    /** Loads a room to look at it. Only a player inside wakes it up. */
    static void keepRoom(ServerLevel level, SecretRoom room, RoomSize size) {
        room.chunks(size).forEach(chunk -> keepChunk(level, chunk));
    }

    /** The same for a part of it. */
    static void keepChunk(ServerLevel level, ChunkPos chunk) {
        // The game only finishes loading the chests, and forgets them later, in a level that is not asleep
        level.resetEmptyTime();
        level.getChunkSource().addRegionTicket(ROOM, chunk, FROZEN, chunk);
    }

    static boolean isLoaded(ServerLevel level, SecretRoom room, RoomSize size) {
        return room.chunks(size).allMatch(chunk -> level.getChunkSource().getChunkNow(chunk.x, chunk.z) != null);
    }

    /** Keeps going the place where someone in a room came from. */
    static void keepOutside(ServerLevel level, BlockPos center) {
        level.resetEmptyTime();
        level.getChunkSource().addRegionTicket(OUTSIDE, new ChunkPos(center), ALIVE, center);
    }
}
