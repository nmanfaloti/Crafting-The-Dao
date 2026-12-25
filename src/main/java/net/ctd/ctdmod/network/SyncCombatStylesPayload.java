package net.ctd.ctdmod.network;

import net.ctd.ctdmod.CTDMod;
import net.ctd.ctdmod.combat.style.PlayerStyles;
import net.ctd.ctdmod.data.CTDAttachments;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.resources.ResourceLocation;
import net.neoforged.neoforge.network.handling.IPayloadContext;

/** Server to client: the styles of the player. */
public record SyncCombatStylesPayload(PlayerStyles styles) implements CustomPacketPayload {
    public static final Type<SyncCombatStylesPayload> TYPE =
        new Type<>(ResourceLocation.fromNamespaceAndPath(CTDMod.MODID, "sync_combat_styles"));

    public static final StreamCodec<RegistryFriendlyByteBuf, SyncCombatStylesPayload> STREAM_CODEC = StreamCodec.composite(
        PlayerStyles.STREAM_CODEC, SyncCombatStylesPayload::styles,
        SyncCombatStylesPayload::new);

    @Override
    public Type<SyncCombatStylesPayload> type() {
        return TYPE;
    }

    public static final class Handler {
        public static void handle(SyncCombatStylesPayload payload, IPayloadContext context) {
            context.enqueueWork(() -> context.player().setData(CTDAttachments.COMBAT_STYLES, payload.styles()));
        }
    }
}
