package net.ctd.ctdmod.network;

import io.netty.buffer.ByteBuf;
import net.ctd.ctdmod.CTDMod;
import net.ctd.ctdmod.combat.foe.DummyBlows;
import net.ctd.ctdmod.combat.foe.DummyRhythm;
import net.ctd.ctdmod.combat.foe.TrainingDummyBlockEntity;
import net.minecraft.core.BlockPos;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.ByIdMap;
import net.minecraft.world.entity.player.Player;
import net.neoforged.neoforge.network.handling.IPayloadContext;

/** Client to server: how this training dummy has to strike. */
public record DummySettingsPayload(BlockPos pos, DummyBlows blows, DummyRhythm rhythm) implements CustomPacketPayload {
    public static final Type<DummySettingsPayload> TYPE = new Type<>(ResourceLocation.fromNamespaceAndPath(CTDMod.MODID, "dummy_settings"));

    /** The body stands higher than its block, and is reached from further. */
    private static final double FURTHER = 2;

    public static final StreamCodec<ByteBuf, DummySettingsPayload> STREAM_CODEC = StreamCodec.composite(
        BlockPos.STREAM_CODEC, DummySettingsPayload::pos, oneOf(DummyBlows.values()), DummySettingsPayload::blows,
        oneOf(DummyRhythm.values()), DummySettingsPayload::rhythm, DummySettingsPayload::new);

    private static <E extends Enum<E>> StreamCodec<ByteBuf, E> oneOf(E[] values) {
        return ByteBufCodecs.idMapper(ByIdMap.continuous(E::ordinal, values, ByIdMap.OutOfBoundsStrategy.ZERO), E::ordinal);
    }

    public void handle(Player player) {
        if (player.isAlive() && !player.isSpectator() && player.level().isLoaded(pos) && player.canInteractWithBlock(pos, FURTHER)
                && player.level().getBlockEntity(pos) instanceof TrainingDummyBlockEntity base) {
            base.set(blows, rhythm);
        }
    }

    @Override
    public Type<DummySettingsPayload> type() {
        return TYPE;
    }

    public static final class Handler {
        public static void handle(DummySettingsPayload payload, IPayloadContext context) {
            context.enqueueWork(() -> payload.handle(context.player()));
        }
    }
}
