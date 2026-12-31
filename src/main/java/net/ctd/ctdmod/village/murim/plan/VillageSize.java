package net.ctd.ctdmod.village.murim.plan;

import java.util.List;
import java.util.Optional;

import com.mojang.serialization.Codec;
import com.mojang.serialization.codecs.RecordCodecBuilder;

import net.minecraft.util.ExtraCodecs;
import net.minecraft.util.StringRepresentable;
import net.minecraft.util.valueproviders.ConstantInt;
import net.minecraft.util.valueproviders.IntProvider;

/**
 * How big a village is.
 *
 * @param street  length of the main street
 * @param lanes   where they leave it; the first one crosses the square
 * @param lane    their length
 * @param square  its size
 * @param mount   when what is at the end of the street stands over the village
 * @param people  how many live there
 * @param wanted  what is built, the first ones choosing their place first
 */
public record VillageSize(int street, List<Lane> lanes, int lane, Square square, Optional<Mount> mount, IntProvider people, List<Wanted> wanted) {
    /** Room for what stands at the end of the street. */
    private static final int END = 26;

    /** @param from in parts of the main street, the end being 0; anywhere from there @param to there @param isBoth on both sides of the street */
    public record Lane(float from, float to, boolean isBoth) {
        private static final Codec<Lane> CODEC = RecordCodecBuilder.create(in -> in.group(
                Codec.floatRange(0, 1).fieldOf("from").forGetter(Lane::from),
                Codec.floatRange(0, 1).fieldOf("to").forGetter(Lane::to),
                Codec.BOOL.optionalFieldOf("both", false).forGetter(Lane::isBoth)).apply(in, Lane::new));
    }

    /** @param half how far it goes on both sides of its lane @param depth from the street */
    public record Square(int half, int depth) {
        private static final Codec<Square> CODEC = RecordCodecBuilder.create(in -> in.group(
                Codec.intRange(4, 32).fieldOf("half").forGetter(Square::half),
                Codec.intRange(8, 48).fieldOf("depth").forGetter(Square::depth)).apply(in, Square::new));
    }

    /** On a hill of this height if there is one, or else on a terrace. */
    public record Mount(int lowest, int highest, int terrace) {
        private static final Codec<Mount> CODEC = RecordCodecBuilder.create(in -> in.group(
                Codec.intRange(2, 24).fieldOf("lowest").forGetter(Mount::lowest),
                Codec.intRange(2, 24).fieldOf("highest").forGetter(Mount::highest),
                Codec.intRange(2, 16).fieldOf("terrace").forGetter(Mount::terrace)).apply(in, Mount::new));

        /** How far its stairs can go: a landing after each step. */
        int run(int rise) {
            return 2 * rise;
        }
    }

    /** The middle of the main street is this far from the middle of the village. */
    int shift() {
        return mount.map(high -> (high.run(high.highest) + END) / 2).orElse(0);
    }

    /** How far the village goes from its middle. */
    public int reach() {
        return Math.max(street / 2 + (mount.isPresent() ? shift() : END), lane + END);
    }

    /** Where something is built. */
    public enum Spot implements StringRepresentable {
        /** At the end of the main street, facing it. */
        END("end"),
        /** Over the main street, where one comes in. */
        GATE("gate"),
        SQUARE("square"),
        /** At the end of a lane, or along it when all are taken. */
        LANE_END("lane_end"),
        /** Or along a lane, when there is no place left. */
        STREET("street"),
        LANE("lane"),
        /** Anywhere between the houses, on the ground as it is. */
        GARDEN("garden");

        private static final Codec<Spot> CODEC = StringRepresentable.fromEnum(Spot::values);
        private final String name;

        Spot(String name) {
            this.name = name;
        }

        @Override
        public String getSerializedName() {
            return name;
        }
    }

    /**
     * @param kinds  of the style; one is drawn for all of them
     * @param needed without it, there is no village
     */
    public record Wanted(List<String> kinds, Spot spot, IntProvider count, float chance, boolean needed) {
        private static final Codec<Wanted> CODEC = RecordCodecBuilder.create(in -> in.group(
                Codec.STRING.listOf(1, Integer.MAX_VALUE).fieldOf("kinds").forGetter(Wanted::kinds),
                Spot.CODEC.fieldOf("spot").forGetter(Wanted::spot),
                IntProvider.POSITIVE_CODEC.optionalFieldOf("count", ConstantInt.of(1)).forGetter(Wanted::count),
                Codec.floatRange(0, 1).optionalFieldOf("chance", 1f).forGetter(Wanted::chance),
                Codec.BOOL.optionalFieldOf("needed", false).forGetter(Wanted::needed)).apply(in, Wanted::new));
    }

    public static final Codec<VillageSize> CODEC = RecordCodecBuilder.create(in -> in.group(
            Codec.intRange(32, 160).fieldOf("street").forGetter(VillageSize::street),
            ExtraCodecs.nonEmptyList(Lane.CODEC.listOf()).fieldOf("lanes").forGetter(VillageSize::lanes),
            Codec.intRange(20, 80).fieldOf("lane").forGetter(VillageSize::lane),
            Square.CODEC.fieldOf("square").forGetter(VillageSize::square),
            Mount.CODEC.optionalFieldOf("mount").forGetter(VillageSize::mount),
            IntProvider.NON_NEGATIVE_CODEC.fieldOf("people").forGetter(VillageSize::people),
            ExtraCodecs.nonEmptyList(Wanted.CODEC.listOf()).fieldOf("wanted").forGetter(VillageSize::wanted)).apply(in, VillageSize::new));
}
