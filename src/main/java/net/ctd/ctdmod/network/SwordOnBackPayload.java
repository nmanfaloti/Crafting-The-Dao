package net.ctd.ctdmod.network;

import net.ctd.ctdmod.CTDMod;
import net.ctd.ctdmod.client.combat.SwordOnBackLayer;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.item.ItemStack;
import net.neoforged.neoforge.network.handling.IPayloadContext;

/** Server to clients: the sword another player wears on their back, or an empty stack. */
public record SwordOnBackPayload(int player, ItemStack sword) implements CustomPacketPayload {
    public static final Type<SwordOnBackPayload> TYPE = new Type<>(ResourceLocation.fromNamespaceAndPath(CTDMod.MODID, "sword_on_back"));

    public static final StreamCodec<RegistryFriendlyByteBuf, SwordOnBackPayload> STREAM_CODEC = StreamCodec.composite(
        ByteBufCodecs.VAR_INT, SwordOnBackPayload::player, ItemStack.OPTIONAL_STREAM_CODEC, SwordOnBackPayload::sword, SwordOnBackPayload::new);

    @Override
    public Type<SwordOnBackPayload> type() {
        return TYPE;
    }

    public static final class Handler {
        public static void handle(SwordOnBackPayload payload, IPayloadContext context) {
            context.enqueueWork(() -> SwordOnBackLayer.wear(context.player().level().getEntity(payload.player()), payload.sword()));
        }
    }
}
