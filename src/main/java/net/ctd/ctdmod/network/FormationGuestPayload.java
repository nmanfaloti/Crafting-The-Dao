package net.ctd.ctdmod.network;

import java.util.UUID;

import com.mojang.datafixers.util.Either;

import io.netty.buffer.ByteBuf;
import net.ctd.ctdmod.CTDMod;
import net.ctd.ctdmod.menu.FormationMenu;
import net.minecraft.core.UUIDUtil;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.entity.player.Player;

/**
 * Client to server: the owner of the formation of the open {@link FormationMenu} changes their guests.
 *
 * @param guest the name of a new guest, or the one to take away
 */
public record FormationGuestPayload(int containerId, Either<String, UUID> guest) implements CustomPacketPayload {
    public static final int MAX_NAME_LENGTH = 16;

    public static final Type<FormationGuestPayload> TYPE =
            new Type<>(ResourceLocation.fromNamespaceAndPath(CTDMod.MODID, "formation_guest"));

    public static final StreamCodec<ByteBuf, FormationGuestPayload> STREAM_CODEC = StreamCodec.composite(
            ByteBufCodecs.VAR_INT, FormationGuestPayload::containerId,
            ByteBufCodecs.either(ByteBufCodecs.stringUtf8(MAX_NAME_LENGTH), UUIDUtil.STREAM_CODEC),
            FormationGuestPayload::guest,
            FormationGuestPayload::new);

    void handle(Player player) {
        if (player.containerMenu instanceof FormationMenu menu && menu.containerId == containerId) {
            menu.changeGuests(guest);
        }
    }

    @Override
    public Type<? extends CustomPacketPayload> type() {
        return TYPE;
    }
}
