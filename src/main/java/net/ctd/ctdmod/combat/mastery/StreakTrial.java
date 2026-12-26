package net.ctd.ctdmod.combat.mastery;

import java.util.ArrayDeque;
import java.util.Collections;
import java.util.Deque;
import java.util.List;
import java.util.Set;
import java.util.WeakHashMap;

import com.mojang.serialization.Codec;
import com.mojang.serialization.MapCodec;
import com.mojang.serialization.codecs.RecordCodecBuilder;

import net.minecraft.util.ExtraCodecs;
import net.minecraft.world.entity.LivingEntity;

/**
 * The same thing so many times.
 *
 * @param within  ticks between the first and the last, 0 if they may take their time
 * @param breaks  what makes them start again
 * @param together how many one blow has to touch to count, once
 * @param far     how far from them it has to be, in blocks
 */
record StreakTrial(Deed deed, int count, int within, List<Deed> breaks, int together, float far) implements Trial {
    static final String KIND = "streak";

    static final MapCodec<StreakTrial> CODEC = RecordCodecBuilder.mapCodec(in -> in.group(
            Deed.CODEC.fieldOf("deed").forGetter(StreakTrial::deed),
            ExtraCodecs.POSITIVE_INT.fieldOf("count").forGetter(StreakTrial::count),
            ExtraCodecs.NON_NEGATIVE_INT.optionalFieldOf("within", 0).forGetter(StreakTrial::within),
            Deed.CODEC.listOf().optionalFieldOf("breaks", List.of()).forGetter(StreakTrial::breaks),
            ExtraCodecs.POSITIVE_INT.optionalFieldOf("together", 1).forGetter(StreakTrial::together),
            Codec.floatRange(0, Float.MAX_VALUE).optionalFieldOf("far", 0f).forGetter(StreakTrial::far)).apply(in, StreakTrial::new));

    @Override
    public String kind() {
        return KIND;
    }

    @Override
    public Attempt begin() {
        return new Try();
    }

    private final class Try implements Attempt {
        /** When each was done. */
        private final Deque<Long> times = new ArrayDeque<>();
        /** Those the last blow has touched. */
        private final Set<LivingEntity> touched = Collections.newSetFromMap(new WeakHashMap<>());
        private Object blow;

        @Override
        public void see(DeedEvent event, long now) {
            if (isWon()) {
                return;
            }
            if (breaks.contains(event.deed())) {
                times.clear();
            } else if (event.deed().equals(deed) && isFar(event) && isTogether(event)) {
                pass(now);
                times.add(now);
            }
        }

        private boolean isFar(DeedEvent event) {
            return far == 0 || event.other() != null && event.player().distanceTo(event.other()) >= far;
        }

        private boolean isTogether(DeedEvent event) {
            if (together <= 1) {
                return true;
            }
            if (event.blow() == null || event.other() == null) {
                return false;
            }
            if (blow != event.blow()) {
                blow = event.blow();
                touched.clear();
            }
            return touched.add(event.other()) && touched.size() == together;
        }

        @Override
        public void pass(long now) {
            while (within > 0 && !isWon() && !times.isEmpty() && now - times.peek() > within) {
                times.poll();
            }
        }

        @Override
        public int done() {
            return times.size();
        }

        @Override
        public boolean isWon() {
            return times.size() >= count;
        }
    }
}
