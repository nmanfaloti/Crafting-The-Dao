package net.ctd.ctdmod.village.murim.talk.reply;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.Optional;
import java.util.Random;
import java.util.Set;

import com.mojang.serialization.Codec;
import com.mojang.serialization.MapCodec;
import com.mojang.serialization.codecs.RecordCodecBuilder;

import net.ctd.ctdmod.village.murim.talk.Choice;
import net.ctd.ctdmod.village.murim.notable.Notable;
import net.ctd.ctdmod.village.murim.talk.Price;
import net.ctd.ctdmod.village.murim.talk.Scene;
import net.ctd.ctdmod.village.murim.talk.site.Site;
import net.minecraft.core.BlockPos;
import net.minecraft.network.chat.Component;
import net.minecraft.util.ExtraCodecs;
import net.minecraft.world.item.ItemStack;

/**
 * Tells of a {@link Site}: which way, and how far as one walks. The first one of a day is always the same, and costs nothing.
 *
 * @param price of the next ones @param versions of what is told of each place @param nothing when there is nothing to tell
 */
record Rumor(String text, String more, Price price, int versions, String nothing, String then) implements Reply {
    static final MapCodec<Rumor> CODEC = RecordCodecBuilder.mapCodec(in -> in.group(
            Codec.STRING.fieldOf("text").forGetter(Rumor::text),
            Codec.STRING.fieldOf("more").forGetter(Rumor::more),
            Price.CODEC.fieldOf("price").forGetter(Rumor::price),
            ExtraCodecs.POSITIVE_INT.fieldOf("versions").forGetter(Rumor::versions),
            Codec.STRING.fieldOf("nothing").forGetter(Rumor::nothing),
            Codec.STRING.fieldOf("then").forGetter(Rumor::then)).apply(in, Rumor::new));
    private static final String TOLD = "rumor ";

    @Override
    public MapCodec<Rumor> codec() {
        return CODEC;
    }

    @Override
    public List<Choice> offer(Scene scene) {
        long day = Notable.day(scene.level());
        List<Site> today = new ArrayList<>(scene.village().dealings().sites());
        Collections.shuffle(today, new Random(scene.village().id() * 31 + day));
        Set<String> told = scene.village().dealings().told(scene.player(), day);
        Choice free = Choice.free(Reply.text(text), () -> today.isEmpty() ? Choice.Outcome.fail(Reply.text(nothing), then) : tell(scene, today.getFirst(), told));
        List<Site> left = today.stream().skip(1).filter(site -> !told.contains(name(site))).toList();
        if (today.isEmpty() || !told.contains(name(today.getFirst()))) {
            return List.of(free);
        }
        return List.of(free, new Choice(Reply.text(more), ItemStack.EMPTY, Optional.of(price), left.isEmpty() ? Optional.of(Reply.text("talk.ctdmod.told_all")) : Optional.empty(), () -> tell(scene, left.getFirst(), told)));
    }

    private static String name(Site site) {
        return TOLD + site.chunk() + site.structure();
    }

    private Choice.Outcome tell(Scene scene, Site site, Set<String> told) {
        told.add(name(site));
        return Choice.Outcome.say(line(scene, site), then);
    }

    private Component line(Scene scene, Site site) {
        BlockPos here = scene.other().blockPosition();
        String word = "rumor." + site.word(scene.level().registryAccess()) + "." + (1 + Math.floorMod(site.chunk() + Notable.day(scene.level()), versions));
        return Component.translatable(word, Reply.text("way.ctdmod." + Site.way(here, site.at())), Reply.text("walk.ctdmod." + Site.walk(here, site.at())));
    }
}
