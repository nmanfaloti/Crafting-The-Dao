package net.ctd.ctdmod.forge.trial;

import java.util.ArrayList;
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
 * The molten metal is poured in the mould, from the handle to the tip. The smith tilts it by holding, and the stream must
 * follow the shape of the weapon: strong where it is thick, thin where it is thin. Too much runs over.
 * Air is caught here and there: the mould must be tapped when the metal gets to it.
 */
public final class Pouring implements Trial {
    public record View(WeaponKind kind, float flow, float half, float fill, float left, boolean over, float[] bubbles) implements Trial.View {
        @Override
        public void write(RegistryFriendlyByteBuf buf) {
            buf.writeEnum(kind);
            buf.writeFloat(flow);
            buf.writeFloat(half);
            buf.writeFloat(fill);
            buf.writeFloat(left);
            buf.writeBoolean(over);
            buf.writeByte(bubbles.length);
            for (float bubble : bubbles) {
                buf.writeFloat(bubble);
            }
        }

        public static View read(RegistryFriendlyByteBuf buf) {
            WeaponKind kind = buf.readEnum(WeaponKind.class);
            float flow = buf.readFloat();
            float half = buf.readFloat();
            float fill = buf.readFloat();
            float left = buf.readFloat();
            boolean over = buf.readBoolean();
            float[] bubbles = new float[buf.readByte()];
            for (int i = 0; i < bubbles.length; i++) {
                bubbles[i] = buf.readFloat();
            }
            return new View(kind, flow, half, fill, left, over, bubbles);
        }
    }

    private static final int TIME = 460;
    private static final float PUSH = 0.0042f;
    /** Under this, nothing comes out. */
    private static final float DRIP = 0.04f;
    private static final float RATE = 0.0050f;
    /** Part of the mould filled before the stream is judged: it has to start. */
    private static final float START = 0.05f;
    private static final int SPILL_TIME = 16;
    /** The smith is told how it goes that many times. */
    private static final int PARTS = 3;
    /** How far from a bubble the mould may be tapped, in parts of the mould. */
    public static final float TAP = 0.028f;
    private static final float TRAPPED = 0.08f;

    private final WeaponKind kind;
    private final float half;
    private final float pace;
    private final Consumer<Event> events;
    private boolean held;
    private float speed;
    private float flow;
    private float fill;
    private int age;
    private int poured;
    private int right;
    private int spilt;
    private int part;
    private int partPoured;
    private int partRight;
    /** Where air is still caught, from the first to the last. */
    private final List<Float> bubbles = new ArrayList<>();
    private int trapped;

    public Pouring(WeaponKind kind, int rank, ForgeConditions conditions, RandomSource random, Consumer<Event> events) {
        this.kind = kind;
        this.half = conditions.widen(0.115f - 0.008f * rank);
        // hot metal runs faster
        this.pace = (conditions.climate() == Climate.HOT ? 1.2f : conditions.climate() == Climate.COLD_OR_WET ? 0.85f : 1) * (1 + 0.04f * rank);
        this.events = events;
        int count = 1 + (rank + 1) / 2;
        for (int i = 0; i < count; i++) {
            bubbles.add(0.15f + 0.78f * (i + 0.2f + 0.6f * random.nextFloat()) / count);
        }
    }

    /** The right stream when that part of the mould is filled, 0 to 1. */
    public static float wanted(WeaponKind kind, float fill) {
        int[] shape = Shaping.outline(kind);
        float at = Mth.clamp(fill, 0, 1) * (shape.length - 1);
        int i = Math.min(shape.length - 2, (int) at);
        float t = at - i;
        return 0.22f + 0.115f * (Mth.lerp(t * t * (3 - 2 * t), shape[i], shape[i + 1]) - 2);
    }

    @Override
    public void tick() {
        age++;
        speed = 0.86f * speed + (held ? PUSH : -PUSH) * pace;
        flow += speed;
        if (flow <= 0 || flow >= 1) {
            flow = Mth.clamp(flow, 0, 1);
            speed = 0;
        }
        if (flow < DRIP) {
            return;
        }
        fill = Math.min(1, fill + RATE * (0.5f + flow));
        if (!bubbles.isEmpty() && fill > bubbles.getFirst() + TAP) {
            trap();
            bubbles.removeFirst();
        }
        if (fill < START) {
            return;
        }
        poured++;
        partPoured++;
        float off = flow - wanted(kind, fill);
        if (Math.abs(off) <= half) {
            right++;
            partRight++;
        } else if (off > 0 && ++spilt % SPILL_TIME == 0) {
            events.accept(Event.MISS);
        }
        if (fill >= (part + 1f) / PARTS && part < PARTS) {
            float well = (float) partRight / partPoured;
            part++;
            partPoured = partRight = 0;
            if (well > 0.5f) {
                events.accept(well > 0.85f ? Event.PERFECT : Event.GOOD);
            }
        }
    }

    private void trap() {
        trapped++;
        events.accept(Event.MISS);
    }

    private void tap() {
        float off = bubbles.isEmpty() ? 1 : Math.abs(bubbles.getFirst() - fill);
        if (off <= TAP) {
            bubbles.removeFirst();
            events.accept(off <= TAP / 3 ? Event.PERFECT : Event.GOOD);
        } else {
            trap();                                              // shaken for nothing, the metal takes in air
        }
    }

    @Override
    public void onInput(MiniGameInput input) {
        if (input.isPress(MiniGameInput.PRIMARY)) {
            held = true;
        } else if (input.isRelease(MiniGameInput.PRIMARY)) {
            held = false;
        } else if (input.isPress(MiniGameInput.SECONDARY)) {
            tap();
        }
    }

    @Override
    public boolean isOver() {
        return fill >= 1 || age >= TIME;
    }

    @Override
    public float score() {
        return poured == 0 ? 0 : Mth.clamp(fill * 1.1f * right / poured - TRAPPED * trapped, 0, 1);
    }

    @Override
    public float along() {
        return fill;
    }

    @Override
    public View view() {
        return new View(kind, flow, half, fill, 1 - (float) age / TIME, flow - wanted(kind, fill) > half, toArray());
    }

    private float[] toArray() {
        float[] all = new float[bubbles.size()];
        for (int i = 0; i < all.length; i++) {
            all[i] = bubbles.get(i);
        }
        return all;
    }
}
