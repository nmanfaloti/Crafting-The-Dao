package net.ctd.ctdmod.forge.trial;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.Comparator;
import java.util.List;
import java.util.function.Consumer;

import net.ctd.ctdmod.forge.ForgeConditions;
import net.ctd.ctdmod.forge.ForgeConditions.Climate;
import net.ctd.ctdmod.forge.weapon.WeaponKind;
import net.ctd.ctdmod.minigame.MiniGameInput;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.util.Mth;
import net.minecraft.util.RandomSource;

/**
 * The piece is a row of heights. A blow flattens the place under it by two and pushes one to each side, so where to strike
 * matters; circles close on the metal, and a blow lands well when its circle has just closed, so when to strike does too.
 * Some circles are lures, over places that ask for nothing. The piece starts as its final shape undone by a few blows:
 * that many good ones always finish it. The metal cools all the while.
 * <p>
 * A blade has two faces, each to be made right. Every blow bends it towards the anvil: struck too often on the same face, it
 * takes no more, and must be turned over.
 */
public final class Shaping implements Trial {
    /** A circle over a place. {@code left}: ticks before it has closed, then negative. */
    public record Ring(int place, int left) {
    }

    /** @param heights of the face that is up, @param here and @param there blows each face still needs, @param bend blows too many on a face, the front when positive,
     * @param life ticks a circle takes to close, @param good and @param perfect ticks around that moment, @param guided whether lures are shown as such */
    public record View(int[] heights, int[] target, List<Ring> rings, int life, boolean ready, int blows, int maxBlows, float heat, int reheats, float good,
            float perfect, boolean guided, boolean back, int here, int there, int bend) implements Trial.View {
        @Override
        public void write(RegistryFriendlyByteBuf buf) {
            buf.writeVarIntArray(heights);
            buf.writeVarIntArray(target);
            buf.writeByte(rings.size());
            for (Ring ring : rings) {
                buf.writeByte(ring.place);
                buf.writeByte(ring.left);
            }
            buf.writeByte(life);
            buf.writeBoolean(ready);
            buf.writeByte(blows);
            buf.writeByte(maxBlows);
            buf.writeFloat(heat);
            buf.writeByte(reheats);
            buf.writeFloat(good);
            buf.writeFloat(perfect);
            buf.writeBoolean(guided);
            buf.writeBoolean(back);
            buf.writeByte(here);
            buf.writeByte(there);
            buf.writeByte(bend);
        }

        public static View read(RegistryFriendlyByteBuf buf) {
            int[] heights = buf.readVarIntArray(16);
            int[] target = buf.readVarIntArray(16);
            List<Ring> rings = new ArrayList<>();
            for (int i = buf.readByte(); i > 0; i--) {
                rings.add(new Ring(buf.readByte(), buf.readByte()));
            }
            return new View(heights, target, rings, buf.readByte(), buf.readBoolean(), buf.readByte(), buf.readByte(), buf.readFloat(), buf.readByte(),
                    buf.readFloat(), buf.readFloat(), buf.readBoolean(), buf.readBoolean(), buf.readByte(), buf.readByte(), buf.readByte());
        }

        /** Whether the metal stands out there: a blow is wanted. */
        public boolean asks(int place) {
            return heights[place] > target[place];
        }
    }

    /** Side view of each kind of weapon, from the handle to the tip. */
    private static final int[][] SHAPES = {
        {3, 3, 6, 4, 4, 4, 4, 3, 2}, {3, 3, 3, 3, 3, 3, 6, 5, 2}, {3, 3, 5, 3, 4, 5, 6, 5, 3}, {3, 3, 3, 3, 3, 5, 7, 7, 5}, {2, 4, 5, 4, 3, 4, 5, 4, 2},
        {6, 6, 5, 4, 5, 6, 6, 4, 3}, {3, 4, 6, 5, 5, 4, 4, 3, 2}, {2, 3, 4, 5, 6, 6, 7, 7, 6}, {3, 3, 3, 3, 3, 4, 6, 7, 4}};
    /** Ticks before the hammer is up again. */
    private static final int RECOIL = 6;
    private static final int FIRST_RING = 10;
    private static final int REHEAT_TIME = 40;
    private static final int SPARE_BLOWS = 4;
    private static final int TURN_TIME = 12;
    /** Blows more on one face than on the other before the blade is too bent. */
    public static final int MOST_BEND = 3;
    /** What is chosen to put the piece back in the fire. */
    public static final int REHEAT = 100;
    private static final int MOST_RINGS = 3;
    /** A circle stays a little after it has closed. */
    private static final int LINGER = 6;
    /** The circles are drawn up to 2 ticks late. */
    private static final int DRAWN_LATE = 2;
    private static final float PERFECT = 1.2f;
    private static final float GOOD = 3.2f;
    private static final float LURES = 0.35f;
    private static final float FEW_LURES = 0.12f;

    /** Of the front, then of the back. */
    private final int[][] faces = new int[2][];
    private final int[][] wanted = new int[2][];
    private int[] heights;
    private final int[] target;
    /** Blows each place still needs. */
    private int[] needed;
    private boolean back;
    private int bend;
    private final int maxBlows;
    private final int disorder;
    private final boolean guided;
    private final float lures;
    private final int beat;
    private final int life;
    private final List<Ring> rings = new ArrayList<>();
    private final float cooling;
    private final float good;
    private final float perfect;
    private final RandomSource random;
    private final Consumer<Event> events;

    private int wait;
    private int nextRing = FIRST_RING;
    private int last;
    private float heat = 1;
    private int reheats = 1;
    private int blows;
    private float precision;

    /** @param round 0 for the first time, then one more each time the smith folds the metal again */
    public Shaping(WeaponKind kind, int rank, int round, ForgeConditions conditions, RandomSource random, Consumer<Event> events) {
        int places = rank < 1 ? 5 : rank < 3 ? 7 : 9;
        this.random = random;
        this.events = events;
        this.guided = round == 0;
        this.lures = conditions.sight() ? FEW_LURES : LURES;
        this.target = new int[places];
        for (int i = 0; i < places; i++) {
            target[i] = 1 + SHAPES[kind.ordinal()][Math.round(i * 8f / (places - 1))];
        }
        int blowsWanted = 6 + rank;
        for (int face = 1; face >= 0; face--) {                  // the front last: it is up at first
            faces[face] = heights = target.clone();
            wanted[face] = needed = new int[places];
            undo((blowsWanted + 1 - face) / 2);
        }
        this.disorder = Math.max(1, difference());
        this.maxBlows = blowsLeft(0) + blowsLeft(1) + SPARE_BLOWS;
        this.beat = Math.max(9, 18 - rank - 2 * round);
        this.life = Math.max(16, 28 - rank - 2 * round);
        this.cooling = (conditions.climate() == Climate.HOT ? 0.8f : conditions.climate() == Climate.COLD_OR_WET ? 1.3f : 1)
                / (20 * (28 + 3.6f * maxBlows));
        this.good = conditions.widen(GOOD);
        this.perfect = conditions.widen(PERFECT);
    }

    /** Spoils the face that is up by that many blows. */
    private void undo(int blows) {
        int places = target.length;
        for (int done = 0, tries = 0; done < blows && tries < 200; tries++) {
            int place = random.nextInt(places);
            if ((place == 0 || heights[place - 1] > 1) && (place == places - 1 || heights[place + 1] > 1) && needed[place] < 2) {
                push(place, -1);
                needed[place]++;
                done++;
            }
        }
    }

    private int blowsLeft(int face) {
        return Arrays.stream(wanted[face]).filter(blow -> blow > 0).sum();
    }

    private void turnOver() {
        back = !back;
        heights = faces[back ? 1 : 0];
        needed = wanted[back ? 1 : 0];
        rings.clear();
        wait = nextRing = TURN_TIME;
    }

    /** Heights of a kind of weapon seen from the side, from the handle to the tip. */
    static int[] outline(WeaponKind kind) {
        return SHAPES[kind.ordinal()];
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
            sum += Math.abs(faces[0][i] - target[i]) + Math.abs(faces[1][i] - target[i]);
        }
        return sum;
    }

    @Override
    public void tick() {
        heat = Math.max(0, heat - cooling);
        wait = Math.max(0, wait - 1);
        rings.replaceAll(ring -> new Ring(ring.place, ring.left - 1));
        rings.removeIf(ring -> ring.left < -LINGER);
        if (--nextRing <= 0 && rings.size() < MOST_RINGS) {
            nextRing = beat;
            boolean lure = random.nextFloat() < lures;
            int[] places = java.util.stream.IntStream.range(0, target.length)
                    .filter(i -> rings.stream().noneMatch(ring -> ring.place == i) && needed[i] > 0 != lure).toArray();
            if (places.length > 0) {
                rings.add(new Ring(places[random.nextInt(places.length)], life));
            }
        }
    }

    /** Strikes the place that was clicked, or with a key the one whose circle closes first. */
    @Override
    public void onInput(MiniGameInput input) {
        if (input.isPress(MiniGameInput.SECONDARY)) {
            if (wait <= RECOIL) {
                turnOver();
            }
        } else if (input.isPress(MiniGameInput.CHOICE) && input.value() == REHEAT && reheats > 0) {
            reheats--;
            heat = 1;
            rings.clear();
            wait = nextRing = REHEAT_TIME;
        } else if (wait == 0 && input.isPress(MiniGameInput.CHOICE)) {
            int place = (int) input.value();
            rings.stream().filter(ring -> ring.place == place).findFirst().ifPresent(this::strike);
        } else if (wait == 0 && input.isPress(MiniGameInput.PRIMARY)) {
            rings.stream().min(Comparator.comparingInt(Ring::left)).ifPresent(this::strike);
        }
    }

    private void strike(Ring ring) {
        float off = ring.left >= 0 ? ring.left : Math.max(0, -ring.left - DRAWN_LATE);
        int place = ring.place;
        rings.remove(ring);
        last = place;
        blows++;
        wait = RECOIL;
        int bent = bend + (back ? -1 : 1);
        if (off > good || Math.abs(bent) > MOST_BEND) {
            events.accept(Event.MISS);
            return;
        }
        bend = bent;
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
        return Mth.clamp(0.55f * shape + 0.45f * precision / Math.max(1, blows) - (reheats == 0 ? 0.05f : 0), 0, 1);
    }

    @Override
    public float along() {
        return (last + 0.5f) / target.length;
    }

    @Override
    public View view() {
        return new View(heights.clone(), target, List.copyOf(rings), life, wait == 0, blows, maxBlows, heat, reheats, good, perfect, guided, back, blowsLeft(back ? 1 : 0), blowsLeft(back ? 0 : 1), bend);
    }
}
