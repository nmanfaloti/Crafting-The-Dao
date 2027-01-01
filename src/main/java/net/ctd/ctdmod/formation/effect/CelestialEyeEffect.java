package net.ctd.ctdmod.formation.effect;

import java.util.List;
import java.util.Map;

import com.mojang.serialization.MapCodec;

import net.ctd.ctdmod.formation.ActiveFormation;
import net.ctd.ctdmod.formation.FormationFriends;
import net.ctd.ctdmod.formation.FormationInsight;
import net.ctd.ctdmod.formation.FormationLevel;
import net.ctd.ctdmod.formation.FormationShape;
import net.ctd.ctdmod.formation.Zone;
import net.ctd.ctdmod.formation.rune.RuneValues;
import net.ctd.ctdmod.formation.rune.effect.RememberVisitsEffect;
import net.ctd.ctdmod.formation.rune.effect.WatchMonstersEffect;
import net.ctd.ctdmod.insight.InsightTooltip;
import net.minecraft.network.chat.Component;
import net.minecraft.util.ExtraCodecs;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.raid.Raider;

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

    @Override
    public List<Component> describe(FormationLevel level) {
        int visits = rememberedVisits.get(level);
        return visits > 0 ? List.of(FormationEffect.line("celestial_eye", visits)) : List.of();
    }

    int visitsKept(ActiveFormation formation) {
        double added = formation.runes().effects(RememberVisitsEffect.class)
                .mapToDouble(applied -> applied.effect().visits() * applied.strength()).sum();
        return rememberedVisits.get(formation.powerLevel()) + (int) Math.round(added);
    }

    /** The zone of the formation, larger with some runes. */
    private static FormationShape watchedZone(ActiveFormation formation) {
        FormationShape shape = formation.shape();
        return new FormationShape(shape.core(),
                Math.round(shape.radius() * formation.runes().change(RuneValues.WATCH_RADIUS, 1, 1)), shape.height(),
                shape.depth(), shape.form());
    }

    @Override
    public Zone zoneOf(ActiveFormation formation) {
        return watchedZone(formation);
    }

    /** The players it does not know, even if it may not hurt them, and the dangerous monsters with some runes. */
    @Override
    public List<LivingEntity> targetsOf(ActiveFormation formation) {
        boolean monsters = formation.runes().effects(WatchMonstersEffect.class).findAny().isPresent();
        return FormationFriends.livingIn(formation, watchedZone(formation),
                entity -> FormationFriends.isIntruder(formation, entity) || monsters && isDangerous(entity));
    }

    private static boolean isDangerous(LivingEntity entity) {
        return entity instanceof Raider || GravityFieldEffect.isBoss(entity);
    }

    /** The invisible ones it reveals, intruders or enemies. */
    static List<LivingEntity> hiddenIn(ActiveFormation formation) {
        return FormationFriends.livingIn(formation, watchedZone(formation), entity -> entity.isInvisible()
                && (FormationFriends.isIntruder(formation, entity) || FormationFriends.isEnemy(formation, entity)));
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
