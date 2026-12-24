package net.ctd.ctdmod.network;

import net.ctd.ctdmod.CTDMod;
import net.ctd.ctdmod.client.vfx.TribulationClient;
import net.ctd.ctdmod.tribulation.TribulationBlessing;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.resources.ResourceLocation;
import net.neoforged.neoforge.network.handling.IPayloadContext;

/**
 * Paquet serveur → client : lance l'effet visuel de la Tribulation céleste.
 *
 * @param entityId joueur concerné
 * @param x        position de départ
 * @param y        position de départ
 * @param z        position de départ
 * @param yaw      orientation du joueur, pour placer le symbole du Dao derrière lui
 * @param graine   graine commune : tous les clients voient les mêmes éclairs
 * @param benediction protection des pilules, affichée dans le panneau du joueur concerné
 */
public record TribulationPayload(int entityId, double x, double y, double z, float yaw, long graine,
                                 TribulationBlessing benediction)
    implements CustomPacketPayload {

    public static final Type<TribulationPayload> TYPE =
        new Type<>(ResourceLocation.fromNamespaceAndPath(CTDMod.MODID, "tribulation"));

    public static final StreamCodec<RegistryFriendlyByteBuf, TribulationPayload> STREAM_CODEC = StreamCodec.of(
        (buf, p) -> {
            buf.writeVarInt(p.entityId);
            buf.writeDouble(p.x);
            buf.writeDouble(p.y);
            buf.writeDouble(p.z);
            buf.writeFloat(p.yaw);
            buf.writeLong(p.graine);
            buf.writeFloat(p.benediction.damageReduction());
            buf.writeFloat(p.benediction.resistChance());
        },
        buf -> new TribulationPayload(
            buf.readVarInt(), buf.readDouble(), buf.readDouble(), buf.readDouble(), buf.readFloat(), buf.readLong(),
            new TribulationBlessing(buf.readFloat(), buf.readFloat()))
    );

    @Override
    public Type<TribulationPayload> type() {
        return TYPE;
    }

    public static final class Handler {

        /** Côté client uniquement : {@link TribulationClient} n'est chargé qu'à la réception du paquet. */
        public static void handle(TribulationPayload payload, IPayloadContext context) {
            context.enqueueWork(() -> TribulationClient.demarrer(payload));
        }
    }
}
