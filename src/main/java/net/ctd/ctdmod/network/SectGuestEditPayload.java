package net.ctd.ctdmod.network;

import java.util.Optional;
import java.util.UUID;

import com.mojang.datafixers.util.Either;

import io.netty.buffer.ByteBuf;
import net.ctd.ctdmod.CTDMod;
import net.ctd.ctdmod.formation.guest.GuestActions;
import net.ctd.ctdmod.formation.guest.GuestRight;
import net.ctd.ctdmod.formation.guest.GuestViewers;
import net.minecraft.core.UUIDUtil;
import net.minecraft.network.chat.Component;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.player.Player;

/**
 * Client to server: the player changes their own guests, from the list of their formations.
 *
 * @param change the name of a new guest, or what to change for one they have
 */
public record SectGuestEditPayload(Either<String, Change> change) implements CustomPacketPayload {
    /** @param right the one to give or to take back, or nothing to take the guest away */
    public record Change(UUID guest, Optional<GuestRight> right) {
        static final StreamCodec<ByteBuf, Change> STREAM_CODEC = StreamCodec.composite(
                UUIDUtil.STREAM_CODEC, Change::guest,
                ByteBufCodecs.optional(GuestRight.STREAM_CODEC), Change::right,
                Change::new);

        private Component make(ServerPlayer owner) {
            return right.map(given -> GuestActions.toggle(owner, guest, given))
                    .orElseGet(() -> GuestActions.remove(owner, guest));
        }
    }

    public static final Type<SectGuestEditPayload> TYPE =
            new Type<>(ResourceLocation.fromNamespaceAndPath(CTDMod.MODID, "sect_guest_edit"));

    public static final StreamCodec<ByteBuf, SectGuestEditPayload> STREAM_CODEC = StreamCodec.composite(
            ByteBufCodecs.either(ByteBufCodecs.stringUtf8(FormationGuestPayload.MAX_NAME_LENGTH), Change.STREAM_CODEC),
            SectGuestEditPayload::change,
            SectGuestEditPayload::new);

    public static SectGuestEditPayload invite(String name) {
        return new SectGuestEditPayload(Either.left(name));
    }

    public static SectGuestEditPayload remove(UUID guest) {
        return new SectGuestEditPayload(Either.right(new Change(guest, Optional.empty())));
    }

    public static SectGuestEditPayload toggle(UUID guest, GuestRight right) {
        return new SectGuestEditPayload(Either.right(new Change(guest, Optional.of(right))));
    }

    void handle(Player sender) {
        if (sender instanceof ServerPlayer player) {
            GuestViewers.send(player, change.map(name -> GuestActions.add(player, name),
                    asked -> asked.make(player)));
        }
    }

    @Override
    public Type<? extends CustomPacketPayload> type() {
        return TYPE;
    }
}
