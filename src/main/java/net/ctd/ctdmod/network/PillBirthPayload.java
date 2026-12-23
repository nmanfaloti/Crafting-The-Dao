package net.ctd.ctdmod.network;

import net.ctd.ctdmod.CTDMod;
import net.ctd.ctdmod.client.alchemy.fx.AlchemyFx;
import net.minecraft.core.BlockPos;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.Mth;
import net.minecraft.world.item.ItemStack;
import net.neoforged.neoforge.network.handling.IPayloadContext;

/**
 * Serveur → client : une pilule sort du chaudron.
 *
 * @param preview commande de dev : aucune vraie pilule n'attend dans le chaudron
 */
public record PillBirthPayload(BlockPos pos, ItemStack pill, int rank, int grade, int color, long seed, boolean preview)
        implements CustomPacketPayload {
    /** Distance à laquelle se remarque la naissance la plus exceptionnelle. */
    public static final double MAX_RADIUS = 128;
    private static final double MIN_RADIUS = 48;
    /** Ticks avant que la lumière jaillisse du chaudron. */
    public static final int BURST = 10;

    public static final Type<PillBirthPayload> TYPE =
        new Type<>(ResourceLocation.fromNamespaceAndPath(CTDMod.MODID, "pill_birth"));

    public static final StreamCodec<RegistryFriendlyByteBuf, PillBirthPayload> STREAM_CODEC = StreamCodec.of(
        (buf, p) -> {
            buf.writeBlockPos(p.pos);
            ItemStack.OPTIONAL_STREAM_CODEC.encode(buf, p.pill);
            buf.writeVarInt(p.rank);
            buf.writeVarInt(p.grade);
            buf.writeInt(p.color);
            buf.writeLong(p.seed);
            buf.writeBoolean(p.preview);
        },
        buf -> new PillBirthPayload(buf.readBlockPos(), ItemStack.OPTIONAL_STREAM_CODEC.decode(buf), buf.readVarInt(),
            buf.readVarInt(), buf.readInt(), buf.readLong(), buf.readBoolean())
    );

    /**
     * Force de la tribulation qu'attire la pilule, de 0 (aucune) à 1 : à peine un frémissement pour une Terrestre de haut
     * rang, des nuages et des éclairs lointains pour une Céleste, une vraie tempête pour une Divine.
     */
    public float storm() {
        int above = rank - 1;
        return switch (grade) {
            case 4 -> 0.64f + 0.12f * above;
            case 3 -> 0.16f + 0.10f * above;
            case 2 -> above >= 2 ? 0.04f * above : 0;
            default -> 0;
        };
    }

    public double radius() {
        return Mth.lerp(storm(), MIN_RADIUS, MAX_RADIUS);
    }

    @Override
    public Type<PillBirthPayload> type() {
        return TYPE;
    }

    public static final class Handler {
        public static void handle(PillBirthPayload payload, IPayloadContext context) {
            context.enqueueWork(() -> AlchemyFx.onBirth(payload));
        }
    }
}
