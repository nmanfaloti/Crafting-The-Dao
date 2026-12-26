package net.ctd.ctdmod.formation.rune.effect;

import java.util.Comparator;

import com.mojang.serialization.MapCodec;
import com.mojang.serialization.codecs.RecordCodecBuilder;

import net.ctd.ctdmod.formation.ActiveFormation;
import net.ctd.ctdmod.formation.FormationFriends;
import net.ctd.ctdmod.formation.FormationManager;
import net.ctd.ctdmod.formation.effect.FormationStun;
import net.ctd.ctdmod.formation.effect.GravityFieldEffect;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.util.ExtraCodecs;
import net.minecraft.world.phys.Vec3;

/**
 * Holds the enemy closest to the centre from time to time, see {@link FormationStun}. Overlapping zones do not add up.
 *
 * @param seconds how long
 * @param every   seconds between two times
 */
public record HoldNearestEffect(float seconds, int every) implements RuneEffect {
    public static final MapCodec<HoldNearestEffect> CODEC = RecordCodecBuilder.mapCodec(instance -> instance.group(
            ExtraCodecs.POSITIVE_FLOAT.fieldOf("seconds").forGetter(HoldNearestEffect::seconds),
            ExtraCodecs.POSITIVE_INT.fieldOf("every").forGetter(HoldNearestEffect::every)
    ).apply(instance, HoldNearestEffect::new));

    @Override
    public MapCodec<HoldNearestEffect> codec() {
        return CODEC;
    }

    @Override
    public Component describe(float strength) {
        return RuneEffect.line("hold_nearest", RuneEffect.number(seconds * strength), every);
    }

    @Override
    public void tick(ActiveFormation formation, ServerLevel level, float strength) {
        if (!RuneEffect.isMoment(level, every)) {
            return;
        }
        Vec3 center = formation.shape().core().getCenter();
        FormationFriends.enemiesIn(formation).stream()
                .sorted(Comparator.comparingDouble(enemy -> enemy.distanceToSqr(center)))
                .filter(enemy -> !GravityFieldEffect.isBoss(enemy) && FormationManager.isStrongestAt(formation,
                        enemy.position(), one -> one.runes().total(HoldNearestEffect.class,
                                HoldNearestEffect::seconds)))
                .findFirst().ifPresent(enemy -> {
                    CombinationLight.show(formation, enemy, 16);
                    FormationStun.hold(enemy, seconds * strength * formation.efficiency());
                });
    }
}
