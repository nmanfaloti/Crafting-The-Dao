package net.ctd.ctdmod.network;

import io.netty.buffer.ByteBuf;
import net.ctd.ctdmod.CTDMod;
import net.ctd.ctdmod.formation.FormationMask;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.player.Player;

/**
 * Client to server: the player masks what formations draw, or shows it again.
 *
 * @param all whether it is for all their formations, or only for the one in front of them
 */
public record FormationMaskPayload(boolean all) implements CustomPacketPayload {
    public static final Type<FormationMaskPayload> TYPE =
            new Type<>(ResourceLocation.fromNamespaceAndPath(CTDMod.MODID, "formation_mask"));

    public static final StreamCodec<ByteBuf, FormationMaskPayload> STREAM_CODEC =
            ByteBufCodecs.BOOL.map(FormationMaskPayload::new, FormationMaskPayload::all);

    void handle(Player sender) {
        if (sender instanceof ServerPlayer player) {
            if (all) {
                FormationMask.toggleAll(player);
            } else {
                FormationMask.toggle(player);
            }
        }
    }

    @Override
    public Type<? extends CustomPacketPayload> type() {
        return TYPE;
    }
}
