package net.ctd.ctdmod.village.murim.folk;

import java.util.List;
import java.util.Map;

import com.mojang.serialization.Codec;
import com.mojang.serialization.codecs.RecordCodecBuilder;

import net.ctd.ctdmod.CTDMod;
import net.ctd.ctdmod.core.definition.CTDRegistries;
import net.ctd.ctdmod.village.murim.duel.DuelRules;
import net.ctd.ctdmod.village.murim.event.Calendar;
import net.ctd.ctdmod.village.murim.notable.Names;
import net.minecraft.core.RegistryAccess;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.resources.ResourceKey;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.ExtraCodecs;
import net.minecraft.util.RandomSource;
import net.minecraft.world.entity.schedule.Activity;

/**
 * How people live in the villages of the murim, from {@code data/ctdmod/ctdmod/village_life/default.json}. Distances are in blocks, times in ticks.
 *
 * @param awake   how close a player must be to a village for anything to happen there
 * @param names   what they are called
 * @param hearing how far from each other two people can talk
 * @param news    how far people know what there is
 * @param garrison how many of each rank its dojo has at least, by size of the village: see {@link Calendar#sizes}
 */
public record VillageLife(int awake, Day day, Looks looks, Rota rota, Defense defense, Newcomers newcomers, Guests guests, Names names, int hearing, int news, Night night, DuelRules duel, Calendar calendar, Map<String, Map<String, Integer>> garrison) {
    /** @param at time of the day */
    public record Moment(int at, Activity activity) {
        private static final Codec<Moment> CODEC = RecordCodecBuilder.create(in -> in.group(
                Codec.intRange(0, 23999).fieldOf("at").forGetter(Moment::at),
                BuiltInRegistries.ACTIVITY.byNameCodec().fieldOf("activity").forGetter(Moment::activity)).apply(in, Moment::new));
    }

    /**
     * @param outings where they go during an activity, by kind of building
     * @param stays   how long they stay at the same place, from 1 to 2 times this
     * @param mimics  share of the children who go and watch the disciples
     */
    public record Day(List<Moment> adults, List<Moment> children, Map<Activity, List<String>> outings, int stays, float mimics) {
        private static final Codec<Day> CODEC = RecordCodecBuilder.create(in -> in.group(
                Moment.CODEC.listOf().fieldOf("adults").forGetter(Day::adults),
                Moment.CODEC.listOf().fieldOf("children").forGetter(Day::children),
                Codec.unboundedMap(BuiltInRegistries.ACTIVITY.byNameCodec(), Codec.STRING.listOf()).fieldOf("outings").forGetter(Day::outings),
                ExtraCodecs.POSITIVE_INT.fieldOf("stays").forGetter(Day::stays),
                Codec.floatRange(0, 1).fieldOf("mimics").forGetter(Day::mimics)).apply(in, Day::new));
    }

    public record Face(String face, boolean woman, List<String> hairs) {
        private static final Codec<Face> CODEC = RecordCodecBuilder.create(in -> in.group(
                Codec.STRING.fieldOf("face").forGetter(Face::face),
                Codec.BOOL.fieldOf("woman").forGetter(Face::woman),
                ExtraCodecs.nonEmptyList(Codec.STRING.listOf()).fieldOf("hairs").forGetter(Face::hairs)).apply(in, Face::new));
    }

    /** @param children how often someone who comes with a new village is a child */
    public record Looks(List<Face> faces, float children) {
        private static final Codec<Looks> CODEC = RecordCodecBuilder.create(in -> in.group(
                ExtraCodecs.nonEmptyList(Face.CODEC.listOf()).fieldOf("faces").forGetter(Looks::faces),
                Codec.floatRange(0, 1).fieldOf("children").forGetter(Looks::children)).apply(in, Looks::new));

        public Face draw(RandomSource random) {
            return faces.get(random.nextInt(faces.size()));
        }
    }

    /** @param posts who is alone has the first one, and so on */
    public record Shift(int at, List<String> posts) {
        private static final Codec<Shift> CODEC = RecordCodecBuilder.create(in -> in.group(
                Codec.intRange(0, 23999).fieldOf("at").forGetter(Shift::at),
                ExtraCodecs.nonEmptyList(Codec.STRING.listOf()).fieldOf("posts").forGetter(Shift::posts)).apply(in, Shift::new));
    }

    /** @param fixed the ranks that always have the same post */
    public record Rota(List<Shift> shifts, Map<String, String> fixed) {
        private static final Codec<Rota> CODEC = RecordCodecBuilder.create(in -> in.group(
                ExtraCodecs.nonEmptyList(Shift.CODEC.listOf()).fieldOf("shifts").forGetter(Rota::shifts),
                Codec.unboundedMap(Codec.STRING, Codec.STRING).fieldOf("fixed").forGetter(Rota::fixed)).apply(in, Rota::new));

        /** The number of the one that goes on at this time of the day. */
        public int shift(int time) {
            int now = shifts.size() - 1;
            for (int i = 0; i < shifts.size(); i++) {
                if (shifts.get(i).at() <= time) {
                    now = i;
                }
            }
            return now;
        }
    }

    /**
     * @param reach    how close to a house something is a danger
     * @param chases   how far from the village it is pursued
     * @param hears    how far from a danger people hide, and disciples help
     * @param calm     for how long there must be no danger before people come out
     * @param warning  how long a player is remembered as warned
     * @param forgets  after how long a danger that nobody could reach is no longer one
     * @param paths    the cultivators who are never welcome
     */
    public record Defense(int reach, int chases, int hears, int calm, int warning, int forgets, List<ResourceLocation> paths) {
        private static final Codec<Defense> CODEC = RecordCodecBuilder.create(in -> in.group(
                ExtraCodecs.POSITIVE_INT.fieldOf("reach").forGetter(Defense::reach),
                ExtraCodecs.POSITIVE_INT.fieldOf("chases").forGetter(Defense::chases),
                ExtraCodecs.POSITIVE_INT.fieldOf("hears").forGetter(Defense::hears),
                ExtraCodecs.POSITIVE_INT.fieldOf("calm").forGetter(Defense::calm),
                ExtraCodecs.POSITIVE_INT.fieldOf("warning").forGetter(Defense::warning),
                ExtraCodecs.POSITIVE_INT.fieldOf("forgets").forGetter(Defense::forgets),
                ResourceLocation.CODEC.listOf().fieldOf("paths").forGetter(Defense::paths)).apply(in, Defense::new));
    }

    /**
     * Who takes the place of the dead.
     *
     * @param unseen how far from every player they come, at least
     */
    public record Newcomers(int resident, int member, int unseen) {
        private static final Codec<Newcomers> CODEC = RecordCodecBuilder.create(in -> in.group(
                ExtraCodecs.POSITIVE_INT.fieldOf("resident").forGetter(Newcomers::resident),
                ExtraCodecs.POSITIVE_INT.fieldOf("member").forGetter(Newcomers::member),
                ExtraCodecs.POSITIVE_INT.fieldOf("unseen").forGetter(Newcomers::unseen)).apply(in, Newcomers::new));
    }

    /**
     * Cultivators who spend the evening at the inn.
     *
     * @param chance each day @param from time of the day at which they come @param until the time at which they go
     */
    public record Guests(float chance, int from, int until) {
        private static final Codec<Guests> CODEC = RecordCodecBuilder.create(in -> in.group(
                Codec.floatRange(0, 1).fieldOf("chance").forGetter(Guests::chance),
                Codec.intRange(0, 23999).fieldOf("from").forGetter(Guests::from),
                Codec.intRange(0, 23999).fieldOf("until").forGetter(Guests::until)).apply(in, Guests::new));

        public boolean isTime(int time) {
            return time >= from && time < until;
        }
    }

    /** After a night in a bed that was paid for. @param strength of the Qi that comes back, in percent by the minute @param lasts how long, in ticks */
    public record Night(int strength, int lasts) {
        private static final Codec<Night> CODEC = RecordCodecBuilder.create(in -> in.group(
                ExtraCodecs.POSITIVE_INT.fieldOf("strength").forGetter(Night::strength),
                ExtraCodecs.POSITIVE_INT.fieldOf("lasts").forGetter(Night::lasts)).apply(in, Night::new));
    }

    public static final Codec<VillageLife> CODEC = RecordCodecBuilder.create(in -> in.group(
            ExtraCodecs.POSITIVE_INT.fieldOf("awake").forGetter(VillageLife::awake),
            Day.CODEC.fieldOf("day").forGetter(VillageLife::day),
            Looks.CODEC.fieldOf("looks").forGetter(VillageLife::looks),
            Rota.CODEC.fieldOf("rota").forGetter(VillageLife::rota),
            Defense.CODEC.fieldOf("defense").forGetter(VillageLife::defense),
            Newcomers.CODEC.fieldOf("newcomers").forGetter(VillageLife::newcomers),
            Guests.CODEC.fieldOf("guests").forGetter(VillageLife::guests),
            Names.CODEC.fieldOf("names").forGetter(VillageLife::names),
            ExtraCodecs.POSITIVE_INT.fieldOf("hearing").forGetter(VillageLife::hearing),
            ExtraCodecs.POSITIVE_INT.fieldOf("news").forGetter(VillageLife::news),
            Night.CODEC.fieldOf("night").forGetter(VillageLife::night),
            DuelRules.CODEC.fieldOf("duel").forGetter(VillageLife::duel),
            Calendar.CODEC.fieldOf("calendar").forGetter(VillageLife::calendar),
            Codec.unboundedMap(Codec.STRING, Codec.unboundedMap(Codec.STRING, ExtraCodecs.POSITIVE_INT)).fieldOf("garrison").forGetter(VillageLife::garrison)).apply(in, VillageLife::new));

    private static final ResourceKey<VillageLife> DEFAULT = ResourceKey.create(CTDRegistries.VILLAGE_LIFE, ResourceLocation.fromNamespaceAndPath(CTDMod.MODID, "default"));

    public static VillageLife of(RegistryAccess registries) {
        return registries.registryOrThrow(CTDRegistries.VILLAGE_LIFE).getOrThrow(DEFAULT);
    }
}
