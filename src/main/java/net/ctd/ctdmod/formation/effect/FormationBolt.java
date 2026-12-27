package net.ctd.ctdmod.formation.effect;

import net.ctd.ctdmod.formation.ActiveFormation;
import net.ctd.ctdmod.network.BoltPayload;
import net.minecraft.core.BlockPos;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.level.ChunkPos;
import net.minecraft.world.phys.Vec3;
import net.neoforged.neoforge.network.PacketDistributor;

/** A small violet lightning given by a rune. It only hurts its target: no fire, no charged creeper. */
public final class FormationBolt {
    private FormationBolt() {
    }

    /** Strikes an enemy. The damage already has the strength of the rune. */
    public static void strike(ActiveFormation formation, LivingEntity target, float damage) {
        show((ServerLevel) target.level(), target.position());
        target.hurt(target.damageSources().source(FormationStrike.THUNDER),
                FormationStrike.runeDamageOf(formation, damage));
    }

    /** Only what is seen and heard of it. */
    public static void show(ServerLevel level, Vec3 place) {
        PacketDistributor.sendToPlayersTrackingChunk(level, new ChunkPos(BlockPos.containing(place)),
                new BoltPayload(place));
        level.sendParticles(ParticleTypes.ELECTRIC_SPARK, place.x, place.y + 0.5, place.z, 10, 0.3, 0.4, 0.3, 0.1);
        level.playSound(null, place.x, place.y, place.z, SoundEvents.LIGHTNING_BOLT_IMPACT, SoundSource.BLOCKS, 0.4f,
                1.6f);
    }
}
