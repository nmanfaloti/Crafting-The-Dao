package net.ctd.ctdmod.network;

import java.util.List;

import net.ctd.ctdmod.CTDMod;
import net.ctd.ctdmod.client.combat.Afterimage;
import net.ctd.ctdmod.client.combat.anim.CombatAnimator;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.Vec3;
import net.neoforged.neoforge.network.handling.IPayloadContext;

/**
 * Server to clients: someone dodged at the last moment.
 *
 * @param from   where they were
 * @param slowed the creatures that are left behind, for this many ticks
 */
public record PerfectDodgePayload(int entity, Vec3 from, List<Integer> slowed, int ticks) implements CustomPacketPayload {
    public static final Type<PerfectDodgePayload> TYPE = new Type<>(ResourceLocation.fromNamespaceAndPath(CTDMod.MODID, "perfect_dodge"));

    public static final StreamCodec<RegistryFriendlyByteBuf, PerfectDodgePayload> STREAM_CODEC = StreamCodec.composite(
        ByteBufCodecs.VAR_INT, PerfectDodgePayload::entity, ByteBufCodecs.VECTOR3F.map(Vec3::new, Vec3::toVector3f), PerfectDodgePayload::from,
        ByteBufCodecs.VAR_INT.apply(ByteBufCodecs.list()), PerfectDodgePayload::slowed, ByteBufCodecs.VAR_INT, PerfectDodgePayload::ticks, PerfectDodgePayload::new);

    @Override
    public Type<PerfectDodgePayload> type() {
        return TYPE;
    }

    public static final class Handler {
        public static void handle(PerfectDodgePayload payload, IPayloadContext context) {
            context.enqueueWork(() -> {
                Level level = context.player().level();
                if (level.getEntity(payload.entity()) instanceof LivingEntity body) {
                    Afterimage.leave(body, payload.from());
                }
                payload.slowed().forEach(id -> CombatAnimator.slow(level.getEntity(id), payload.ticks()));
            });
        }
    }
}
