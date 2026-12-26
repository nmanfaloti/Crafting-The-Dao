package net.ctd.ctdmod.formation.rune.effect;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.Optional;

import com.mojang.serialization.Codec;
import com.mojang.serialization.MapCodec;
import com.mojang.serialization.codecs.RecordCodecBuilder;

import net.ctd.ctdmod.formation.ActiveFormation;
import net.ctd.ctdmod.formation.FormationFriends;
import net.ctd.ctdmod.formation.FormationManager;
import net.ctd.ctdmod.formation.effect.FormationBolt;
import net.minecraft.Util;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.util.ExtraCodecs;
import net.minecraft.world.entity.LivingEntity;

/**
 * A {@link FormationBolt} falls on an enemy of the zone from time to time, then jumps from one to the next. Overlapping
 * zones do not add up.
 *
 * @param seconds between two lightnings
 * @param jumps   how many more enemies it can reach
 * @param blocks  how far it can jump
 * @param loss    share of its damage it loses at each jump
 */
public record ChainLightningEffect(float damage, int seconds, int jumps, float blocks, float loss)
        implements RuneEffect {
    public static final MapCodec<ChainLightningEffect> CODEC = RecordCodecBuilder.mapCodec(instance -> instance.group(
            ExtraCodecs.POSITIVE_FLOAT.fieldOf("damage").forGetter(ChainLightningEffect::damage),
            ExtraCodecs.POSITIVE_INT.fieldOf("seconds").forGetter(ChainLightningEffect::seconds),
            ExtraCodecs.POSITIVE_INT.fieldOf("jumps").forGetter(ChainLightningEffect::jumps),
            ExtraCodecs.POSITIVE_FLOAT.fieldOf("blocks").forGetter(ChainLightningEffect::blocks),
            Codec.floatRange(0, 1).fieldOf("loss").forGetter(ChainLightningEffect::loss)
    ).apply(instance, ChainLightningEffect::new));

    @Override
    public MapCodec<ChainLightningEffect> codec() {
        return CODEC;
    }

    @Override
    public Component describe(float strength) {
        return RuneEffect.line("chain_lightning", seconds, RuneEffect.number(damage * strength), jumps,
                RuneEffect.number(blocks), RuneEffect.number(loss * 100));
    }

    @Override
    public void tick(ActiveFormation formation, ServerLevel level, float strength) {
        if (!RuneEffect.isMoment(level, seconds)) {
            return;
        }
        List<LivingEntity> left = new ArrayList<>(FormationFriends.enemiesIn(formation));
        left.removeIf(enemy -> !FormationManager.isStrongestAt(formation, enemy.position(),
                one -> one.runes().total(ChainLightningEffect.class, ChainLightningEffect::damage)));
        Optional<LivingEntity> target = Util.getRandomSafe(left, level.getRandom());
        float power = damage * strength;
        for (int struck = 0; target.isPresent() && struck <= jumps; struck++) {
            LivingEntity from = target.get();
            left.remove(from);
            target = left.stream().filter(enemy -> enemy.closerThan(from, blocks))
                    .min(Comparator.comparingDouble(from::distanceToSqr));
            if (struck < jumps) {
                target.ifPresent(next -> CombinationLight.trace(formation, from, next));
            }
            FormationBolt.strike(formation, from, power);
            power *= 1 - loss;
        }
    }
}
