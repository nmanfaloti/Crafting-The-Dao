package net.ctd.ctdmod.network;

import net.ctd.ctdmod.CTDMod;
import net.ctd.ctdmod.menu.FormationMenu;
import net.ctd.ctdmod.menu.FormationStatus;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.entity.player.Player;

/** Server to client: what changed in the formation of the open {@link FormationMenu}. */
public record FormationStatusPayload(int containerId, FormationStatus status) implements CustomPacketPayload {
    public static final Type<FormationStatusPayload> TYPE =
            new Type<>(ResourceLocation.fromNamespaceAndPath(CTDMod.MODID, "formation_status"));

    public static final StreamCodec<RegistryFriendlyByteBuf, FormationStatusPayload> STREAM_CODEC =
            StreamCodec.composite(
                    ByteBufCodecs.VAR_INT, FormationStatusPayload::containerId,
                    FormationStatus.STREAM_CODEC, FormationStatusPayload::status,
                    FormationStatusPayload::new);

    void handle(Player player) {
        if (player.containerMenu instanceof FormationMenu menu && menu.containerId == containerId) {
            menu.update(status);
        }
    }

    @Override
    public Type<? extends CustomPacketPayload> type() {
        return TYPE;
    }
}
