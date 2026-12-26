package net.ctd.ctdmod.network;

import net.ctd.ctdmod.CTDMod;
import net.ctd.ctdmod.client.forge.weapon.InnerCoreLight;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.phys.Vec3;
import net.neoforged.neoforge.network.handling.IPayloadContext;

/**
 * Server to clients: a core of Qi in a body.
 *
 * @param target whose body
 * @param caster who left it there: someone may hold several, one from each
 * @param heart  where it is now
 * @param way    where the palm went
 * @param fuse   ticks before it bursts, or {@link #BURST}, or {@link #GONE}
 */
public record InnerCorePayload(int target, int caster, Vec3 heart, Vec3 way, int fuse) implements CustomPacketPayload {
    public static final int BURST = 0;
    public static final int GONE = -1;

    public static final Type<InnerCorePayload> TYPE = new Type<>(ResourceLocation.fromNamespaceAndPath(CTDMod.MODID, "inner_core"));

    public static final StreamCodec<RegistryFriendlyByteBuf, InnerCorePayload> STREAM_CODEC = StreamCodec.of(
        (out, core) -> {
            out.writeVarInt(core.target);
            out.writeVarInt(core.caster);
            out.writeVec3(core.heart);
            out.writeVec3(core.way);
            out.writeVarInt(core.fuse);
        },
        in -> new InnerCorePayload(in.readVarInt(), in.readVarInt(), in.readVec3(), in.readVec3(), in.readVarInt()));

    @Override
    public Type<InnerCorePayload> type() {
        return TYPE;
    }

    public static final class Handler {
        public static void handle(InnerCorePayload payload, IPayloadContext context) {
            context.enqueueWork(() -> InnerCoreLight.show(payload));
        }
    }
}
