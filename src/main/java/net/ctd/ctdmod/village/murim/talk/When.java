package net.ctd.ctdmod.village.murim.talk;

import java.util.List;
import java.util.Optional;

import com.mojang.serialization.Codec;
import com.mojang.serialization.codecs.RecordCodecBuilder;

import net.ctd.ctdmod.village.murim.notable.Notable;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.level.biome.Biome;

/**
 * What must be so for something to be said: all that is told.
 *
 * @param from until hours of the day, that may go past the night
 * @param met   whether they talked before
 * @param kin   whether the player wears the clothes of the sect of the village
 * @param sects the player wears the clothes of one of these
 * @param ranks of who is talked to
 * @param beaten whether the player won a duel against them
 * @param news   one of these is talked of in the village
 * @param helped whether the player defended the village once
 */
public record When(Optional<Integer> from, Optional<Integer> until, Optional<Boolean> rain, Optional<Boolean> met, Optional<Boolean> kin, List<ResourceLocation> sects,
        List<String> ranks, Optional<Boolean> beaten, List<String> news, Optional<Boolean> helped) {
    public static final When ALWAYS = new When(Optional.empty(), Optional.empty(), Optional.empty(), Optional.empty(), Optional.empty(), List.of(), List.of(), Optional.empty(), List.of(), Optional.empty());
    public static final Codec<When> CODEC = RecordCodecBuilder.create(in -> in.group(
            Codec.intRange(0, 24000).optionalFieldOf("from").forGetter(When::from),
            Codec.intRange(0, 24000).optionalFieldOf("until").forGetter(When::until),
            Codec.BOOL.optionalFieldOf("rain").forGetter(When::rain),
            Codec.BOOL.optionalFieldOf("met").forGetter(When::met),
            Codec.BOOL.optionalFieldOf("kin").forGetter(When::kin),
            ResourceLocation.CODEC.listOf().optionalFieldOf("sects", List.of()).forGetter(When::sects),
            Codec.STRING.listOf().optionalFieldOf("ranks", List.of()).forGetter(When::ranks),
            Codec.BOOL.optionalFieldOf("beaten").forGetter(When::beaten),
            Codec.STRING.listOf().optionalFieldOf("news", List.of()).forGetter(When::news),
            Codec.BOOL.optionalFieldOf("helped").forGetter(When::helped)).apply(in, When::new));

    public boolean isNow(Scene scene) {
        return isTime(Notable.time(scene.level()))
                && rain.filter(wanted -> wanted != isWet(scene)).isEmpty()
                && met.filter(wanted -> wanted != scene.acquaintances().met().contains(scene.player().getUUID())).isEmpty()
                && kin.filter(wanted -> wanted != scene.wears(scene.village().sect())).isEmpty()
                && (sects.isEmpty() || sects.stream().anyMatch(scene::wears))
                && (ranks.isEmpty() || scene.rank().filter(ranks::contains).isPresent())
                && beaten.filter(wanted -> wanted != scene.acquaintances().respects().contains(scene.player().getUUID())).isEmpty()
                && (news.isEmpty() || scene.village().chronicle().news(scene.level()).stream().anyMatch(news::contains))
                && helped.filter(wanted -> wanted != scene.village().chronicle().isFriend(scene.player())).isEmpty();
    }

    /** Neither the snow nor the clouds of a desert. */
    private static boolean isWet(Scene scene) {
        return scene.level().isRaining() && scene.level().getBiome(scene.other().blockPosition()).value().getPrecipitationAt(scene.other().blockPosition()) == Biome.Precipitation.RAIN;
    }

    private boolean isTime(int time) {
        int first = from.orElse(0);
        int last = until.orElse(24000);
        return first <= last ? time >= first && time < last : time >= first || time < last;
    }
}
