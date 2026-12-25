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
 * Every material melts at its own heat. The smith throws in the one they want when the fire is right for it, then holds
 * that heat until it has melted; what is thrown in cools the fire, so the order matters. The fire obeys in three ways:
 * <ul>
 * <li>temperate: a bellows, held to heat, with the weight and the wind to make up for;</li>
 * <li>hot: the heat runs wild by itself and surges, holding tames it;</li>
 * <li>cold or wet: an ember that dies, each press blows on it, but blowing too fast smothers it.</li>
 * </ul>
 * Slag gathers on the metal meanwhile. Too much of it stops the melting; skimming it off cools the fire.
 */
public final class Melting implements Trial {
    /** @param heat temperature at which it melts, 0 to 1 */
    public record Metal(ItemStack stack, float heat) {
    }

    /** @param quality negative until it has melted */
    public record Slot(ItemStack stack, float heat, float quality) {
    }

    public record View(Climate climate, float temperature, float half, int active, float progress, float left, float slag, List<Slot> slots) implements Trial.View {
        @Override
        public void write(RegistryFriendlyByteBuf buf) {
            buf.writeEnum(climate);
            buf.writeFloat(temperature);
            buf.writeFloat(half);
            buf.writeByte(active);
            buf.writeFloat(progress);
            buf.writeFloat(left);
            buf.writeFloat(slag);
            buf.writeByte(slots.size());
            for (Slot slot : slots) {
                ItemStack.STREAM_CODEC.encode(buf, slot.stack);
                buf.writeFloat(slot.heat);
                buf.writeFloat(slot.quality);
            }
        }

        public static View read(RegistryFriendlyByteBuf buf) {
            Climate climate = buf.readEnum(Climate.class);
            float temperature = buf.readFloat();
            float half = buf.readFloat();
            int active = buf.readByte();
            float progress = buf.readFloat();
            float left = buf.readFloat();
            float slag = buf.readFloat();
            List<Slot> slots = new ArrayList<>();
            for (int i = buf.readByte(); i > 0; i--) {
                slots.add(new Slot(ItemStack.STREAM_CODEC.decode(buf), buf.readFloat(), buf.readFloat()));
            }
            return new View(climate, temperature, half, active, progress, left, slag, slots);
        }
    }

    private static final int NONE = -1;
    /** Ticks at the right heat to melt one material. */
    private static final int MELT_TIME = 34;
    private static final int BASE_TIME = 300;
    private static final int TIME_PER_METAL = 160;
    /** Ticks of too much heat that make one mistake. */
    private static final int BURN_TIME = 20;
    private static final int PUFF_TIME = 7;
    private static final float CLUMSY = 0.08f;
    /** From this much slag on, nothing melts any more. */
    public static final float THICK = 0.7f;
    private static final float SKIMMING_COOLS = 0.05f;
    private static final int SKIM_TIME = 10;

    private final List<Metal> metals;
    private final ForgeConditions conditions;
    private final RandomSource random;
    private final Consumer<Event> events;
    private final float half;
    private final float pace;
    private final int time;
    private final float[] quality;

    private float temperature = 0.35f;
    private float speed;
    private boolean held;
    private int puff;
    private float puffPower;
    private int surge;
    private int age;
    private int active = NONE;
    private int melted;
    private int spent;
    private int burnt;
    private int clumsy;
    private final float dirt;
    private final int meltTime;
    private float slag;
    private int skimming;

    public Melting(List<Metal> metals, int rank, ForgeConditions conditions, RandomSource random, Consumer<Event> events) {
        this.metals = metals;
        this.conditions = conditions;
        this.random = random;
        this.events = events;
        this.half = Math.max(0.035f, conditions.widen(0.085f - 0.006f * rank));
        this.pace = conditions.flame().calm() * (1 + 0.05f * rank);
        this.meltTime = Math.round(MELT_TIME / conditions.flame().gifts().melting());
        this.dirt = conditions.flame().gifts().slag() / (85 - 6 * rank);
        this.time = BASE_TIME + TIME_PER_METAL * metals.size();
        this.quality = new float[metals.size()];
        java.util.Arrays.fill(quality, NONE);
    }

    @Override
    public void tick() {
        age++;
        temperature = Mth.clamp(temperature + pace * fire(), 0, 1);
        skimming = Math.max(0, skimming - 1);
        if (active == NONE) {
            return;
        }
        spent++;
        slag += dirt;
        if (slag >= 1) {
            slag = 0.5f;
            events.accept(Event.MISS);
        }
        float off = temperature - metals.get(active).heat;
        if (Math.abs(off) <= half && slag < THICK) {
            melted++;
        } else if (off > 0 && ++burnt % BURN_TIME == 0) {
            events.accept(Event.MISS);
        }
        if (melted >= meltTime) {
            quality[active] = (float) melted / (spent + burnt);
            events.accept(quality[active] > 0.8f ? Event.PERFECT : Event.GOOD);
            active = NONE;
        }
    }

    /** How much the temperature moves in this tick. */
    private float fire() {
        return switch (conditions.climate()) {
            case TEMPERATE -> {
                speed = 0.90f * speed + (held ? 0.0024f : -0.0020f);
                yield speed + 0.0025f * Mth.sin(age * 0.06f) * Mth.sin(age * 0.023f);
            }
            case HOT -> {
                if (surge > 0) {
                    surge--;
                } else if (random.nextInt(70) == 0) {
                    surge = 14;
                }
                speed = 0.85f * speed + (held ? -0.0030f : 0.0014f) + (surge > 0 ? 0.0012f : 0);
                yield speed;
            }
            case COLD_OR_WET -> {
                float blown = puff > 0 ? puffPower : 0;
                puff = Math.max(0, puff - 1);
                yield blown - 0.0075f;
            }
        };
    }

    @Override
    public void onInput(MiniGameInput input) {
        if (input.isPress(MiniGameInput.PRIMARY)) {
            held = true;
            puffPower = puff > 0 ? 0.006f : 0.019f;
            puff = PUFF_TIME;
        } else if (input.isRelease(MiniGameInput.PRIMARY)) {
            held = false;
        } else if (input.isPress(MiniGameInput.SECONDARY) && skimming == 0) {
            slag = 0;
            skimming = SKIM_TIME;
            temperature -= SKIMMING_COOLS;
        } else if (input.isPress(MiniGameInput.CHOICE)) {
            pour((int) input.value());
        }
    }

    private void pour(int index) {
        if (active != NONE || index < 0 || index >= quality.length || quality[index] >= 0) {
            return;
        }
        if (Math.abs(temperature - metals.get(index).heat) > 1.4f * half) {
            clumsy++;
            events.accept(Event.MISS);
            return;
        }
        active = index;
        melted = spent = burnt = 0;
        temperature -= 0.03f + 0.01f * metals.get(index).stack.getCount();
    }

    @Override
    public boolean isOver() {
        for (float q : quality) {
            if (q < 0) {
                return age >= time;
            }
        }
        return true;
    }

    @Override
    public float score() {
        float sum = 0;
        for (float q : quality) {
            sum += Math.max(0, q);
        }
        return Mth.clamp(sum / quality.length * 1.08f - CLUMSY * clumsy, 0, 1);
    }

    @Override
    public View view() {
        List<Slot> slots = new ArrayList<>();
        for (int i = 0; i < quality.length; i++) {
            slots.add(new Slot(metals.get(i).stack, metals.get(i).heat, quality[i]));
        }
        return new View(conditions.climate(), temperature, half, active, (float) melted / meltTime, 1 - (float) age / time, slag, slots);
    }
}
