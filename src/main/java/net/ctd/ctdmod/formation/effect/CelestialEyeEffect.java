package net.ctd.ctdmod.formation.effect;

import java.util.List;
import java.util.Map;

import com.mojang.serialization.MapCodec;

import net.ctd.ctdmod.formation.ActiveFormation;
import net.ctd.ctdmod.formation.FormationInsight;
import net.ctd.ctdmod.formation.FormationLevel;
import net.ctd.ctdmod.formation.rune.effect.RememberVisitsEffect;
import net.ctd.ctdmod.insight.InsightTooltip;
import net.minecraft.network.chat.Component;
import net.minecraft.util.ExtraCodecs;

/**
 * Tells the owner who enters the zone and reveals those who are invisible, see {@link CelestialEye}.
 *
 * @param rememberedVisits for each level, how many of the last visits are kept
 */
public record CelestialEyeEffect(Map<FormationLevel, Integer> rememberedVisits) implements FormationEffect {
    private static final int TICKS_PER_MINUTE = 1200;

    public static final MapCodec<CelestialEyeEffect> CODEC = FormationLevel
            .perLevelCodec(ExtraCodecs.NON_NEGATIVE_INT).fieldOf("remembered_visits")
            .xmap(CelestialEyeEffect::new, CelestialEyeEffect::rememberedVisits);

    @Override
    public MapCodec<CelestialEyeEffect> codec() {
        return CODEC;
    }

    int visitsKept(ActiveFormation formation) {
        double added = formation.runes().effects(RememberVisitsEffect.class)
                .mapToDouble(applied -> applied.effect().visits() * applied.strength()).sum();
        return rememberedVisits.get(formation.powerLevel()) + (int) Math.round(added);
    }

    @Override
    public FormationTicker start(ActiveFormation formation) {
        return new CelestialEye(formation, this);
    }

    @Override
    public void addInsight(ActiveFormation formation, InsightTooltip tooltip) {
        long now = formation.level().getGameTime();
        List<Visit> visits = Visit.listOf(formation);
        for (Visit visit : visits.subList(0, Math.min(visits.size(), visitsKept(formation)))) {
            tooltip.detail(Component.translatable(FormationInsight.KEY + "visit", visit.name(),
                    Math.max(0, now - visit.time()) / TICKS_PER_MINUTE));
        }
    }
}
