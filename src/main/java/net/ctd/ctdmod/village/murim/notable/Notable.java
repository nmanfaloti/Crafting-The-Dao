package net.ctd.ctdmod.village.murim.notable;

import java.util.List;
import java.util.Map;
import java.util.Optional;

import com.mojang.serialization.Codec;
import com.mojang.serialization.codecs.RecordCodecBuilder;

import net.ctd.ctdmod.core.definition.CTDRegistries;
import net.ctd.ctdmod.village.murim.folk.Village;
import net.minecraft.core.RegistryAccess;
import net.minecraft.resources.ResourceKey;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.ExtraCodecs;
import net.minecraft.world.level.Level;

/**
 * Someone everybody knows in a village, from {@code data/<namespace>/ctdmod/village_notable/}: the innkeeper, the beggar... They wear
 * {@code outfits/village/<id>_...}, and there is one in each village that has what they need.
 *
 * @param needs   kinds of buildings: any of them is enough for one to live there
 * @param stays   where they are, from which hour
 * @param rest    when they go to bed
 * @param passing for the other villages, if they come there at times
 * @param talk    what they say
 * @param names   how many names of their own they have, in the language files; none for those who are called as everyone is
 */
public record Notable(List<String> needs, List<Stay> stays, int rest, Optional<Passing> passing, ResourceLocation talk, int names) {
    /** @param kinds of buildings: the first one that is there */
    public record Stay(int from, List<String> kinds, Spot spot) {
        private static final Codec<Stay> CODEC = RecordCodecBuilder.create(in -> in.group(
                Codec.intRange(0, 23999).fieldOf("from").forGetter(Stay::from),
                ExtraCodecs.nonEmptyList(Codec.STRING.listOf()).fieldOf("kinds").forGetter(Stay::kinds),
                Spot.CODEC.fieldOf("spot").forGetter(Stay::spot)).apply(in, Stay::new));
    }

    /** They stay this many days, once in so many, and not on the same ones in every village. */
    public record Passing(List<String> needs, int every, int days, List<Stay> stays) {
        private static final Codec<Passing> CODEC = RecordCodecBuilder.create(in -> in.group(
                Codec.STRING.listOf().fieldOf("needs").forGetter(Passing::needs),
                ExtraCodecs.POSITIVE_INT.fieldOf("every").forGetter(Passing::every),
                ExtraCodecs.POSITIVE_INT.fieldOf("days").forGetter(Passing::days),
                ExtraCodecs.nonEmptyList(Stay.CODEC.listOf()).fieldOf("stays").forGetter(Passing::stays)).apply(in, Passing::new));

        public boolean isDue(long village, long day) {
            return Math.floorMod(day + Long.hashCode(village), every) < days;
        }
    }

    public static final Codec<Notable> CODEC = RecordCodecBuilder.create(in -> in.group(
            Codec.STRING.listOf().fieldOf("needs").forGetter(Notable::needs),
            ExtraCodecs.nonEmptyList(Stay.CODEC.listOf()).fieldOf("stays").forGetter(Notable::stays),
            Codec.intRange(0, 23999).fieldOf("rest").forGetter(Notable::rest),
            Passing.CODEC.optionalFieldOf("passing").forGetter(Notable::passing),
            ResourceLocation.CODEC.fieldOf("talk").forGetter(Notable::talk),
            ExtraCodecs.NON_NEGATIVE_INT.optionalFieldOf("names", 0).forGetter(Notable::names)).apply(in, Notable::new));

    public static Optional<Notable> of(RegistryAccess registries, ResourceLocation role) {
        return registries.registryOrThrow(CTDRegistries.VILLAGE_NOTABLE).getOptional(role);
    }

    public static List<Map.Entry<ResourceKey<Notable>, Notable>> all(RegistryAccess registries) {
        return List.copyOf(registries.registryOrThrow(CTDRegistries.VILLAGE_NOTABLE).entrySet());
    }

    /** Whether they live there: otherwise they may only pass by. */
    public boolean livesIn(Village village) {
        return village.houses(needs).findAny().isPresent();
    }

    /** Where they are during this day; nowhere if they are not in this village. */
    public List<Stay> stays(Village village, long day) {
        if (livesIn(village)) {
            return stays;
        }
        return passing.filter(rule -> rule.isDue(village.id(), day) && village.houses(rule.needs()).findAny().isPresent()).map(Passing::stays).orElse(List.of());
    }

    /** The one that goes on at this time; before the first one, the first. */
    public static Optional<Stay> at(List<Stay> stays, int time) {
        return stays.stream().filter(stay -> stay.from() <= time).reduce((first, second) -> second).or(() -> stays.stream().findFirst());
    }

    public static long day(Level level) {
        return level.getDayTime() / Level.TICKS_PER_DAY;
    }

    public static int time(Level level) {
        return (int) (level.getDayTime() % Level.TICKS_PER_DAY);
    }

    public static String key(ResourceLocation role) {
        return role.toLanguageKey("village_notable");
    }

}
