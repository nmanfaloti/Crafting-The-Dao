package net.ctd.ctdmod.formation.effect;

import java.util.List;
import java.util.Map;

import com.mojang.serialization.Codec;
import com.mojang.serialization.MapCodec;

import net.ctd.ctdmod.formation.ActiveFormation;
import net.ctd.ctdmod.formation.FormationLevel;
import net.ctd.ctdmod.formation.rune.ActiveRunes;
import net.ctd.ctdmod.formation.rune.RuneValues;
import net.ctd.ctdmod.formation.rune.effect.RuneEffect;
import net.minecraft.network.chat.Component;

/**
 * Makes the plants of the zone grow faster and keeps its farmland wet, see {@link EternalSpring}.
 *
 * @param growth for each level, what the speed of the plants is multiplied by
 */
public record EternalSpringEffect(Map<FormationLevel, Float> growth) implements FormationEffect {
    public static final MapCodec<EternalSpringEffect> CODEC = FormationLevel
            .perLevelCodec(Codec.floatRange(1, Float.MAX_VALUE)).fieldOf("growth")
            .xmap(EternalSpringEffect::new, EternalSpringEffect::growth);

    @Override
    public MapCodec<EternalSpringEffect> codec() {
        return CODEC;
    }

    @Override
    public List<Component> describe(FormationLevel level) {
        return List.of(FormationEffect.line("eternal_spring", RuneEffect.number(growth.get(level))));
    }

    /** Share of the normal speed of the plants added to it. */
    float addedSpeed(ActiveFormation formation) {
        ActiveRunes runes = formation.runes();
        float speed = runes.limit(RuneValues.PLANT_SPEED,
                growth.get(formation.powerLevel()) * runes.change(RuneValues.PLANT_GROWTH, 1, 1));
        return (speed - 1) * formation.efficiency();
    }

    @Override
    public FormationTicker start(ActiveFormation formation) {
        return new EternalSpring(formation, this);
    }
}
