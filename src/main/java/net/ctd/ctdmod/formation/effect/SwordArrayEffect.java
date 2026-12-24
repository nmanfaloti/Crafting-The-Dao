package net.ctd.ctdmod.formation.effect;

import java.util.List;
import java.util.Map;

import com.mojang.serialization.Codec;
import com.mojang.serialization.MapCodec;
import com.mojang.serialization.codecs.RecordCodecBuilder;

import net.ctd.ctdmod.formation.ActiveFormation;
import net.ctd.ctdmod.formation.FormationLevel;
import net.ctd.ctdmod.formation.rune.RuneValues;
import net.ctd.ctdmod.formation.rune.effect.RuneEffect;
import net.minecraft.network.chat.Component;
import net.minecraft.util.ExtraCodecs;

/**
 * Swords of Qi turn over the zone and rush at the enemies that enter it, see {@link SwordArray}.
 *
 * @param powers          what the swords are at each level
 * @param energyPerStrike energy used by each hit, in ticks of normal use
 */
public record SwordArrayEffect(Map<FormationLevel, Power> powers, int energyPerStrike) implements FormationEffect {
    /** From a hit until the sword can leave again. */
    private static final int RETURN_TICKS = 60;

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

    @Override
    public List<Component> describe(FormationLevel level) {
        Power power = powers.get(level);
        return List.of(FormationEffect.line("sword_array", power.swords(), RuneEffect.number(power.damage())),
                FormationEffect.line("sword_array.cost", FormationEffect.seconds(energyPerStrike)));
    }

    public Power powerOf(ActiveFormation formation) {
        return powers.get(formation.powerLevel());
    }

    /** From a hit until the sword can leave again, with the runes. Also known on the client. */
    public static int returnTicks(ActiveFormation formation) {
        return Math.round(RETURN_TICKS * formation.runes().change(RuneValues.RECHARGE, 1, 1)
                * formation.protectedValue(RuneValues.LINKED_RECHARGE, 1));
    }

    @Override
    public FormationTicker start(ActiveFormation formation) {
        return new SwordArray(formation, this);
    }
}
