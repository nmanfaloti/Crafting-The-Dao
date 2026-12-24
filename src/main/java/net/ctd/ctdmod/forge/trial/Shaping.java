package net.ctd.ctdmod.forge.trial;

import java.util.Arrays;
import java.util.function.Consumer;

import net.ctd.ctdmod.forge.ForgeConditions;
import net.ctd.ctdmod.forge.ForgeConditions.Climate;
import net.ctd.ctdmod.forge.weapon.WeaponKind;
import net.ctd.ctdmod.minigame.MiniGameInput;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.util.Mth;
import net.minecraft.util.RandomSource;

/**
 * The hammer goes along the piece, seen as a row of heights. A blow flattens the place under it by two and pushes one to
 * each side, so where to strike is a puzzle, and when to strike a matter of skill. The piece starts as its final shape
 * undone by a few blows: that many good ones always finish it, in any order. The metal cools all the while.
 */
public final class Shaping implements Trial {
    /** @param hint place that still asks for a blow, or -1 */
    public record View(int[] heights, int[] target, float needle, boolean ready, int blows, int maxBlows, float heat, int reheats, float good, float perfect,
            int hint) implements Trial.View {
        @Override
        public void write(RegistryFriendlyByteBuf buf) {
            buf.writeVarIntArray(heights);
            buf.writeVarIntArray(target);
            buf.writeFloat(needle);
            buf.writeBoolean(ready);
            buf.writeByte(blows);
            buf.writeByte(maxBlows);
            buf.writeFloat(heat);
            buf.writeByte(reheats);
            buf.writeFloat(good);
            buf.writeFloat(perfect);
            buf.writeByte(hint);
        }

        public static View read(RegistryFriendlyByteBuf buf) {
            return new View(buf.readVarIntArray(16), buf.readVarIntArray(16), buf.readFloat(), buf.readBoolean(), buf.readByte(), buf.readByte(), buf.readFloat(),
                    buf.readByte(), buf.readFloat(), buf.readFloat(), buf.readByte());
        }
    }

    /** Side view of each kind of weapon, from the handle to the tip. */
    private static final int[][] SHAPES = {
        {3, 3, 6, 4, 4, 4, 4, 3, 2}, {3, 3, 3, 3, 3, 3, 6, 5, 2}, {3, 3, 5, 3, 4, 5, 6, 5, 3}, {3, 3, 3, 3, 3, 5, 7, 7, 5}, {2, 4, 5, 4, 3, 4, 5, 4, 2},
        {6, 6, 5, 4, 5, 6, 6, 4, 3}, {3, 4, 6, 5, 5, 4, 4, 3, 2}, {2, 3, 4, 5, 6, 6, 7, 7, 6}, {3, 3, 3, 3, 3, 4, 6, 7, 4}};
    /** Ticks before the first blow and between two blows; the hammer then starts again anywhere. */
    private static final int RECOIL = 20;
    private static final int REHEAT_TIME = 40;
    private static final int SPARE_BLOWS = 3;
    /** The hammer is drawn up to 2 ticks late. */
    private static final int DRAWN_LATE = 2;
    private static final float PERFECT = 0.36f;
    private static final float GOOD = 0.78f;

    private final int[] heights;
    private final int[] target;
    /** Blows each place still needs. */
    private final int[] needed;
    private final int maxBlows;
    private final int disorder;
    private final boolean sight;
    private final float speed;
    private final float cooling;
    private final float good;
    private final float perfect;
    private final RandomSource random;
    private final Consumer<Event> events;

    private int wait = RECOIL;
    private float phase;
    private float heat = 1;
    private int reheats = 1;
    private int blows;
    private float precision;

    /** @param round 0 for the first time, then one more each time the smith folds the metal again */
    public Shaping(WeaponKind kind, int rank, int round, ForgeConditions conditions, RandomSource random, Consumer<Event> events) {
        int places = rank < 1 ? 5 : rank < 3 ? 7 : 9;
        this.random = random;
        this.events = events;
        this.sight = conditions.sight() && round == 0;
        this.target = new int[places];
        for (int i = 0; i < places; i++) {
            target[i] = 1 + SHAPES[kind.ordinal()][Math.round(i * 8f / (places - 1))];
        }
        this.heights = target.clone();
        this.needed = new int[places];
        int wanted = 4 + rank;
        for (int done = 0, tries = 0; done < wanted && tries < 200; tries++) {
            int place = random.nextInt(places);
            if ((place == 0 || heights[place - 1] > 1) && (place == places - 1 || heights[place + 1] > 1) && needed[place] < 3) {
                push(place, -1);
                needed[place]++;
                done++;
            }
        }
        this.disorder = Math.max(1, difference());
        this.maxBlows = Arrays.stream(needed).sum() + SPARE_BLOWS;
        float ticksPerPlace = Math.max(6, 11 - 0.6f * rank - round);
        this.speed = 1 / (ticksPerPlace * places);
        this.cooling = (conditions.climate() == Climate.HOT ? 0.8f : conditions.climate() == Climate.COLD_OR_WET ? 1.3f : 1)
                / (20 * (22 + 3.6f * maxBlows));
        this.good = Math.min(0.95f, conditions.widen(GOOD));
        this.perfect = conditions.widen(PERFECT);
        this.phase = 2 * random.nextFloat();
    }

    /** One blow, or its opposite with {@code way} = -1. What goes over the ends is lost. */
    private void push(int place, int way) {
        heights[place] -= 2 * way;
        if (place > 0) {
            heights[place - 1] += way;
        }
        if (place < heights.length - 1) {
            heights[place + 1] += way;
        }
    }

    private int difference() {
        int sum = 0;
        for (int i = 0; i < target.length; i++) {
            sum += Math.abs(heights[i] - target[i]);
        }
        return sum;
    }

    /** Position of the hammer along the piece, there and back. */
    private static float along(float phase) {
        float t = Mth.positiveModulo(phase, 2);
        return t < 1 ? t : 2 - t;
    }

    @Override
    public void tick() {
        heat = Math.max(0, heat - cooling);
        if (wait == 0) {
            phase += speed;
        } else if (--wait == 0) {
            phase = 2 * random.nextFloat();
        }
    }

    @Override
    public void onInput(MiniGameInput input) {
        if (wait > 0) {
            return;
        }
        if (input.isPress(MiniGameInput.PRIMARY)) {
            strike();
        } else if (input.isPress(MiniGameInput.SECONDARY) && reheats > 0) {
            reheats--;
            heat = 1;
            wait = REHEAT_TIME;
        }
    }

    private void strike() {
        float off = 1;
        int place = 0;
        for (int late = 0; late <= DRAWN_LATE; late++) {
            float at = along(phase - late * speed) * target.length;
            int under = Math.min(target.length - 1, (int) at);
            float distance = 2 * Math.abs(at - under - 0.5f);
            if (distance < off) {
                off = distance;
                place = under;
            }
        }
        blows++;
        wait = RECOIL;
        if (off > good) {
            events.accept(Event.MISS);
            return;
        }
        heights[place] = Math.max(2, heights[place]);
        push(place, 1);
        needed[place]--;
        precision += off <= perfect ? 1 : 0.6f;
        events.accept(off <= perfect ? Event.PERFECT : Event.GOOD);
    }

    @Override
    public boolean isOver() {
        return blows >= maxBlows || heat <= 0 || difference() == 0;
    }

    @Override
    public float score() {
        float shape = Math.max(0, 1 - (float) difference() / disorder);
        return Mth.clamp(0.7f * shape + 0.3f * precision / Math.max(1, blows) - (reheats == 0 ? 0.05f : 0), 0, 1);
    }

    @Override
    public View view() {
        int hint = -1;
        for (int i = 0; sight && i < needed.length; i++) {
            if (needed[i] > 0 && (hint < 0 || needed[i] > needed[hint])) {
                hint = i;
            }
        }
        return new View(heights.clone(), target, along(phase), wait == 0, blows, maxBlows, heat, reheats, good, perfect, hint);
    }
}
