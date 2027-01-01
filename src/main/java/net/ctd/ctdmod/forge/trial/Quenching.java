package net.ctd.ctdmod.forge.trial;

import java.util.function.Consumer;

import net.ctd.ctdmod.forge.ForgeConditions;
import net.ctd.ctdmod.forge.ForgeConditions.Climate;
import net.ctd.ctdmod.minigame.MiniGameInput;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.util.Mth;

/**
 * The blade is held under water while the button is, and must come out at the right colour, two or three times. Steam
 * gathers meanwhile: too much at once cracks the blade, so it takes several dips, and the core always warms the edge again.
 * The edge and the back cool each on their own: the one turned to the water much faster. Both must be right together.
 */
public final class Quenching implements Trial {
    /** @param edge and @param back temperature of each side, @param turned whether the back is the one in the water */
    public record View(float edge, float back, boolean turned, float steam, float target, float half, int step, int steps, boolean under, float left) implements Trial.View {
        @Override
        public void write(RegistryFriendlyByteBuf buf) {
            buf.writeFloat(edge);
            buf.writeFloat(back);
            buf.writeBoolean(turned);
            buf.writeFloat(steam);
            buf.writeFloat(target);
            buf.writeFloat(half);
            buf.writeByte(step);
            buf.writeByte(steps);
            buf.writeBoolean(under);
            buf.writeFloat(left);
        }

        public static View read(RegistryFriendlyByteBuf buf) {
            return new View(buf.readFloat(), buf.readFloat(), buf.readBoolean(), buf.readFloat(), buf.readFloat(), buf.readFloat(), buf.readByte(), buf.readByte(), buf.readBoolean(), buf.readFloat());
        }
    }

    private static final float[] ONE = {0.32f};
    private static final float[] TWO = {0.58f, 0.22f};
    private static final float[] THREE = {0.70f, 0.44f, 0.17f};
    /** Ticks out of the water before the colour counts. */
    private static final int SETTLE = 16;
    private static final int TIME_PER_STEP = 160;
    /** Ticks to bring the blade from white to its first colour: the longest way, whatever the rank. */
    private static final int FIRST_WAY = 320;
    /** How much the side out of the water cools, compared to the other. */
    private static final float SHELTERED = 0.3f;
    private static final float CRACK = 0.15f;

    private final float[] targets;
    private final float half;
    private final float cold;
    private final float rebound;
    private final float steaming;
    private final int time;
    private final Consumer<Event> events;
    /** Of the edge, then of the back. */
    private final float[] sides = {1, 1};
    private int turned;
    private float steam;
    private boolean under;
    private int out;
    private int step;
    private int age;
    private int cracks;
    private float sum;

    public Quenching(int rank, ForgeConditions conditions, Consumer<Event> events) {
        this.events = events;
        this.targets = rank >= 3 ? THREE : rank >= 1 ? TWO : ONE;
        this.half = conditions.widen(0.042f - 0.003f * rank);
        this.cold = (conditions.climate() == Climate.COLD_OR_WET ? 1.35f : conditions.climate() == Climate.HOT ? 0.8f : 1) * (0.011f + 0.0008f * rank);
        this.steaming = 0.034f * conditions.flame().gifts().steam();
        this.rebound = conditions.climate() == Climate.HOT ? 0.0022f : 0.0012f;
        this.time = FIRST_WAY + TIME_PER_STEP * targets.length;
    }

    @Override
    public void tick() {
        age++;
        if (under) {
            out = 0;
            sides[turned] = Math.max(0, sides[turned] - cold);
            sides[1 - turned] = Math.max(0, sides[1 - turned] - SHELTERED * cold);
            steam += steaming;
            if (steam >= 1) {
                cracks++;
                under = false;
                steam = 0.5f;
                events.accept(Event.MISS);
            }
            return;
        }
        steam = Math.max(0, steam - 0.022f);
        float worst = 0;
        boolean ready = ++out >= SETTLE;
        boolean tooCold = false;
        for (int i = 0; i < 2; i++) {
            sides[i] = Math.min(1, sides[i] + (out <= SETTLE ? rebound : 0));
            float off = sides[i] - targets[step];
            ready &= off <= half;
            tooCold |= off < -half;
            worst = Math.max(worst, Math.abs(off));
        }
        if (ready) {
            sum += Mth.clamp(1.25f - worst / (2 * half), 0, 1);
            events.accept(tooCold ? Event.MISS : worst <= half / 2 ? Event.PERFECT : Event.GOOD);
            step++;
            out = 0;
        }
    }

    @Override
    public void onInput(MiniGameInput input) {
        if (input.isPress(MiniGameInput.PRIMARY)) {
            under = true;
        } else if (input.isRelease(MiniGameInput.PRIMARY)) {
            under = false;
        } else if (input.isPress(MiniGameInput.SECONDARY)) {
            turned = 1 - turned;
        }
    }

    @Override
    public boolean isOver() {
        return step == targets.length || age >= time;
    }

    @Override
    public float score() {
        return Mth.clamp(sum / targets.length - CRACK * cracks, 0, 1);
    }

    @Override
    public View view() {
        return new View(sides[0], sides[1], turned == 1, steam, targets[Math.min(step, targets.length - 1)], half, step, targets.length, under, 1 - (float) age / time);
    }
}
