package net.ctd.ctdmod.village.murim.plan;

import java.util.List;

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
 * @param lanes   how many leave it; the first one crosses the square
 * @param lane    their length
 * @param people  how many live there
 * @param wanted  what is built, the first ones choosing their place first
 */
public record VillageSize(int street, int lanes, int lane, IntProvider people, List<Wanted> wanted) {
    /** Where something is built. */
    public enum Spot implements StringRepresentable {
        /** At the end of the main street, facing it. */
        END("end"),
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
            Codec.intRange(1, 8).fieldOf("lanes").forGetter(VillageSize::lanes),
            Codec.intRange(20, 80).fieldOf("lane").forGetter(VillageSize::lane),
            IntProvider.NON_NEGATIVE_CODEC.fieldOf("people").forGetter(VillageSize::people),
            ExtraCodecs.nonEmptyList(Wanted.CODEC.listOf()).fieldOf("wanted").forGetter(VillageSize::wanted)).apply(in, VillageSize::new));
}
