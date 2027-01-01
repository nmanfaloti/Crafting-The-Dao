package net.ctd.ctdmod.village.murim.talk;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.Optional;

import com.mojang.serialization.Codec;
import com.mojang.serialization.codecs.RecordCodecBuilder;

import net.ctd.ctdmod.core.definition.CTDRegistries;
import net.ctd.ctdmod.village.murim.talk.reply.Reply;
import net.minecraft.core.RegistryAccess;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.ExtraCodecs;

/** What someone says, and what can be answered: from {@code data/<namespace>/ctdmod/talk/}. */
public record TalkScript(Map<String, Page> pages) {
    /** The page a talk begins with. */
    public static final String START = "start";

    /**
     * @param text     of the language files: {@code text.1}, {@code text.2}... They are told the name of the player and that of the sect of the village
     * @param versions how many there are
     * @param only     whether nothing more common is said when this can be
     */
    public record Line(String text, int versions, When when, boolean only) {
        private static final Codec<Line> CODEC = RecordCodecBuilder.create(in -> in.group(
                Codec.STRING.fieldOf("text").forGetter(Line::text),
                ExtraCodecs.POSITIVE_INT.optionalFieldOf("versions", 1).forGetter(Line::versions),
                When.CODEC.optionalFieldOf("when", When.ALWAYS).forGetter(Line::when),
                Codec.BOOL.optionalFieldOf("only", false).forGetter(Line::only)).apply(in, Line::new));
    }

    public record Page(List<Line> says, List<Reply> replies) {
        private static final Codec<Page> CODEC = RecordCodecBuilder.create(in -> in.group(
                ExtraCodecs.nonEmptyList(Line.CODEC.listOf()).fieldOf("says").forGetter(Page::says),
                ExtraCodecs.nonEmptyList(Reply.CODEC.listOf()).fieldOf("replies").forGetter(Page::replies)).apply(in, Page::new));

        public Component say(Scene scene) {
            List<Line> now = says.stream().filter(line -> line.when().isNow(scene)).toList();
            List<Line> rare = now.stream().filter(Line::only).toList();
            List<String> all = new ArrayList<>();
            (rare.isEmpty() ? now : rare).forEach(line -> all.addAll(versions(line.text(), line.versions())));
            return all.isEmpty() ? Component.empty() : tell(scene, all.get(scene.level().getRandom().nextInt(all.size())));
        }
    }

    public static final Codec<TalkScript> CODEC = Codec.unboundedMap(Codec.STRING, Page.CODEC).xmap(TalkScript::new, TalkScript::pages);

    public static Optional<TalkScript> of(RegistryAccess registries, ResourceLocation id) {
        return registries.registryOrThrow(CTDRegistries.TALK).getOptional(id);
    }

    public static List<String> versions(String text, int count) {
        return java.util.stream.IntStream.rangeClosed(1, count).mapToObj(number -> text + "." + number).toList();
    }

    public static Component tell(Scene scene, String text) {
        return Component.translatable(text, scene.player().getDisplayName(), Component.translatable(scene.village().sect().toLanguageKey("sect") + ".name"));
    }
}
