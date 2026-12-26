package net.ctd.ctdmod.formation.rune.effect;

import java.util.Comparator;

import com.mojang.serialization.Codec;
import com.mojang.serialization.MapCodec;
import com.mojang.serialization.codecs.RecordCodecBuilder;

import net.ctd.ctdmod.CTDMod;
import net.ctd.ctdmod.core.definition.CTDMobEffects;
import net.ctd.ctdmod.formation.ActiveFormation;
import net.ctd.ctdmod.formation.FormationFriends;
import net.ctd.ctdmod.formation.FormationManager;
import net.ctd.ctdmod.formation.effect.FormationStrike;
import net.ctd.ctdmod.formation.effect.StrikeEchoes;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.util.ExtraCodecs;
import net.minecraft.world.entity.LivingEntity;
import net.neoforged.bus.api.EventPriority;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.event.entity.living.LivingDeathEvent;

/**
 * The spirit of an enemy who dies in the zone strikes another one. Overlapping zones do not add up.
 *
 * @param blocks  how far the spirit goes
 * @param slow    share of its speed the enemy it strikes loses
 * @param seconds how long
 */
@EventBusSubscriber(modid = CTDMod.MODID)
public record ReleaseSpiritEffect(float damage, float blocks, float slow, float seconds) implements RuneEffect {
    /** Ticks the spirit takes to reach the other enemy. */
    private static final int FLIGHT_TICKS = 10;
    public static final MapCodec<ReleaseSpiritEffect> CODEC = RecordCodecBuilder.mapCodec(instance -> instance.group(
            ExtraCodecs.POSITIVE_FLOAT.fieldOf("damage").forGetter(ReleaseSpiritEffect::damage),
            ExtraCodecs.POSITIVE_FLOAT.fieldOf("blocks").forGetter(ReleaseSpiritEffect::blocks),
            Codec.floatRange(0, 1).fieldOf("slow").forGetter(ReleaseSpiritEffect::slow),
            ExtraCodecs.POSITIVE_FLOAT.fieldOf("seconds").forGetter(ReleaseSpiritEffect::seconds)
    ).apply(instance, ReleaseSpiritEffect::new));

    @Override
    public MapCodec<ReleaseSpiritEffect> codec() {
        return CODEC;
    }

    @Override
    public Component describe(float strength) {
        return RuneEffect.line("release_spirit", RuneEffect.number(blocks), RuneEffect.number(damage * strength),
                RuneEffect.number(slow * 100), RuneEffect.number(seconds));
    }

    /** Last, as something may save the enemy. */
    @SubscribeEvent(priority = EventPriority.LOWEST)
    public static void onDeath(LivingDeathEvent event) {
        LivingEntity dead = event.getEntity();
        if (!dead.level().isClientSide()) {
            FormationManager.strongestAt(dead.level(), dead.position(), formation -> powerFrom(formation, dead))
                    .ifPresent(formation -> formation.runes().effects(ReleaseSpiritEffect.class).findFirst()
                            .ifPresent(applied -> applied.effect().release(formation, dead, applied.strength())));
        }
    }

    private static double powerFrom(ActiveFormation formation, LivingEntity dead) {
        double power = formation.runes().total(ReleaseSpiritEffect.class, ReleaseSpiritEffect::damage);
        return power > 0 && FormationFriends.isEnemyEvenDead(formation, dead) ? power * formation.efficiency() : 0;
    }

    private void release(ActiveFormation formation, LivingEntity dead, float strength) {
        FormationFriends.enemiesInAround(formation, dead, blocks).stream().filter(enemy -> enemy != dead)
                .min(Comparator.comparingDouble(dead::distanceToSqr)).ifPresent(enemy -> {
                    CombinationLight.trace(formation, dead, enemy);
                    ((ServerLevel) dead.level()).sendParticles(ParticleTypes.SCULK_SOUL, dead.getX(), dead.getY(0.5),
                            dead.getZ(), 4, 0.2, 0.3, 0.2, 0.02);
                    CTDMobEffects.give(enemy, CTDMobEffects.SLOWED, slow, FLIGHT_TICKS + CTDMobEffects.ticks(seconds));
                    StrikeEchoes.add(formation, enemy, FormationStrike.runeDamageOf(formation, damage * strength),
                            FLIGHT_TICKS);
                });
    }
}
