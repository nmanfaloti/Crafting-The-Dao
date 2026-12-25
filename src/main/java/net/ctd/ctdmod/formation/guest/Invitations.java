package net.ctd.ctdmod.formation.guest;

import java.util.HashMap;
import java.util.Map;
import java.util.Optional;
import java.util.Set;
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
 * @param byHost the invitation of each of them
 */
public record Invitations(Map<UUID, Invitation> byHost) {
    public static final Invitations NONE = new Invitations(Map.of());
    public static final int GRACE_SECONDS = 10;

    public static final Codec<Invitations> CODEC = Codec.unboundedMap(UUIDUtil.STRING_CODEC, Invitation.CODEC)
            .xmap(Invitations::new, Invitations::byHost);

    public static final StreamCodec<ByteBuf, Invitations> STREAM_CODEC =
            ByteBufCodecs.<ByteBuf, UUID, Invitation, Map<UUID, Invitation>>map(HashMap::new, UUIDUtil.STREAM_CODEC,
                    Invitation.STREAM_CODEC).map(Invitations::new, Invitations::byHost);

    static Invitations of(Player player) {
        return player.getExistingData(CTDAttachments.INVITATIONS).orElse(NONE);
    }

    /** Whether a player is a guest of another one. Works on both sides, for the player of the client. */
    public static boolean isGuestOf(Player player, @Nullable UUID host) {
        return rightsFrom(player, host).isPresent();
    }

    /** What a player may do with the formations of another one, or empty if they are not a guest. */
    public static Optional<Set<GuestRight>> rightsFrom(Player player, @Nullable UUID host) {
        return Optional.ofNullable(host).map(of(player).byHost::get)
                .filter(invitation -> player.level().getGameTime() < invitation.end()).map(Invitation::rights);
    }

    /** Whether an invitation still holds, and is not only ending. */
    boolean holds(UUID host) {
        return byHost.containsKey(host) && byHost.get(host).holds();
    }

    Invitations with(UUID host, Set<GuestRight> rights) {
        return with(host, new Invitation(Invitation.NEVER, rights));
    }

    /** The invitation is taken back: it ends a moment later. */
    Invitations ending(UUID host, long time) {
        return with(host, new Invitation(time + GRACE_SECONDS * SharedConstants.TICKS_PER_SECOND,
                byHost.get(host).rights()));
    }

    private Invitations with(UUID host, Invitation invitation) {
        Map<UUID, Invitation> changed = new HashMap<>(byHost);
        changed.put(host, invitation);
        return new Invitations(changed);
    }

    /** Without the invitations that ended. */
    Invitations current(long time) {
        Map<UUID, Invitation> left = new HashMap<>(byHost);
        left.values().removeIf(invitation -> invitation.end() <= time);
        return new Invitations(left);
    }
}
