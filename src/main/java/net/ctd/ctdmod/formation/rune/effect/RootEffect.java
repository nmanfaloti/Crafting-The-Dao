package net.ctd.ctdmod.formation.rune.effect;

import com.mojang.serialization.MapCodec;
import com.mojang.serialization.codecs.RecordCodecBuilder;

import net.ctd.ctdmod.core.definition.CTDMobEffects;
import net.ctd.ctdmod.formation.ActiveFormation;
import net.ctd.ctdmod.formation.FormationFriends;
import net.ctd.ctdmod.formation.effect.GravityFieldEffect;
import net.minecraft.core.particles.BlockParticleOption;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.util.ExtraCodecs;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.level.block.Blocks;

/**
 * Roots hold the enemies of the zone from time to time.
 *
 * @param seconds how long they are held
 * @param every   seconds between two times
 */
public record RootEffect(float seconds, int every) implements RuneEffect {
    private static final int TICKS_PER_SECOND = 20;
    private static final int PARTICLES = 12;
    private static final double SPREAD = 0.25;

    public static final MapCodec<RootEffect> CODEC = RecordCodecBuilder.mapCodec(instance -> instance.group(
            ExtraCodecs.POSITIVE_FLOAT.fieldOf("seconds").forGetter(RootEffect::seconds),
            ExtraCodecs.POSITIVE_INT.fieldOf("every").forGetter(RootEffect::every)
    ).apply(instance, RootEffect::new));

    @Override
    public MapCodec<RootEffect> codec() {
        return CODEC;
    }

    @Override
    public Component describe(float strength) {
        return RuneEffect.line("root", RuneEffect.number(seconds * strength), every);
    }

    /** All formations do it at the same moments, so that they do not hold an enemy one after the other. */
    @Override
    public void tick(ActiveFormation formation, ServerLevel level, float strength) {
        if (level.getGameTime() / TICKS_PER_SECOND % every != 0) {
            return;
        }
        for (LivingEntity enemy : FormationFriends.enemiesIn(formation)) {
            int ticks = CTDMobEffects.ticks(
                    seconds * strength * formation.efficiency() * GravityFieldEffect.weaknessOf(enemy));
            CTDMobEffects.give(enemy, CTDMobEffects.SLOWED, 1, ticks);
            CTDMobEffects.give(enemy, CTDMobEffects.WEIGHED_DOWN, 1, ticks);
            level.sendParticles(new BlockParticleOption(ParticleTypes.BLOCK, Blocks.MANGROVE_ROOTS.defaultBlockState()),
                    enemy.getX(), enemy.getY() + SPREAD, enemy.getZ(), PARTICLES, SPREAD, SPREAD, SPREAD, 0);
        }
    }
}
