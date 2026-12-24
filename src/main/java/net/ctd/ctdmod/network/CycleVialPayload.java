package net.ctd.ctdmod.network;

import net.ctd.ctdmod.CTDMod;
import net.ctd.ctdmod.alchemy.pill.JadeVialItem;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.item.ItemStack;
import net.neoforged.neoforge.network.handling.IPayloadContext;

/** Client → serveur : choisir la pilule suivante (+1) ou précédente (-1) de la Fiole de Jade en main. */
public record CycleVialPayload(int step) implements CustomPacketPayload {
    public static final Type<CycleVialPayload> TYPE =
        new Type<>(ResourceLocation.fromNamespaceAndPath(CTDMod.MODID, "cycle_vial"));

    public static final StreamCodec<RegistryFriendlyByteBuf, CycleVialPayload> STREAM_CODEC = StreamCodec.of(
        (buf, payload) -> buf.writeVarInt(payload.step),
        buf -> new CycleVialPayload(buf.readVarInt())
    );

    @Override
    public Type<CycleVialPayload> type() {
        return TYPE;
    }

    public static final class Handler {
        public static void handle(CycleVialPayload payload, IPayloadContext context) {
            context.enqueueWork(() -> {
                ItemStack held = context.player().getItemInHand(InteractionHand.MAIN_HAND);
                if (held.getItem() instanceof JadeVialItem) {
                    JadeVialItem.cycle(held, Integer.signum(payload.step()));
                }
            });
        }
    }
}
