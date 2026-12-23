package net.ctd.ctdmod.formation.effect;

import java.util.Map;

import com.mojang.serialization.Codec;
import com.mojang.serialization.MapCodec;

import net.ctd.ctdmod.formation.ActiveFormation;
import net.ctd.ctdmod.formation.FormationLevel;
import net.minecraft.util.Mth;
import net.minecraft.world.phys.Vec3;

/**
 * Gathers the Qi of the zone at its centre: players meditating inside gain more Qi.
 *
 * @param centerMultiplier for each level of the owner, what the Qi gain is multiplied by at the core
 */
public record QiGatheringEffect(Map<FormationLevel, Float> centerMultiplier) implements FormationEffect {
    /** Share of the bonus left at the edge of the zone. */
    private static final double EDGE_SHARE = 0.5;

    public static final MapCodec<QiGatheringEffect> CODEC = FormationLevel
            .perLevelCodec(Codec.floatRange(1f, Float.MAX_VALUE)).fieldOf("center_multiplier")
            .xmap(QiGatheringEffect::new, QiGatheringEffect::centerMultiplier);

    @Override
    public MapCodec<QiGatheringEffect> codec() {
        return CODEC;
    }

    /** What the Qi gain is multiplied by at a position of the formation's zone. */
    public float multiplierAt(ActiveFormation formation, Vec3 position) {
        float bonus = centerMultiplier.get(formation.ownerLevel()) - 1f;
        double share = Mth.lerp(formation.shape().distanceRatio(position), 1, EDGE_SHARE);
        return (float) (1 + bonus * share * formation.efficiency());
    }
}
