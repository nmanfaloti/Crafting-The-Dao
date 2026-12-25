package net.ctd.ctdmod.network;

import net.ctd.ctdmod.CTDMod;
import net.ctd.ctdmod.combat.CombatEvents;
import net.ctd.ctdmod.combat.CombatInput;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerPlayer;
import net.neoforged.neoforge.network.codec.NeoForgeStreamCodecs;
import net.neoforged.neoforge.network.handling.IPayloadContext;

/** Client to server: what a player asks of their weapon. */
public record CombatInputPayload(CombatInput input) implements CustomPacketPayload {
    public static final Type<CombatInputPayload> TYPE = new Type<>(ResourceLocation.fromNamespaceAndPath(CTDMod.MODID, "combat_input"));

    public static final StreamCodec<RegistryFriendlyByteBuf, CombatInputPayload> STREAM_CODEC = StreamCodec.composite(
        NeoForgeStreamCodecs.enumCodec(CombatInput.class), CombatInputPayload::input,
        CombatInputPayload::new);

    @Override
    public Type<CombatInputPayload> type() {
        return TYPE;
    }

    public static final class Handler {
        public static void handle(CombatInputPayload payload, IPayloadContext context) {
            context.enqueueWork(() -> {
                if (context.player() instanceof ServerPlayer player) {
                    CombatEvents.onInput(player, payload.input());
                }
            });
        }
    }
}
