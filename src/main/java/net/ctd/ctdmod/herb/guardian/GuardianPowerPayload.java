package net.ctd.ctdmod.herb.guardian;

import net.ctd.ctdmod.CTDMod;
import net.ctd.ctdmod.client.creature.GuardianPowerEffect;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.phys.Vec3;
import net.neoforged.neoforge.network.handling.IPayloadContext;

/**
 * A guardian gathers its strength for its great blow, see {@link GuardianPower}.
 *
 * @param foot   where it stands
 * @param aim    where the blow will fall, or towards what
 * @param before ticks until then
 */
public record GuardianPowerPayload(int guardian, GuardianKind kind, Vec3 foot, Vec3 aim, int before) implements CustomPacketPayload {
    public static final Type<GuardianPowerPayload> TYPE = new Type<>(ResourceLocation.fromNamespaceAndPath(CTDMod.MODID, "guardian_power"));
    public static final StreamCodec<FriendlyByteBuf, GuardianPowerPayload> STREAM_CODEC = StreamCodec.of((buf, power) -> {
        buf.writeVarInt(power.guardian);
        buf.writeEnum(power.kind);
        buf.writeVec3(power.foot);
        buf.writeVec3(power.aim);
        buf.writeVarInt(power.before);
    }, buf -> new GuardianPowerPayload(buf.readVarInt(), buf.readEnum(GuardianKind.class), buf.readVec3(), buf.readVec3(), buf.readVarInt()));

    @Override
    public Type<GuardianPowerPayload> type() {
        return TYPE;
    }

    /** On the client. */
    public static void handle(GuardianPowerPayload power, IPayloadContext context) {
        context.enqueueWork(() -> GuardianPowerEffect.play(power));
    }
}
