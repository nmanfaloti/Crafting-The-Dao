package net.ctd.ctdmod.combat.mastery;

import java.util.HashMap;
import java.util.List;
import java.util.Map;

import com.mojang.serialization.Codec;
import com.mojang.serialization.MapCodec;
import com.mojang.serialization.codecs.RecordCodecBuilder;

import net.ctd.ctdmod.combat.foe.DuelSkill;
import net.ctd.ctdmod.combat.foe.WanderingCultivator;
import net.minecraft.util.ExtraCodecs;

/**
 * Defeating a cultivator in a certain way.
 *
 * @param skill   how good they have to be
 * @param without what must not happen from the first exchange to their defeat
 * @param with    what has to be done to them {@code count} times
 * @param within  ticks the duel may last, 0 if it does not matter
 * @param executed whether they have to fall to an execution
 * @param company how many other cultivators have to be in the fight
 */
record DuelTrial(DuelSkill skill, List<Deed> without, List<Deed> with, int count, int within, boolean executed, int company) implements Trial {
    static final String KIND = "duel";
    /** Ticks after which someone nothing happens with any more is out of the fight. */
    private static final int FORGOTTEN = 600;
    /** Ticks between the blow of an execution and the fall. */
    private static final int AT_ONCE = 2;

    static final MapCodec<DuelTrial> CODEC = RecordCodecBuilder.mapCodec(in -> in.group(
            DuelSkill.CODEC.fieldOf("skill").forGetter(DuelTrial::skill),
            Deed.CODEC.listOf().optionalFieldOf("without", List.of()).forGetter(DuelTrial::without),
            Deed.CODEC.listOf().optionalFieldOf("with", List.of()).forGetter(DuelTrial::with),
            ExtraCodecs.POSITIVE_INT.optionalFieldOf("count", 1).forGetter(DuelTrial::count),
            ExtraCodecs.NON_NEGATIVE_INT.optionalFieldOf("within", 0).forGetter(DuelTrial::within),
            Codec.BOOL.optionalFieldOf("executed", false).forGetter(DuelTrial::executed),
            ExtraCodecs.NON_NEGATIVE_INT.optionalFieldOf("company", 0).forGetter(DuelTrial::company)).apply(in, DuelTrial::new));

    @Override
    public String kind() {
        return KIND;
    }

    @Override
    public Attempt begin() {
        return new Try();
    }

    /** What has happened with one of them. */
    private static final class Duel {
        private final long since;
        private long latest;
        private long executed = Long.MIN_VALUE / 2;
        private long fell = -1;
        private int done;
        private boolean spoiled;

        private Duel(long now) {
            since = now;
        }
    }

    private final class Try implements Attempt {
        private final Map<WanderingCultivator, Duel> duels = new HashMap<>();
        private boolean won;

        @Override
        public void see(DeedEvent event, long now) {
            Duel duel = event.other() instanceof WanderingCultivator foe && !foe.isIdle() ? duels.computeIfAbsent(foe, one -> new Duel(now)) : null;
            if (without.contains(event.deed())) {
                duels.values().stream().filter(one -> one.fell < 0).forEach(one -> one.spoiled = true);
            }
            if (duel == null) {
                return;
            }
            duel.latest = now;
            if (with.contains(event.deed())) {
                duel.done++;
            }
            if (event.deed().equals(Deed.EXECUTE)) {
                duel.executed = now;
            } else if (event.deed().equals(Deed.DEFEAT)) {
                duel.fell = now;
            }
        }

        /** Whoever fell is judged now: all that the last blow did has been told. */
        @Override
        public void pass(long now) {
            for (Map.Entry<WanderingCultivator, Duel> one : duels.entrySet()) {
                won |= one.getValue().fell >= 0 && one.getKey().skill() == skill && isGood(one.getValue());
            }
            // the fallen keep their place among those who were in the fight
            duels.entrySet().removeIf(one -> now - one.getValue().latest > FORGOTTEN || one.getKey().isRemoved() && one.getValue().fell < 0);
        }

        private boolean isGood(Duel duel) {
            return !duel.spoiled && (with.isEmpty() || duel.done >= count) && (within == 0 || duel.fell - duel.since <= within) && (!executed || duel.fell - duel.executed <= AT_ONCE)
                    && duels.size() > company;
        }

        @Override
        public int done() {
            return won ? count : with.isEmpty() ? 0 : Math.min(count, duels.values().stream().filter(duel -> duel.fell < 0 && !duel.spoiled).mapToInt(duel -> duel.done).max().orElse(0));
        }

        @Override
        public boolean isWon() {
            return won;
        }
    }
}
