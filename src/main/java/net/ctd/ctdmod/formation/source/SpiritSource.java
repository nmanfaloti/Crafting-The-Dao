package net.ctd.ctdmod.formation.source;

import net.ctd.ctdmod.data.VeinesSpirituelles;
import net.ctd.ctdmod.formation.ActiveFormation;
import net.ctd.ctdmod.formation.EnergySource;
import net.ctd.ctdmod.formation.FormationManager;
import net.ctd.ctdmod.formation.FormationRunner;
import net.ctd.ctdmod.formation.effect.FormationTicker;
import net.ctd.ctdmod.formation.rune.RuneValues;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.tags.FluidTags;

/** Collects the Qi of a running {@link SpiritSourceEffect}, and keeps what nobody uses. */
final class SpiritSource implements FormationTicker, EnergySource {
    /** Ticks between two looks at the runes, the weather and the other sources. */
    private static final int CHECK_INTERVAL = 20;
    /** Ticks between two searches in the blocks of the zone. */
    private static final int SEARCH_INTERVAL = 200;
    /** Ticks between two times the reserve is saved, if it changed. */
    private static final int SAVE_INTERVAL = 300;
    private static final int TICKS_PER_SECOND = 20;

    private final ActiveFormation formation;
    private final SpiritSourceEffect effect;
    private float reserve;
    /** What it adds to its reserve at each tick. */
    private float rate;
    private boolean blocked;
    private boolean hasVein;
    private boolean hasWater;
    private int age;
    private boolean stopped;

    SpiritSource(ActiveFormation formation, SpiritSourceEffect effect) {
        this.formation = formation;
        this.effect = effect;
        // Never quite empty at first: those it feeds may take their Qi before it collects any
        reserve = Math.max(CollectedQi.of(formation).reserve(), effect.feedsOf(formation) * CHECK_INTERVAL);
    }

    @Override
    public void tick(ServerLevel level) {
        if (age % SEARCH_INTERVAL == 0) {
            hasVein = ZoneSearch.contains(level, formation.shape(), state -> state.is(VeinesSpirituelles.VEINES));
            // Water is common: it is only looked for when it matters
            hasWater = formation.runes().change(RuneValues.WATER_COLLECTION, 0, 1) > 0 && ZoneSearch.contains(level,
                    formation.shape(), state -> state.getFluidState().is(FluidTags.WATER));
        }
        if (age % CHECK_INTERVAL == 0) {
            blocked = isBlocked(level);
            rate = blocked ? 0 : power();
        }
        reserve = Math.min(reserve + rate, effect.reserveOf(formation));
        CollectedQi saved = CollectedQi.of(formation);
        if (saved.rate() != rate || saved.blocked() != blocked
                || age % SAVE_INTERVAL == 0 && saved.reserve() != reserve) {
            new CollectedQi(reserve, rate, blocked).saveTo(formation);
        }
        age++;
    }

    /** How many normal formations it could feed, alone in its place. */
    private float power() {
        float factor = formation.runes().change(RuneValues.COLLECTION, 1, 1);
        if (hasWater) {
            factor += formation.runes().change(RuneValues.WATER_COLLECTION, 0, 1);
        }
        if (formation.shape().core().getY() >= effect.highAltitude()) {
            factor += formation.runes().change(RuneValues.HIGH_COLLECTION, 0, 1);
        }
        return effect.feedsOf(formation) * factor * (hasVein ? effect.veinFactor() : 1);
    }

    /** Only the strongest of the sources whose zones touch collects. */
    private boolean isBlocked(ServerLevel level) {
        return FormationManager.in(level).stream()
                .filter(other -> other != formation && other.formation().effect() instanceof SpiritSourceEffect
                        && other.shape().overlaps(formation.shape()))
                .anyMatch(other -> other instanceof FormationRunner runner
                        && runner.ticker() instanceof SpiritSource source && source.isStrongerThan(this));
    }

    private boolean isStrongerThan(SpiritSource other) {
        float difference = power() - other.power();
        BlockPos core = formation.shape().core();
        return difference == 0 ? core.compareTo(other.formation.shape().core()) < 0 : difference > 0;
    }

    @Override
    public boolean draw(float ticks) {
        float taken = ticks * formation.runes().change(RuneValues.COLLECTED_USE, 1, 1);
        if (stopped || taken > reserve) {
            return false;
        }
        reserve -= taken;
        if (taken > 0) {
            formation.onUsed();
        }
        return true;
    }

    /** A monster died in the zone. */
    void onKill() {
        reserve += effect.feedsOf(formation) * TICKS_PER_SECOND
                * formation.runes().change(RuneValues.KILL_COLLECTION, 0, 1);
    }

    @Override
    public void stop() {
        stopped = true;
    }
}
