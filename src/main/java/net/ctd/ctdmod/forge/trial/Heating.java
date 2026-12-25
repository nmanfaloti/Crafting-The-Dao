package net.ctd.ctdmod.forge.trial;

import java.util.ArrayList;
import java.util.List;
import java.util.function.Consumer;

import net.ctd.ctdmod.forge.ForgeConditions;
import net.ctd.ctdmod.forge.ForgeConditions.Climate;
import net.ctd.ctdmod.minigame.MiniGameInput;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.util.Mth;
import net.minecraft.util.RandomSource;
import net.minecraft.world.item.ItemStack;

/**
 * The flame beats, and the metals melt when the smith follows it: a circle closes on each place, to be clicked at the very moment
 * it touches; the last one of each metal is held, and its drop followed to the end of its way. Slag shows up too, and must be
 * left alone. The place gives the rhythm: steady when temperate, faster and faster when hot, limping when cold or wet.
 * <p>
 * The screen of the smith says how far from the moment a click was, as they saw it: the server only checks that it is likely.
 */
public final class Heating implements Trial {
    /** Size of the field the circles are in; everything is placed in these units. */
    public static final int WIDTH = 250;
    public static final int HEIGHT = 118;
    /** {@link MiniGameInput#channel()} that tells how much of a way was followed. */
    public static final int FOLLOW = 3;

    /** @param left ticks before it has closed, then negative, @param hold ticks its drop takes to go from its place to the other, 0 without one,
     * @param metal it melts, or {@link #SLAG}, @param held whether the smith holds it */
    public record Circle(int id, float x, float y, float toX, float toY, int left, int hold, int metal, boolean held) {
    }

    /** @param verdict of the last circle: 0 none yet, then as in {@link Trial.Event}, one more, @param since ticks since then, at {@code x, y} */
    public record View(List<ItemStack> metals, List<Circle> circles, int life, float good, float perfect, int combo, int verdict, int since, float x, float y, float heat, float left)
            implements Trial.View {
        @Override
        public void write(RegistryFriendlyByteBuf buf) {
            ItemStack.LIST_STREAM_CODEC.encode(buf, metals);
            buf.writeByte(circles.size());
            for (Circle circle : circles) {
                buf.writeVarInt(circle.id);
                buf.writeFloat(circle.x);
                buf.writeFloat(circle.y);
                buf.writeFloat(circle.toX);
                buf.writeFloat(circle.toY);
                buf.writeByte(circle.left);
                buf.writeByte(circle.hold);
                buf.writeByte(circle.metal);
                buf.writeBoolean(circle.held);
            }
            buf.writeByte(life);
            buf.writeFloat(good);
            buf.writeFloat(perfect);
            buf.writeVarInt(combo);
            buf.writeByte(verdict);
            buf.writeByte(since);
            buf.writeFloat(x);
            buf.writeFloat(y);
            buf.writeFloat(heat);
            buf.writeFloat(left);
        }

        public static View read(RegistryFriendlyByteBuf buf) {
            List<ItemStack> metals = ItemStack.LIST_STREAM_CODEC.decode(buf);
            List<Circle> circles = new ArrayList<>();
            for (int i = buf.readByte(); i > 0; i--) {
                circles.add(new Circle(buf.readVarInt(), buf.readFloat(), buf.readFloat(), buf.readFloat(), buf.readFloat(), buf.readByte(), buf.readByte(), buf.readByte(), buf.readBoolean()));
            }
            return new View(metals, circles, buf.readByte(), buf.readFloat(), buf.readFloat(), buf.readVarInt(), buf.readByte(), buf.readByte(), buf.readFloat(), buf.readFloat(),
                    buf.readFloat(), buf.readFloat());
        }
    }

    public static final int SLAG = -1;
    public static final int RADIUS = 13;
    private static final int FIRST = 30;
    /** How late or early the word of the screen may be, compared to what the server sees. */
    private static final int LAG = 7;
    private static final int EDGE = 16;
    private static final float WELL = 0.6f;
    private static final float DIRTY = 0.06f;
    /** Part of the way to follow for it to count. */
    private static final float FOLLOWED = 0.6f;

    private static final class Note {
        private final float x;
        private final float y;
        private float toX;
        private float toY;
        private final int at;
        private int hold;
        private final int metal;
        private boolean held;
        private boolean over;

        private Note(float x, float y, int at, int metal) {
            this.x = toX = x;
            this.y = toY = y;
            this.at = at;
            this.metal = metal;
        }
    }

    private final List<ItemStack> metals;
    private final Consumer<Event> events;
    private final List<Note> notes = new ArrayList<>();
    private final int life;
    private final float good;
    private final float perfect;
    private final int wanted;
    private final int end;
    private int age;
    private float sum;
    private int melted;
    private int dirty;
    private int combo;
    private int verdict;
    private int judged = -100;
    private float lastX;
    private float lastY;

    /** @param metals from the first to melt to the last */
    public Heating(List<ItemStack> metals, int rank, ForgeConditions conditions, RandomSource random, Consumer<Event> events) {
        this.metals = metals;
        this.events = events;
        this.life = Math.round(22 - 1.4f * rank);
        this.good = conditions.widen(2.6f - 0.12f * rank);
        this.perfect = conditions.widen(1.2f - 0.06f * rank);
        float beat = (13.5f - 0.9f * rank) / conditions.flame().calm();
        int each = Math.max(2, Math.round((4 + rank / 2f) / conditions.flame().gifts().melting()));
        int count = each * metals.size();
        float at = FIRST;
        float x = WIDTH / 2f;
        float y = HEIGHT / 2f;
        for (int i = 0; i < count; i++) {
            float pace = conditions.climate() == Climate.HOT ? 1.15f - 0.35f * i / count : conditions.climate() == Climate.COLD_OR_WET ? i % 2 == 0 ? 1.3f : 0.75f : 1;
            Note note = new Note(x, y, Math.round(at), i / each);
            notes.add(note);
            at += beat * pace;
            float[] next = away(x, y, 38 + 3 * rank + 34 * random.nextFloat(), random);
            if (i % each == each - 1) {                          // the metal gives way: its drop is led to the crucible
                note.toX = next[0];
                note.toY = next[1];
                note.hold = Math.round(1.6f * beat);
                at += note.hold;
                next = away(note.toX, note.toY, 40, random);
            }
            x = next[0];
            y = next[1];
        }
        this.wanted = count;
        this.end = Math.round(at);
        for (int i = Math.round((1 + rank) * conditions.flame().gifts().slag()); i > 0; i--) {
            Note near = notes.get(random.nextInt(count));
            float[] place = away(near.x, near.y, 45 + 20 * random.nextFloat(), random);
            notes.add(new Note(place[0], place[1], near.at + Math.round(beat / 2), SLAG));
        }
    }

    /** A place at that distance from another, inside the field. */
    private static float[] away(float x, float y, float far, RandomSource random) {
        for (int tries = 0; tries < 40; tries++) {
            float angle = random.nextFloat() * Mth.TWO_PI;
            float nextX = x + far * Mth.cos(angle);
            float nextY = y + far * Mth.sin(angle);
            if (nextX >= EDGE && nextX <= WIDTH - EDGE && nextY >= EDGE && nextY <= HEIGHT - EDGE) {
                return new float[] {nextX, nextY};
            }
        }
        return new float[] {WIDTH / 2f, HEIGHT / 2f};
    }

    /** One number for a circle and how far from its moment it was clicked, or how much of its way was followed. */
    public static float tell(int id, float much) {
        return 64 * id + 32 + Mth.clamp(much, -30, 30);
    }

    @Override
    public void tick() {
        age++;
        for (Note note : notes) {
            if (note.over) {
                continue;
            }
            if (note.metal == SLAG) {
                note.over = age >= note.at;                      // it sinks by itself
            } else if (note.held ? age > note.at + note.hold + LAG : age > note.at + good + LAG) {
                finish(note, 0);
            }
        }
    }

    @Override
    public void onInput(MiniGameInput input) {
        boolean follow = input.isPress(FOLLOW);
        if (!follow && !input.isPress(MiniGameInput.CHOICE) || !Float.isFinite(input.value())) {
            return;
        }
        int id = Mth.floor(input.value() / 64);
        float much = input.value() - 64 * id - 32;
        if (id < 0 || id >= notes.size() || notes.get(id).over || notes.get(id).held != follow || notes.get(id).at - age > life) {
            return;
        }
        Note note = notes.get(id);
        float seen = age - note.at;
        if (follow) {
            finish(note, Mth.clamp(Math.min(much, (seen + LAG) / note.hold), 0, 1));
        } else if (note.metal == SLAG) {
            dirty++;
            note.over = true;
            judge(note, Event.MISS);
        } else {
            float off = Math.abs(Math.abs(much - seen) <= LAG ? much : seen);
            if (off > good) {
                note.over = true;
                judge(note, Event.MISS);
                return;
            }
            sum += (off <= perfect ? 1 : WELL) * (note.hold > 0 ? 0.5f : 1);
            note.held = note.hold > 0;
            note.over = !note.held;
            melted++;
            judge(note, off <= perfect ? Event.PERFECT : Event.GOOD);
        }
    }

    /** What was held is let go, or it is too late. */
    private void finish(Note note, float followed) {
        note.over = true;
        sum += note.held ? 0.5f * followed : 0;
        if (!note.held || followed < FOLLOWED) {
            judge(note, Event.MISS);
        }
    }

    private void judge(Note note, Event event) {
        combo = event == Event.MISS ? 0 : combo + 1;
        verdict = 1 + event.ordinal();
        judged = age;
        lastX = note.held ? note.toX : note.x;
        lastY = note.held ? note.toY : note.y;
        events.accept(event);
    }

    @Override
    public boolean isOver() {
        return age > end && notes.stream().allMatch(note -> note.over);
    }

    @Override
    public float score() {
        return Mth.clamp(sum / wanted - DIRTY * dirty, 0, 1);
    }

    @Override
    public View view() {
        List<Circle> circles = new ArrayList<>();
        for (int i = 0; i < notes.size(); i++) {
            Note note = notes.get(i);
            if (!note.over && note.at - age <= life) {
                circles.add(new Circle(i, note.x, note.y, note.toX, note.toY, note.at - age, note.hold, note.metal, note.held));
            }
        }
        return new View(metals, circles, life, good, perfect, combo, verdict, Math.min(100, age - judged), lastX, lastY, (float) melted / wanted, 1 - (float) age / end);
    }
}
