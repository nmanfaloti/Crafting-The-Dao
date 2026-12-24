package net.ctd.ctdmod.formation.trap;

import java.util.List;
import java.util.Map;
import java.util.Optional;

import com.mojang.serialization.Codec;
import com.mojang.serialization.MapCodec;
import com.mojang.serialization.codecs.RecordCodecBuilder;

import net.ctd.ctdmod.formation.ActiveFormation;
import net.ctd.ctdmod.formation.FormationFriends;
import net.ctd.ctdmod.formation.FormationLevel;
import net.ctd.ctdmod.formation.FormationManager;
import net.ctd.ctdmod.formation.effect.FormationEffect;
import net.ctd.ctdmod.formation.effect.FormationTicker;
import net.ctd.ctdmod.formation.effect.GravityFieldEffect;
import net.ctd.ctdmod.formation.rune.RuneValues;
import net.ctd.ctdmod.formation.rune.effect.RuneEffect;
import net.minecraft.network.chat.Component;
import net.minecraft.util.ExtraCodecs;
import net.minecraft.world.entity.LivingEntity;

/**
 * Blinds the enemies of the zone, and makes the players among them see monsters that do not exist, see {@link Mist}.
 *
 * @param powers        what it does at each level
 * @param returnSeconds time before another monster takes the place of one that was destroyed
 */
public record MistEffect(Map<FormationLevel, Power> powers, int returnSeconds) implements FormationEffect {
    /**
     * @param sight    how far the enemies see, in blocks
     * @param monsters how many monsters each player sees
     */
    public record Power(float sight, int monsters) {
        static final Codec<Power> CODEC = RecordCodecBuilder.create(instance -> instance.group(
                ExtraCodecs.POSITIVE_FLOAT.fieldOf("sight").forGetter(Power::sight),
                ExtraCodecs.NON_NEGATIVE_INT.fieldOf("monsters").forGetter(Power::monsters)
        ).apply(instance, Power::new));
    }

    public static final MapCodec<MistEffect> CODEC = RecordCodecBuilder.mapCodec(instance -> instance.group(
            FormationLevel.perLevelCodec(Power.CODEC).fieldOf("powers").forGetter(MistEffect::powers),
            ExtraCodecs.NON_NEGATIVE_INT.fieldOf("return_seconds").forGetter(MistEffect::returnSeconds)
    ).apply(instance, MistEffect::new));

    @Override
    public MapCodec<MistEffect> codec() {
        return CODEC;
    }

    @Override
    public List<Component> describe(FormationLevel level) {
        Power power = powers.get(level);
        return List.of(FormationEffect.line("mist", RuneEffect.number(power.sight())),
                FormationEffect.line("mist.monsters", power.monsters()),
                FormationEffect.line("mist.return", returnSeconds));
    }

    float sightOf(ActiveFormation formation) {
        return powers.get(formation.powerLevel()).sight() * formation.runes().change(RuneValues.SIGHT, 1, 1);
    }

    int monstersOf(ActiveFormation formation) {
        return Math.round(formation.runes().change(RuneValues.FAKE_MONSTERS,
                powers.get(formation.powerLevel()).monsters(), 1));
    }

    /** The mist an enemy is in. Where several overlap, only the thickest one counts. */
    static Optional<ActiveFormation> around(LivingEntity enemy) {
        return FormationManager.strongestAt(enemy.level(), enemy.position(), formation ->
                formation.formation().effect() instanceof MistEffect effect && !GravityFieldEffect.isBoss(enemy)
                        && FormationFriends.isEnemy(formation, enemy) ? 1 / effect.sightOf(formation) : 0);
    }

    @Override
    public FormationTicker start(ActiveFormation formation) {
        return new Mist(formation, this);
    }
}
