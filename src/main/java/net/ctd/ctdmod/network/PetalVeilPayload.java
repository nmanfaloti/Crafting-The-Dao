package net.ctd.ctdmod.network;

import net.ctd.ctdmod.CTDMod;
import net.ctd.ctdmod.client.boss.PetalVeil;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.ResourceKey;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.level.Level;
import net.neoforged.neoforge.network.handling.IPayloadContext;

/** Server to client: petals cover everything they see, and they are elsewhere when it clears. @param ticks before nothing else is seen @param world the one of these it is the passage of */
public record PetalVeilPayload(int ticks, ResourceKey<Level> world) implements CustomPacketPayload {
    public static final Type<PetalVeilPayload> TYPE = new Type<>(ResourceLocation.fromNamespaceAndPath(CTDMod.MODID, "petal_veil"));

    public static final StreamCodec<RegistryFriendlyByteBuf, PetalVeilPayload> STREAM_CODEC = StreamCodec.of(
            (buf, told) -> {
                buf.writeVarInt(told.ticks);
                buf.writeResourceKey(told.world);
            }, buf -> new PetalVeilPayload(buf.readVarInt(), buf.readResourceKey(Registries.DIMENSION)));

    @Override
    public Type<PetalVeilPayload> type() {
        return TYPE;
    }

    public static final class Handler {
        public static void handle(PetalVeilPayload payload, IPayloadContext context) {
            context.enqueueWork(() -> PetalVeil.fall(payload.ticks(), payload.world()));
        }
    }
}
