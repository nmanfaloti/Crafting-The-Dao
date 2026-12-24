package net.ctd.ctdmod.formation.effect;

import java.util.Map;

import com.mojang.serialization.Codec;
import com.mojang.serialization.MapCodec;
import com.mojang.serialization.codecs.RecordCodecBuilder;

import net.ctd.ctdmod.formation.ActiveFormation;
import net.ctd.ctdmod.formation.FormationLevel;
import net.minecraft.util.ExtraCodecs;

/**
 * Swords of Qi turn over the zone and rush at the enemies that enter it, see {@link SwordArray}.
 *
 * @param powers          what the swords are at each level
 * @param energyPerStrike energy used by each hit, in ticks of normal use
 */
public record SwordArrayEffect(Map<FormationLevel, Power> powers, int energyPerStrike) implements FormationEffect {
    /**
     * @param swords how many there are
     * @param damage of each hit
     */
    public record Power(int swords, float damage) {
        static final Codec<Power> CODEC = RecordCodecBuilder.create(instance -> instance.group(
                ExtraCodecs.POSITIVE_INT.fieldOf("swords").forGetter(Power::swords),
                ExtraCodecs.POSITIVE_FLOAT.fieldOf("damage").forGetter(Power::damage)
        ).apply(instance, Power::new));
    }

    public static final MapCodec<SwordArrayEffect> CODEC = RecordCodecBuilder.mapCodec(instance -> instance.group(
            FormationLevel.perLevelCodec(Power.CODEC).fieldOf("powers").forGetter(SwordArrayEffect::powers),
            ExtraCodecs.NON_NEGATIVE_INT.fieldOf("energy_per_strike").forGetter(SwordArrayEffect::energyPerStrike)
    ).apply(instance, SwordArrayEffect::new));

    @Override
    public MapCodec<SwordArrayEffect> codec() {
        return CODEC;
    }

    public Power powerOf(ActiveFormation formation) {
        return powers.get(formation.powerLevel());
    }

    @Override
    public FormationTicker start(ActiveFormation formation) {
        return new SwordArray(formation, this);
    }
}
