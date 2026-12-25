package net.ctd.ctdmod.network;

import net.ctd.ctdmod.CTDMod;
import net.ctd.ctdmod.client.combat.ImpactFelt;
import net.ctd.ctdmod.combat.Impact;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.level.Level;
import net.neoforged.neoforge.network.codec.NeoForgeStreamCodecs;
import net.neoforged.neoforge.network.handling.IPayloadContext;

/** Server to clients: something heavy has just happened to someone. @param striker who did it, or {@link #NOBODY} */
public record ImpactPayload(int striker, int target, Impact impact) implements CustomPacketPayload {
    public static final int NOBODY = -1;
    public static final Type<ImpactPayload> TYPE = new Type<>(ResourceLocation.fromNamespaceAndPath(CTDMod.MODID, "impact"));

    public static final StreamCodec<RegistryFriendlyByteBuf, ImpactPayload> STREAM_CODEC = StreamCodec.composite(
        ByteBufCodecs.INT, ImpactPayload::striker, ByteBufCodecs.VAR_INT, ImpactPayload::target, NeoForgeStreamCodecs.enumCodec(Impact.class), ImpactPayload::impact,
        ImpactPayload::new);

    @Override
    public Type<ImpactPayload> type() {
        return TYPE;
    }

    public static final class Handler {
        public static void handle(ImpactPayload payload, IPayloadContext context) {
            context.enqueueWork(() -> {
                Level level = context.player().level();
                ImpactFelt.feel(level.getEntity(payload.striker()), level.getEntity(payload.target()), payload.impact());
            });
        }
    }
}
