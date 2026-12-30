package net.ctd.ctdmod.formation.trap;

import java.util.List;
import java.util.Map;

import com.mojang.serialization.Codec;
import com.mojang.serialization.MapCodec;
import com.mojang.serialization.codecs.RecordCodecBuilder;

import net.ctd.ctdmod.formation.ActiveFormation;
import net.ctd.ctdmod.formation.FormationFriends;
import net.ctd.ctdmod.formation.FormationInsight;
import net.ctd.ctdmod.formation.FormationLevel;
import net.ctd.ctdmod.formation.effect.FormationEffect;
import net.ctd.ctdmod.formation.effect.FormationTicker;
import net.ctd.ctdmod.formation.effect.GravityFieldEffect;
import net.ctd.ctdmod.formation.rune.RuneValues;
import net.ctd.ctdmod.insight.InsightTooltip;
import net.minecraft.network.chat.Component;
import net.minecraft.util.ExtraCodecs;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;

/**
 * Locks up the enemies who enter its zone, see {@link Prison}.
 *
 * @param seconds        for each level, how long
 * @param captureTicks   energy used by each enemy locked up, in ticks of normal use
 * @param maxPrisoners   how many it holds at the same time
 * @param bossShare      share of this time for the bosses
 * @param playerSeconds  how long a player can be held without a break, whatever the runes add
 * @param respiteSeconds how long a player who was held cannot be held again
 */
public record PrisonEffect(Map<FormationLevel, Integer> seconds, int captureTicks, int maxPrisoners, float bossShare,
        int playerSeconds, int respiteSeconds)
        implements FormationEffect {
    static final int TICKS_PER_SECOND = 20;

    public static final MapCodec<PrisonEffect> CODEC = RecordCodecBuilder.mapCodec(instance -> instance.group(
            FormationLevel.perLevelCodec(ExtraCodecs.POSITIVE_INT).fieldOf("seconds").forGetter(PrisonEffect::seconds),
            ExtraCodecs.NON_NEGATIVE_INT.fieldOf("capture_ticks").forGetter(PrisonEffect::captureTicks),
            ExtraCodecs.POSITIVE_INT.fieldOf("max_prisoners").forGetter(PrisonEffect::maxPrisoners),
            Codec.floatRange(0, 1).fieldOf("boss_share").forGetter(PrisonEffect::bossShare),
            ExtraCodecs.POSITIVE_INT.fieldOf("player_seconds").forGetter(PrisonEffect::playerSeconds),
            ExtraCodecs.NON_NEGATIVE_INT.fieldOf("respite_seconds").forGetter(PrisonEffect::respiteSeconds)
    ).apply(instance, PrisonEffect::new));

    @Override
    public MapCodec<PrisonEffect> codec() {
        return CODEC;
    }

    @Override
    public List<Component> describe(FormationLevel level) {
        return List.of(FormationEffect.line("prison", seconds.get(level)),
                FormationEffect.line("prison.cost", FormationEffect.seconds(captureTicks)),
                FormationEffect.line("prison.max", maxPrisoners),
                FormationEffect.line("prison.player", playerSeconds, respiteSeconds),
                FormationEffect.line("prison.boss", FormationEffect.percent(bossShare)));
    }

    int ticksFor(ActiveFormation formation, LivingEntity enemy) {
        float time = formation.runes().limit(RuneValues.PRISON_SECONDS, seconds.get(formation.powerLevel())
                * formation.runes().change(RuneValues.PRISON_TIME, 1, 1));
        float held = time * (GravityFieldEffect.isBoss(enemy) ? bossShare : 1);
        return Math.round(TICKS_PER_SECOND * (enemy instanceof Player ? Math.min(held, playerSeconds) : held));
    }

    int captureTicksFor(ActiveFormation formation) {
        return Math.round(captureTicks * formation.runes().change(RuneValues.CAPTURE_COST, 1, 1));
    }

    /** Those a formation holds now, on the server. */
    public static List<LivingEntity> prisonersOf(ActiveFormation formation) {
        return FormationFriends.livingIn(formation, formation.shape(),
                entity -> Confinement.holding(entity).filter(prison -> prison == formation).isPresent());
    }

    /** Its runes only act on its prisoners. */
    @Override
    public List<LivingEntity> targetsOf(ActiveFormation formation) {
        return prisonersOf(formation);
    }

    @Override
    public boolean bars(ActiveFormation formation, LivingEntity entity) {
        return FormationFriends.isEnemy(formation, entity);
    }

    @Override
    public FormationTicker start(ActiveFormation formation) {
        return new Prison(formation, this);
    }

    /** Its walls are seen while it holds someone. */
    @Override
    public boolean isReady(ActiveFormation formation) {
        long now = formation.level().getGameTime();
        return Prisoner.listOf(formation).stream().anyMatch(prisoner -> !prisoner.away() && prisoner.isHeldAt(now));
    }

    @Override
    public void addInsight(ActiveFormation formation, InsightTooltip tooltip) {
        long now = formation.level().getGameTime();
        List<Prisoner> prisoners = Prisoner.listOf(formation).stream().filter(one -> one.isHeldAt(now)).toList();
        if (!prisoners.isEmpty()) {
            tooltip.detail(Component.translatable(FormationInsight.KEY + "prisoners", prisoners.size()));
        }
    }
}
