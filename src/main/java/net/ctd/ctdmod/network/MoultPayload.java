package net.ctd.ctdmod.network;

import net.ctd.ctdmod.CTDMod;
import net.ctd.ctdmod.client.skill.MoultScene;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.phys.Vec3;
import net.neoforged.neoforge.network.handling.IPayloadContext;

/**
 * Server to clients: someone left their skin, or waited for nothing.
 *
 * @param skin    the number of their skin, or {@link #NONE}
 * @param from    where their skin stays
 * @param to      where they are now
 * @param strikes whether they strike at once
 */
public record MoultPayload(int caster, int skin, Vec3 from, Vec3 to, boolean strikes) implements CustomPacketPayload {
    private static final int NONE = 0;

    public static final Type<MoultPayload> TYPE = new Type<>(ResourceLocation.fromNamespaceAndPath(CTDMod.MODID, "moult"));

    public static final StreamCodec<RegistryFriendlyByteBuf, MoultPayload> STREAM_CODEC = StreamCodec.of(
        (out, moult) -> {
            out.writeVarInt(moult.caster);
            out.writeVarInt(moult.skin);
            out.writeVec3(moult.from);
            out.writeVec3(moult.to);
            out.writeBoolean(moult.strikes);
        },
        in -> new MoultPayload(in.readVarInt(), in.readVarInt(), in.readVec3(), in.readVec3(), in.readBoolean()));

    public static MoultPayload shed(int caster, int skin, Vec3 from, Vec3 to, boolean strikes) {
        return new MoultPayload(caster, skin, from, to, strikes);
    }

    public static MoultPayload missed(int caster) {
        return new MoultPayload(caster, NONE, Vec3.ZERO, Vec3.ZERO, false);
    }

    public boolean missed() {
        return skin == NONE;
    }

    @Override
    public Type<MoultPayload> type() {
        return TYPE;
    }

    public static final class Handler {
        public static void handle(MoultPayload payload, IPayloadContext context) {
            context.enqueueWork(() -> MoultScene.show(payload));
        }
    }
}
