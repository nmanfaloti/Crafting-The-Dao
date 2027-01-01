package net.ctd.ctdmod.village.murim.event;

import java.util.Comparator;
import java.util.List;
import java.util.Map;
import java.util.Optional;

import com.mojang.serialization.Codec;
import com.mojang.serialization.codecs.RecordCodecBuilder;

import net.ctd.ctdmod.core.definition.CTDRegistries;
import net.ctd.ctdmod.combat.foe.Odds;
import net.ctd.ctdmod.village.murim.folk.Village;
import net.minecraft.core.RegistryAccess;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.ExtraCodecs;
import net.minecraft.util.RandomSource;
import net.minecraft.world.level.Level;

/**
 * When something happens in the villages, in days.
 *
 * @param least    between two events, and {@code most}
 * @param kinds    how often each kind of event comes: nothing happens when there is none of the one that is drawn
 * @param sizes    the first one that is right is the size of a village
 * @param traces   for how long something is left of an event nobody saw
 * @param thanks   for how long a village rewards those who helped
 * @param discount what they pay less, from 0 to 1
 * @param away     when nobody was near for so many ticks, what was going on is over
 */
public record Calendar(int least, int most, Map<String, Integer> kinds, List<Size> sizes, int traces, int thanks, float discount, int away) {
    /** @param has one of these buildings */
    public record Size(String name, List<String> has) {
        private static final Codec<Size> CODEC = RecordCodecBuilder.create(in -> in.group(
                Codec.STRING.fieldOf("name").forGetter(Size::name),
                Codec.STRING.listOf().fieldOf("has").forGetter(Size::has)).apply(in, Size::new));
    }

    public static final Codec<Calendar> CODEC = RecordCodecBuilder.create(in -> in.group(
            ExtraCodecs.POSITIVE_INT.fieldOf("least").forGetter(Calendar::least),
            ExtraCodecs.POSITIVE_INT.fieldOf("most").forGetter(Calendar::most),
            Codec.unboundedMap(Codec.STRING, ExtraCodecs.POSITIVE_INT).fieldOf("kinds").forGetter(Calendar::kinds),
            Size.CODEC.listOf().fieldOf("sizes").forGetter(Calendar::sizes),
            ExtraCodecs.POSITIVE_INT.fieldOf("traces").forGetter(Calendar::traces),
            ExtraCodecs.POSITIVE_INT.fieldOf("thanks").forGetter(Calendar::thanks),
            Codec.floatRange(0, 1).fieldOf("discount").forGetter(Calendar::discount),
            ExtraCodecs.POSITIVE_INT.fieldOf("away").forGetter(Calendar::away)).apply(in, Calendar::new));

    /** @param event or nothing: a quiet time @param at by the time of the day of the world, that a night of sleep moves */
    public record Plan(Optional<ResourceLocation> event, long at) {
        static final Codec<Plan> CODEC = RecordCodecBuilder.create(in -> in.group(
                ResourceLocation.CODEC.optionalFieldOf("event").forGetter(Plan::event),
                Codec.LONG.fieldOf("at").forGetter(Plan::at)).apply(in, Plan::new));
    }

    public Optional<String> size(Village village) {
        return sizes.stream().filter(size -> village.houses(size.has()).findAny().isPresent()).map(Size::name).findFirst();
    }

    /** What comes next. @param last what does not come again at once @param day from which it is counted */
    public Plan draw(RegistryAccess registries, Optional<String> size, Optional<ResourceLocation> last, long day, RandomSource random) {
        long then = (day + least + random.nextInt(Math.max(1, most - least + 1))) * Level.TICKS_PER_DAY;
        String kind = Odds.pick(kinds.keySet().stream().sorted().toList(), kinds::get, random.nextFloat());
        List<Map.Entry<ResourceLocation, VillageEvent>> all = registries.registryOrThrow(CTDRegistries.VILLAGE_EVENT).entrySet().stream()
                .map(each -> Map.entry(each.getKey().location(), each.getValue()))
                .filter(each -> each.getValue().timing().kind().equals(kind) && size.filter(each.getValue()::suits).isPresent() && !last.equals(Optional.of(each.getKey())))
                .sorted(Comparator.comparing(Map.Entry::getKey)).toList();
        if (all.isEmpty()) {
            return new Plan(Optional.empty(), then);
        }
        Map.Entry<ResourceLocation, VillageEvent> one = all.get(random.nextInt(all.size()));
        return new Plan(Optional.of(one.getKey()), then + one.getValue().timing().from());
    }
}
