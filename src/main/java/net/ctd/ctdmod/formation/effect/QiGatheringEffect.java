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
import net.minecraft.util.Mth;
import net.minecraft.world.phys.Vec3;

/**
 * Gathers the Qi of the zone at its centre: players meditating inside gain more Qi.
 *
 * @param centerMultiplier for each level, what the Qi gain is multiplied by at the core
 */
public record QiGatheringEffect(Map<FormationLevel, Float> centerMultiplier) implements FormationEffect {
    /** Share of the bonus left at the edge of the zone. */
    private static final float EDGE_SHARE = 0.5f;

    public static final MapCodec<QiGatheringEffect> CODEC = FormationLevel
            .perLevelCodec(Codec.floatRange(1f, Float.MAX_VALUE)).fieldOf("center_multiplier")
            .xmap(QiGatheringEffect::new, QiGatheringEffect::centerMultiplier);

    @Override
    public MapCodec<QiGatheringEffect> codec() {
        return CODEC;
    }

    @Override
    public List<Component> describe(FormationLevel level) {
        float center = centerMultiplier.get(level);
        return List.of(FormationEffect.line("qi_gathering", RuneEffect.number(center),
                RuneEffect.number(1 + (center - 1) * EDGE_SHARE)));
    }

    /** What the Qi gain is multiplied by at a position of the formation's zone. */
    public float multiplierAt(ActiveFormation formation, Vec3 position) {
        ActiveRunes runes = formation.runes();
        float bonus = (centerMultiplier.get(formation.powerLevel()) - 1f) * runes.change(RuneValues.QI_BONUS, 1, 1);
        double share = Mth.lerp(formation.shape().distanceRatio(position), 1,
                runes.change(RuneValues.EDGE_SHARE, EDGE_SHARE, 1));
        return runes.limit(RuneValues.QI_GAIN, (float) (1 + bonus * share * formation.efficiency()));
    }
}
