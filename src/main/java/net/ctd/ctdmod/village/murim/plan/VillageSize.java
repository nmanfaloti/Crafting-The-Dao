package net.ctd.ctdmod.village.murim.plan;

import java.util.List;
import java.util.Optional;
import java.util.stream.Stream;

import com.mojang.serialization.Codec;
import com.mojang.serialization.DataResult;
import com.mojang.serialization.codecs.RecordCodecBuilder;

import net.minecraft.util.ExtraCodecs;
import net.minecraft.util.RandomSource;
import net.minecraft.util.StringRepresentable;
import net.minecraft.util.valueproviders.ConstantInt;
import net.minecraft.util.valueproviders.IntProvider;

/**
 * How big a village is.
 *
 * @param street  length of the main street; with tiers, it is as long as they are
 * @param lanes   where they leave it; the first one crosses the square. With tiers, each one has its own
 * @param lane    their length
 * @param end     room for what stands at the end of the main street
 * @param square  its size
 * @param mount   when what is at the end of the street stands over the village
 * @param town    when it has a wall
 * @param fence   when it has only a palisade
 * @param tiers   when it goes down a slope
 * @param stilts  when it stands over the water
 * @param quay    when it goes down to the sea, or to a river
 * @param canal   when water comes from there into its main street
 * @param people  how many live there
 * @param wanted  what is built, the first ones choosing their place first
 */
public record VillageSize(int street, List<Lane> lanes, int lane, int end, Square square, Optional<Mount> mount, Optional<Town> town, Optional<Fence> fence, Optional<Tiers> tiers, Optional<Stilts> stilts, Optional<Quay> quay, Optional<Canal> canal, IntProvider people, List<Wanted> wanted) {
    /** Room for what stands at the end of the street, or of a lane. */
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

    /**
     * The main street comes through the wall, and there are houses behind what stands at its end.
     *
     * @param front  row of the main street where the wall is
     * @param back   how far the wall is behind the end of the street
     * @param sides  and how far on each side: the best of these
     * @param height of the wall
     * @param lanes  behind the end of the street, in parts of what is there; the two sides of the town only have those that are on both
     * @param gate   kind of what is built over the main street
     * @param postern over the way out at the back
     * @param tower  at each corner
     */
    public record Town(int front, int back, List<Integer> sides, int height, List<Lane> lanes, String gate, String postern, String tower) {
        private static final Codec<Town> CODEC = RecordCodecBuilder.create(in -> in.group(
                Codec.intRange(32, 120).fieldOf("front").forGetter(Town::front),
                Codec.intRange(40, 120).fieldOf("back").forGetter(Town::back),
                ExtraCodecs.nonEmptyList(Codec.intRange(32, 100).listOf()).fieldOf("sides").forGetter(Town::sides),
                Codec.intRange(4, 12).fieldOf("height").forGetter(Town::height),
                Lane.CODEC.listOf().fieldOf("lanes").forGetter(Town::lanes),
                Codec.STRING.fieldOf("gate").forGetter(Town::gate),
                Codec.STRING.fieldOf("postern").forGetter(Town::postern),
                Codec.STRING.fieldOf("tower").forGetter(Town::tower)).apply(in, Town::new));
        /** The way out goes on for a while. */
        static final int OUT = 8;

        private int half() {
            return sides.stream().mapToInt(Integer::intValue).max().orElseThrow() + OUT;
        }
    }

    /**
     * A palisade around all that is built, which the main street goes through.
     *
     * @param front   row of the main street where it is
     * @param height  of its stakes
     * @param margin  between them and what is built, at least
     * @param gate    kind of what is built over the main street
     * @param postern over another way out, where a lane can go that far
     * @param tower   in each corner, if any
     */
    public record Fence(int front, int height, int margin, String gate, String postern, Optional<String> tower) {
        private static final Codec<Fence> CODEC = RecordCodecBuilder.create(in -> in.group(
                Codec.intRange(32, 120).fieldOf("front").forGetter(Fence::front),
                Codec.intRange(3, 6).fieldOf("height").forGetter(Fence::height),
                Codec.intRange(2, 16).fieldOf("margin").forGetter(Fence::margin),
                Codec.STRING.fieldOf("gate").forGetter(Fence::gate),
                Codec.STRING.fieldOf("postern").forGetter(Fence::postern),
                Codec.STRING.optionalFieldOf("tower").forGetter(Fence::tower)).apply(in, Fence::new));
        /** How much further it may go to make room for its towers. */
        static final int ROOM = 12;
    }

    /**
     * Level ground, each part of it under the last one and held by a wall.
     *
     * @param lowest  how high such a wall is, where there is hardly a slope
     * @param highest and where there is
     * @param all     from the one of what stands at the end of the street
     */
    public record Tiers(int lowest, int highest, List<Tier> all) {
        private static final Codec<Tiers> CODEC = RecordCodecBuilder.<Tiers>create(in -> in.group(
                Codec.intRange(3, 12).fieldOf("lowest").forGetter(Tiers::lowest),
                Codec.intRange(3, 12).fieldOf("highest").forGetter(Tiers::highest),
                Tier.CODEC.listOf(2, 8).fieldOf("all").forGetter(Tiers::all)).apply(in, Tiers::new))
                .validate(tiers -> tiers.all.stream().filter(Tier::hasSquare).count() == 1 && tiers.lowest <= tiers.highest ? DataResult.success(tiers) : DataResult.error(() -> "Tiers have one square, and a lowest wall no higher than the highest"));

        /** Those of one village. */
        public List<Tier> draw(RandomSource random) {
            return all.stream().filter(tier -> tier.hasSquare || random.nextFloat() < tier.chance).toList();
        }

        private int length() {
            return all.stream().mapToInt(Tier::depth).sum();
        }
    }

    /** @param depth along the main street @param lane the row of its lane, from its highest side @param chance that a village has it */
    public record Tier(int depth, int lane, boolean hasSquare, float chance) {
        private static final Codec<Tier> CODEC = RecordCodecBuilder.create(in -> in.group(
                Codec.intRange(8, 64).fieldOf("depth").forGetter(Tier::depth),
                Codec.intRange(2, 48).fieldOf("lane").forGetter(Tier::lane),
                Codec.BOOL.optionalFieldOf("square", false).forGetter(Tier::hasSquare),
                Codec.floatRange(0, 1).optionalFieldOf("chance", 1f).forGetter(Tier::chance)).apply(in, Tier::new));
    }

    /** @param rise over the ground, where it is not under water @param deepest how long the stilts can be */
    public record Stilts(int rise, int deepest) {
        private static final Codec<Stilts> CODEC = RecordCodecBuilder.create(in -> in.group(
                Codec.intRange(1, 8).fieldOf("rise").forGetter(Stilts::rise),
                Codec.intRange(4, 24).fieldOf("deepest").forGetter(Stilts::deepest)).apply(in, Stilts::new));
    }

    /**
     * At the end of the main street.
     *
     * @param depth    its rows
     * @param half     how far it goes on both sides
     * @param offshore how far from its edge the water is looked at: that of a river is not wide
     * @param aside    and how far on both sides of the street
     * @param beyond   rows of it that are over the water
     */
    public record Quay(int depth, int half, List<Integer> offshore, int aside, int beyond) {
        private static final List<Integer> SEA = List.of(10, 22, 36);
        private static final Codec<Quay> CODEC = RecordCodecBuilder.create(in -> in.group(
                Codec.intRange(6, 24).fieldOf("depth").forGetter(Quay::depth),
                Codec.intRange(16, 80).fieldOf("half").forGetter(Quay::half),
                ExtraCodecs.nonEmptyList(Codec.intRange(1, 48).listOf()).optionalFieldOf("offshore", SEA).forGetter(Quay::offshore),
                Codec.intRange(2, 48).optionalFieldOf("aside", 28).forGetter(Quay::aside),
                Codec.intRange(0, 12).optionalFieldOf("beyond", 5).forGetter(Quay::beyond)).apply(in, Quay::new));
    }

    /**
     * In the middle of the main street, from a basin to the edge of the quay.
     *
     * @param half   its width, its middle row aside
     * @param street what is left to walk on each side
     */
    public record Canal(int half, int street, Basin basin) {
        private static final Codec<Canal> CODEC = RecordCodecBuilder.create(in -> in.group(
                Codec.intRange(2, 6).fieldOf("half").forGetter(Canal::half),
                Codec.intRange(4, 10).fieldOf("street").forGetter(Canal::street),
                Basin.CODEC.fieldOf("basin").forGetter(Canal::basin)).apply(in, Canal::new));

        /** The width of the main street, its middle row aside. */
        int wide() {
            return half + street;
        }

        /** The same around the basin. */
        int widest() {
            return Math.max(half, basin.half) + street;
        }

        boolean isWater(int row, int aside) {
            return row >= basin.from && Math.abs(aside) <= (row <= basin.last() ? basin.half : half);
        }

        boolean isStreet(int row, int aside) {
            return Math.abs(aside) <= (row <= basin.last() + street ? widest() : wide());
        }
    }

    /** @param from its first row of the main street @param depth its rows @param half how far it goes on both sides */
    public record Basin(int from, int depth, int half) {
        private static final Codec<Basin> CODEC = RecordCodecBuilder.create(in -> in.group(
                Codec.intRange(4, 32).fieldOf("from").forGetter(Basin::from),
                Codec.intRange(4, 32).fieldOf("depth").forGetter(Basin::depth),
                Codec.intRange(2, 20).fieldOf("half").forGetter(Basin::half)).apply(in, Basin::new));

        int last() {
            return from + depth - 1;
        }
    }

    /** The row of the main street where one comes in, when something is around the village. */
    Optional<Integer> front() {
        return town.map(Town::front).or(() -> fence.map(Fence::front));
    }

    /** The middle of the main street is this far from the middle of the village. */
    int shift() {
        if (tiers.isPresent()) {
            return end / 2;
        }
        return town.isPresent() ? (town.get().back + Town.OUT) / 2 : mount.map(high -> (high.run(high.highest) + end) / 2).orElse(0);
    }

    /** How far it goes behind the end of the main street, and on both sides of it. */
    int behind() {
        return town.map(wall -> wall.back + Town.OUT).orElse(end + mount.map(high -> high.run(high.terrace)).orElse(0));
    }

    int aside() {
        return Math.max(quay.map(Quay::half).orElse(0), town.map(Town::half).orElse(lane + END));
    }

    /** How far the village goes from its middle. */
    public int reach() {
        if (tiers.isPresent()) {
            return Math.max((tiers.get().length() + end) / 2, lane + END);
        }
        if (town.isPresent()) {
            return Math.max((street + town.get().back + Town.OUT) / 2, town.get().half());
        }
        return Math.max(street / 2 + (mount.isPresent() ? shift() : end), lane + END) + (fence.isPresent() ? Fence.ROOM : 0);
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
        /** On both sides of the main gate, behind the wall. */
        WATCH("watch"),
        /** Out of the wall, not far from the main gate. */
        OUTSIDE("outside"),
        /** On the quay, facing the sea. */
        QUAY("quay"),
        /** From the quay, over the sea. */
        PIER("pier"),
        /** Afloat, at the end of a pier. */
        MOORED("moored"),
        /** Over the canal, where a lane comes to it first. */
        BRIDGE("bridge"),
        /** On the canal, along one of its sides. */
        CANAL("canal"),
        /** In the basin. */
        BASIN("basin"),
        /** At the edge of the quay, partly over the water. */
        BANK("bank"),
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

    public static final Codec<VillageSize> CODEC = RecordCodecBuilder.<VillageSize>create(in -> in.group(
            Codec.intRange(32, 160).fieldOf("street").forGetter(VillageSize::street),
            Lane.CODEC.listOf().optionalFieldOf("lanes", List.of()).forGetter(VillageSize::lanes),
            Codec.intRange(20, 80).fieldOf("lane").forGetter(VillageSize::lane),
            Codec.intRange(16, 80).optionalFieldOf("end", END).forGetter(VillageSize::end),
            Square.CODEC.fieldOf("square").forGetter(VillageSize::square),
            Mount.CODEC.optionalFieldOf("mount").forGetter(VillageSize::mount),
            Town.CODEC.optionalFieldOf("town").forGetter(VillageSize::town),
            Fence.CODEC.optionalFieldOf("fence").forGetter(VillageSize::fence),
            Tiers.CODEC.optionalFieldOf("tiers").forGetter(VillageSize::tiers),
            Stilts.CODEC.optionalFieldOf("stilts").forGetter(VillageSize::stilts),
            Quay.CODEC.optionalFieldOf("quay").forGetter(VillageSize::quay),
            Canal.CODEC.optionalFieldOf("canal").forGetter(VillageSize::canal),
            IntProvider.NON_NEGATIVE_CODEC.fieldOf("people").forGetter(VillageSize::people),
            ExtraCodecs.nonEmptyList(Wanted.CODEC.listOf()).fieldOf("wanted").forGetter(VillageSize::wanted)).apply(in, VillageSize::new))
            .validate(size -> size.lanes.isEmpty() == size.tiers.isPresent() ? DataResult.success(size) : DataResult.error(() -> "A village has either lanes or tiers"))
            .validate(size -> Stream.of(size.tiers, size.stilts, size.quay).filter(Optional::isPresent).count() <= 1 ? DataResult.success(size) : DataResult.error(() -> "A village has only one of tiers, stilts and a quay"))
            .validate(size -> size.canal.isEmpty() || size.quay.isPresent() && size.canal.get().basin().last() < size.street - size.quay.get().depth() ? DataResult.success(size) : DataResult.error(() -> "A canal goes from its basin to a quay"));
}
