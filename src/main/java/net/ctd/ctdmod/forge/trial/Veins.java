package net.ctd.ctdmod.forge.trial;

import java.util.ArrayList;
import java.util.List;
import java.util.function.Consumer;

import net.ctd.ctdmod.forge.ForgeConditions;
import net.ctd.ctdmod.forge.ForgeElement;
import net.ctd.ctdmod.minigame.MiniGameInput;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.util.Mth;
import net.minecraft.util.RandomSource;

/**
 * The weapon turns in the air, with points of Qi around it. The smith lights them following the cycle in which each
 * element feeds the next, starting with the one of the weapon; a point can only be touched while it faces them. For the
 * last rank the second half follows the other cycle, in which each element defeats another.
 * The Qi leaks: when the next point takes too long, the last one goes out. The smith can send the weapon turning the other way.
 */
public final class Veins implements Trial {
    /** @param angle around the weapon, @param height along it, 0 to 1 */
    public record Node(float angle, float height, ForgeElement element, boolean lit) {
    }

    /**
     * @param last     the element to go on from, or the one to start with when nothing is lit
     * @param defeating whether the next one is defeated by the last, rather than fed by it
     */
    public record View(float turn, List<Node> nodes, ForgeElement last, boolean defeating, int done, float left, float qi) implements Trial.View {
        @Override
        public void write(RegistryFriendlyByteBuf buf) {
            buf.writeFloat(turn);
            buf.writeByte(nodes.size());
            for (Node node : nodes) {
                buf.writeFloat(node.angle);
                buf.writeFloat(node.height);
                buf.writeEnum(node.element);
                buf.writeBoolean(node.lit);
            }
            buf.writeEnum(last);
            buf.writeBoolean(defeating);
            buf.writeByte(done);
            buf.writeFloat(left);
            buf.writeFloat(qi);
        }

        public static View read(RegistryFriendlyByteBuf buf) {
            float turn = buf.readFloat();
            List<Node> nodes = new ArrayList<>();
            for (int i = buf.readByte(); i > 0; i--) {
                nodes.add(new Node(buf.readFloat(), buf.readFloat(), buf.readEnum(ForgeElement.class), buf.readBoolean()));
            }
            return new View(turn, nodes, buf.readEnum(ForgeElement.class), buf.readBoolean(), buf.readByte(), buf.readFloat(), buf.readFloat());
        }
    }

    /** Points for each rank from Heavenly on. */
    public static final int FIRST_RANK = 2;
    private static final int[] POINTS = {5, 6, 8, 10};
    private static final int TIME_PER_POINT = 100;
    private static final int TURN_BACK_EVERY = 70;
    private static final float MISTAKE = 0.12f;
    /** How much a point must face the smith to be touched, a little less for the server: the screen shows the past. */
    public static final float FACING = 0.45f;
    private static final float LATE = 0.35f;
    /** Right in front: nothing of its Qi is lost. */
    public static final float STRAIGHT = 0.9f;
    private static final float ASIDE = 0.7f;
    private static final int QUICK = 45;
    /** Ticks before a point goes out; the weapon turns once in 140 at most. */
    private static final int HOLD = 130;

    private final Node[] nodes;
    private final ForgeElement[] order;
    private final int rank;
    private final int time;
    private final Consumer<Event> events;
    private float turn;
    private float speed;
    private int age;
    private int lastLit;
    private int done;
    private final int[] path;
    private final float[] worth;
    private final int hold;
    private int alight;
    private int mistakes;

    public Veins(ForgeElement start, int rank, ForgeConditions conditions, RandomSource random, Consumer<Event> events) {
        this.rank = rank;
        this.events = events;
        int count = POINTS[rank - FIRST_RANK];
        this.time = Math.round(conditions.widen(count * TIME_PER_POINT));
        this.speed = 0.045f + 0.008f * (rank - FIRST_RANK);
        this.order = new ForgeElement[count];
        this.path = new int[count];
        this.worth = new float[count];
        this.hold = Math.round(conditions.widen(HOLD - 6 * (rank - FIRST_RANK)));
        order[0] = start;
        for (int i = 1; i < count; i++) {
            order[i] = defeating(i) ? order[i - 1].defeats() : order[i - 1].feeds();
        }
        List<Integer> places = new ArrayList<>();
        for (int i = 0; i < count; i++) {
            places.add(random.nextInt(places.size() + 1), i);
        }
        this.nodes = new Node[count];
        for (int i = 0; i < count; i++) {
            nodes[i] = new Node(places.get(i) * 2.4f + random.nextFloat() * 0.5f, (i + 0.5f) / count, order[places.get(i)], false);
        }
    }

    private boolean defeating(int step) {
        return rank == 5 && step >= POINTS[rank - FIRST_RANK] / 2;
    }

    /** How much a point faces the smith: 1 right in front, negative behind. */
    public static float facing(float angle, float turn) {
        return Mth.cos(angle + turn);
    }

    @Override
    public void tick() {
        age++;
        if (rank >= 4 && age % TURN_BACK_EVERY == 0) {
            speed = -speed;
        }
        turn += speed;
        if (done > 0 && age - alight > hold) {
            Node last = nodes[path[--done]];
            nodes[path[done]] = new Node(last.angle, last.height, last.element, false);
            alight = age;
            events.accept(Event.MISS);
        }
    }

    @Override
    public void onInput(MiniGameInput input) {
        if (input.isPress(MiniGameInput.SECONDARY)) {
            speed = -speed;
            return;
        }
        int index = (int) input.value();
        if (!input.isPress(MiniGameInput.CHOICE) || isOver() || index < 0 || index >= nodes.length || nodes[index].lit || facing(nodes[index].angle, turn) < FACING - LATE) {
            return;
        }
        Node node = nodes[index];
        if (node.element != order[done]) {
            mistakes++;
            if (rank >= 3) {
                speed = -speed;
            }
            events.accept(Event.MISS);
            return;
        }
        nodes[index] = new Node(node.angle, node.height, node.element, true);
        boolean straight = facing(node.angle, turn) >= STRAIGHT - LATE / 2;
        worth[done] = straight ? 1 : ASIDE;
        path[done++] = index;
        alight = age;
        events.accept(straight && age - lastLit <= QUICK ? Event.PERFECT : Event.GOOD);
        lastLit = age;
    }

    @Override
    public boolean isOver() {
        return done == nodes.length || age >= time;
    }

    @Override
    public float score() {
        float sum = 0;
        for (int i = 0; i < done; i++) {
            sum += worth[i];
        }
        return Mth.clamp(sum / nodes.length - MISTAKE * mistakes, 0, 1);
    }

    @Override
    public View view() {
        return new View(turn, List.of(nodes), done == 0 ? order[0] : order[done - 1], done > 0 && defeating(Math.min(done, nodes.length - 1)), done,
                1 - (float) age / time, done == 0 ? 1 : 1 - (float) (age - alight) / hold);
    }
}
