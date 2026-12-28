package net.ctd.ctdmod.network;

import net.ctd.ctdmod.CTDMod;
import net.ctd.ctdmod.client.skill.SkillLight;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.phys.Vec3;
import net.neoforged.neoforge.network.handling.IPayloadContext;

/**
 * Server to clients: the light of a skill that belongs to no sect.
 *
 * @param body  whom it stays on, or {@link #NOBODY}
 * @param at    where it is when it stays on nobody, and where it comes from
 * @param ticks how long it lasts
 */
public record SkillLightPayload(Kind kind, int body, Vec3 at, int ticks) implements CustomPacketPayload {
    public enum Kind { DIAMOND, HEAL, SEAL, SHADOW, BURST, AWAY, BACK }

    public static final int NOBODY = -1;
    /** How far they are seen from, in blocks. */
    private static final double SEEN = 64;

    public static final Type<SkillLightPayload> TYPE = new Type<>(ResourceLocation.fromNamespaceAndPath(CTDMod.MODID, "skill_light"));
    public static final StreamCodec<RegistryFriendlyByteBuf, SkillLightPayload> STREAM_CODEC = StreamCodec.of(
            (out, light) -> {
                out.writeEnum(light.kind);
                out.writeInt(light.body);
                out.writeVec3(light.at);
                out.writeVarInt(light.ticks);
            },
            in -> new SkillLightPayload(in.readEnum(Kind.class), in.readInt(), in.readVec3(), in.readVarInt()));

    /** On a body. */
    public static void show(Kind kind, LivingEntity body, int ticks) {
        CTDNetworking.sendNear((ServerLevel) body.level(), body.position(), SEEN, new SkillLightPayload(kind, body.getId(), body.position(), ticks));
    }

    /** On a body, from the one who gives it. */
    public static void show(Kind kind, LivingEntity body, Vec3 from, int ticks) {
        CTDNetworking.sendNear((ServerLevel) body.level(), body.position(), SEEN, new SkillLightPayload(kind, body.getId(), from, ticks));
    }

    /** At a place. */
    public static void show(Kind kind, ServerLevel level, Vec3 at, int ticks) {
        CTDNetworking.sendNear(level, at, SEEN, new SkillLightPayload(kind, NOBODY, at, ticks));
    }

    @Override
    public Type<SkillLightPayload> type() {
        return TYPE;
    }

    public static final class Handler {
        public static void handle(SkillLightPayload payload, IPayloadContext context) {
            context.enqueueWork(() -> SkillLight.show(payload));
        }
    }
}
