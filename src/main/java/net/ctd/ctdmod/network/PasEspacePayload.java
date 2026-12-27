package net.ctd.ctdmod.network;

import net.ctd.ctdmod.CTDMod;
import net.ctd.ctdmod.client.pouvoir.FailleEspace;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.phys.Vec3;
import net.neoforged.neoforge.network.handling.IPayloadContext;

/** Serveur vers clients : quelqu'un est passé d'un endroit à l'autre, voir {@link net.ctd.ctdmod.pouvoir.PasEspace}. */
public record PasEspacePayload(int joueur, Vec3 depart, Vec3 arrivee) implements CustomPacketPayload {
    public static final Type<PasEspacePayload> TYPE = new Type<>(ResourceLocation.fromNamespaceAndPath(CTDMod.MODID, "pas_espace"));

    public static final StreamCodec<RegistryFriendlyByteBuf, PasEspacePayload> STREAM_CODEC = StreamCodec.of(
        (out, pas) -> {
            out.writeVarInt(pas.joueur);
            out.writeVec3(pas.depart);
            out.writeVec3(pas.arrivee);
        },
        in -> new PasEspacePayload(in.readVarInt(), in.readVec3(), in.readVec3()));

    @Override
    public Type<PasEspacePayload> type() {
        return TYPE;
    }

    public static final class Handler {
        public static void handle(PasEspacePayload payload, IPayloadContext context) {
            context.enqueueWork(() -> FailleEspace.montrer(payload));
        }
    }
}
