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
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.util.ExtraCodecs;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;

/**
 * Locks up the enemies of the zone when its owner clicks on the centre, see {@link Prison}.
 *
 * @param seconds   for each level, how long
 * @param recharge  seconds before it can be used again
 * @param bossShare share of this time for the bosses
 */
public record PrisonEffect(Map<FormationLevel, Integer> seconds, int recharge, float bossShare)
        implements FormationEffect {
    static final int TICKS_PER_SECOND = 20;

    public static final MapCodec<PrisonEffect> CODEC = RecordCodecBuilder.mapCodec(instance -> instance.group(
            FormationLevel.perLevelCodec(ExtraCodecs.POSITIVE_INT).fieldOf("seconds").forGetter(PrisonEffect::seconds),
            ExtraCodecs.NON_NEGATIVE_INT.fieldOf("recharge").forGetter(PrisonEffect::recharge),
            Codec.floatRange(0, 1).fieldOf("boss_share").forGetter(PrisonEffect::bossShare)
    ).apply(instance, PrisonEffect::new));

    @Override
    public MapCodec<PrisonEffect> codec() {
        return CODEC;
    }

    @Override
    public List<Component> describe(FormationLevel level) {
        return List.of(FormationEffect.line("prison", seconds.get(level)),
                FormationEffect.line("prison.recharge", recharge),
                FormationEffect.line("prison.boss", FormationEffect.percent(bossShare)));
    }

    int ticksFor(ActiveFormation formation, LivingEntity enemy) {
        float time = formation.runes().limit(RuneValues.PRISON_SECONDS, seconds.get(formation.powerLevel())
                * formation.runes().change(RuneValues.PRISON_TIME, 1, 1));
        return Math.round(time * TICKS_PER_SECOND * (GravityFieldEffect.isBoss(enemy) ? bossShare : 1));
    }

    int rechargeTicks(ActiveFormation formation) {
        return Math.round(recharge * TICKS_PER_SECOND * formation.runes().change(RuneValues.RECHARGE, 1, 1)
                * formation.protectedValue(RuneValues.LINKED_RECHARGE, 1));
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
    public FormationTicker start(ActiveFormation formation) {
        return new Prison(formation);
    }

    /** With an empty hand: locks the enemies up, or turns it off while sneaking. */
    @Override
    public boolean useCenter(ActiveFormation formation, Player player) {
        if (!player.getMainHandItem().isEmpty() || player.isShiftKeyDown() || !formation.canBeUsedBy(player)) {
            return false;
        }
        if (player instanceof ServerPlayer owner) {
            Prison.lockUp(formation, this, owner);
        }
        return true;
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
        long left = Prison.readyTime(formation) - now;
        if (left > 0) {
            tooltip.detail(Component.translatable(FormationInsight.KEY + "recharge",
                    Mth.positiveCeilDiv((int) left, TICKS_PER_SECOND)));
        }
    }
}
