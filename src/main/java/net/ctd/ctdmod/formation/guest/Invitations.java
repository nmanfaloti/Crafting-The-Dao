package net.ctd.ctdmod.formation.guest;

import java.util.HashMap;
import java.util.Map;
import java.util.UUID;

import javax.annotation.Nullable;

import com.mojang.serialization.Codec;

import io.netty.buffer.ByteBuf;
import net.ctd.ctdmod.data.CTDAttachments;
import net.minecraft.SharedConstants;
import net.minecraft.core.UUIDUtil;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.world.entity.player.Player;

/**
 * Those who invite a player to their formations, as this player knows it. It follows the {@link GuestLists}, but an
 * invitation taken back still counts for a moment, to leave the player some time to go away.
 *
 * @param ends time of the game when each invitation ends, {@link #NEVER} for those that still hold
 */
public record Invitations(Map<UUID, Long> ends) {
    public static final Invitations NONE = new Invitations(Map.of());
    public static final int GRACE_SECONDS = 10;
    private static final long NEVER = Long.MAX_VALUE;

    public static final Codec<Invitations> CODEC =
            Codec.unboundedMap(UUIDUtil.STRING_CODEC, Codec.LONG).xmap(Invitations::new, Invitations::ends);

    public static final StreamCodec<ByteBuf, Invitations> STREAM_CODEC =
            ByteBufCodecs.<ByteBuf, UUID, Long, Map<UUID, Long>>map(HashMap::new, UUIDUtil.STREAM_CODEC,
                    ByteBufCodecs.VAR_LONG).map(Invitations::new, Invitations::ends);

    static Invitations of(Player player) {
        return player.getExistingData(CTDAttachments.INVITATIONS).orElse(NONE);
    }

    /** Whether a player is a guest of another one. Works on both sides, for the player of the client. */
    public static boolean isGuestOf(Player player, @Nullable UUID host) {
        Long end = host == null ? null : of(player).ends.get(host);
        return end != null && player.level().getGameTime() < end;
    }

    /** Whether an invitation still holds, and is not only ending. */
    boolean holds(UUID host) {
        return ends.getOrDefault(host, 0L) == NEVER;
    }

    Invitations with(UUID host) {
        return withEnd(host, NEVER);
    }

    /** The invitation is taken back: it ends a moment later. */
    Invitations ending(UUID host, long time) {
        return withEnd(host, time + GRACE_SECONDS * SharedConstants.TICKS_PER_SECOND);
    }

    private Invitations withEnd(UUID host, long end) {
        Map<UUID, Long> changed = new HashMap<>(ends);
        changed.put(host, end);
        return new Invitations(changed);
    }

    /** Without the invitations that ended. */
    Invitations current(long time) {
        Map<UUID, Long> left = new HashMap<>(ends);
        left.values().removeIf(end -> end <= time);
        return new Invitations(left);
    }
}
