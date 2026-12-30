package net.ctd.ctdmod.network;

import java.util.Optional;

import net.ctd.ctdmod.CTDMod;
import net.ctd.ctdmod.client.skill.DrawnFormation;
import net.ctd.ctdmod.core.definition.CTDRegistries;
import net.ctd.ctdmod.formation.Formation;
import net.minecraft.core.BlockPos;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.resources.ResourceKey;
import net.minecraft.resources.ResourceLocation;
import net.neoforged.neoforge.network.handling.IPayloadContext;

/**
 * Server to clients: how a formation is that a skill drew for a moment.
 *
 * @param state what it is made of, or nothing once it is over
 * @param drawing ticks it takes to draw
 * @param lasts ticks it then acts
 * @param age   ticks since it began to be drawn
 * @param front where its caster looked, in degrees
 */
public record BriefFormationPayload(BlockPos core, ResourceKey<Formation> plan, Optional<CompoundTag> state, int drawing, int lasts, int age, float front) implements CustomPacketPayload {
    public static final Type<BriefFormationPayload> TYPE = new Type<>(ResourceLocation.fromNamespaceAndPath(CTDMod.MODID, "brief_formation"));

    /** The times and the front. */
    private record Times(int drawing, int lasts, int age, float front) {
        private static final StreamCodec<RegistryFriendlyByteBuf, Times> STREAM_CODEC = StreamCodec.composite(
                ByteBufCodecs.VAR_INT, Times::drawing, ByteBufCodecs.VAR_INT, Times::lasts, ByteBufCodecs.VAR_INT, Times::age, ByteBufCodecs.FLOAT, Times::front, Times::new);
    }

    public static final StreamCodec<RegistryFriendlyByteBuf, BriefFormationPayload> STREAM_CODEC = StreamCodec.composite(
            BlockPos.STREAM_CODEC, BriefFormationPayload::core, ResourceKey.streamCodec(CTDRegistries.FORMATION), BriefFormationPayload::plan,
            ByteBufCodecs.optional(ByteBufCodecs.TRUSTED_COMPOUND_TAG), BriefFormationPayload::state,
            Times.STREAM_CODEC, told -> new Times(told.drawing, told.lasts, told.age, told.front),
            (core, plan, state, times) -> new BriefFormationPayload(core, plan, state, times.drawing, times.lasts, times.age, times.front));

    @Override
    public Type<BriefFormationPayload> type() {
        return TYPE;
    }

    public static final class Handler {
        public static void handle(BriefFormationPayload payload, IPayloadContext context) {
            context.enqueueWork(() -> DrawnFormation.show(payload));
        }
    }
}
