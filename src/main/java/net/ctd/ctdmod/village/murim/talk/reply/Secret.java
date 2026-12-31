package net.ctd.ctdmod.village.murim.talk.reply;

import java.util.List;
import java.util.Optional;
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
import net.minecraft.core.Holder;
import net.minecraft.core.HolderSet;
import net.minecraft.core.RegistryCodecs;
import net.minecraft.core.registries.Registries;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.ExtraCodecs;
import net.minecraft.util.Mth;
import net.minecraft.util.RandomSource;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.levelgen.structure.Structure;

/**
 * Tells where a place is, or lies. It is the same all day long, and paid once.
 *
 * @param among   the nearest one of these
 * @param guest   if told, only the villages where this notable is today
 * @param lies    one time out of so many
 * @param blur    how far from it it may be, in blocks
 * @param truth   what is said then, and @param lie when it is not: that always has something strange in it
 */
public record Secret(String text, HolderSet<Structure> among, Optional<Guest> guest, Price price, int lies, int blur, Lines truth, Lines lie, String then) implements Reply {
    /** @param passing where they are not every day */
    public record Guest(ResourceLocation who, HolderSet<Structure> passing) {
        private static final Codec<Guest> CODEC = RecordCodecBuilder.create(in -> in.group(
                ResourceLocation.CODEC.fieldOf("who").forGetter(Guest::who),
                RegistryCodecs.homogeneousList(Registries.STRUCTURE).fieldOf("passing").forGetter(Guest::passing)).apply(in, Guest::new));
    }

    public record Lines(String text, int versions) {
        private static final Codec<Lines> CODEC = RecordCodecBuilder.create(in -> in.group(
                Codec.STRING.fieldOf("text").forGetter(Lines::text),
                ExtraCodecs.POSITIVE_INT.fieldOf("versions").forGetter(Lines::versions)).apply(in, Lines::new));
    }

    /** What is told today. */
    public record Told(Site site, BlockPos at, boolean isLie, String line) {
    }

    static final MapCodec<Secret> CODEC = RecordCodecBuilder.mapCodec(in -> in.group(
            Codec.STRING.fieldOf("text").forGetter(Secret::text),
            RegistryCodecs.homogeneousList(Registries.STRUCTURE).fieldOf("among").forGetter(Secret::among),
            Guest.CODEC.optionalFieldOf("guest").forGetter(Secret::guest),
            Price.CODEC.fieldOf("price").forGetter(Secret::price),
            ExtraCodecs.POSITIVE_INT.fieldOf("lies").forGetter(Secret::lies),
            ExtraCodecs.POSITIVE_INT.fieldOf("blur").forGetter(Secret::blur),
            Lines.CODEC.fieldOf("truth").forGetter(Secret::truth),
            Lines.CODEC.fieldOf("lie").forGetter(Secret::lie),
            Codec.STRING.fieldOf("then").forGetter(Secret::then)).apply(in, Secret::new));
    /** A lie leads this far from the true place, in blocks. */
    private static final int WRONG = 500;
    private static final int WORSE = 1500;

    @Override
    public MapCodec<Secret> codec() {
        return CODEC;
    }

    @Override
    public List<Choice> offer(Scene scene) {
        long day = Notable.day(scene.level());
        Optional<Told> today = today(scene, day);
        Set<String> told = scene.village().dealings().told(scene.player(), day);
        Optional<Component> refusal = today.isPresent() ? Optional.empty() : Optional.of(Reply.text("talk.ctdmod.knows_nothing"));
        return List.of(new Choice(Reply.text(text), ItemStack.EMPTY, today.isEmpty() || told.contains(text) ? Optional.empty() : Optional.of(price), refusal, () -> {
            told.add(text);
            Told what = today.orElseThrow();
            return Choice.Outcome.say(Component.translatable(what.line(), Reply.text("site." + what.site().word(scene.level().registryAccess())), what.at().getX(), what.at().getZ()), then);
        }));
    }

    /** Decided by the village and the day alone. */
    public Optional<Told> today(Scene scene, long day) {
        var structures = scene.level().registryAccess().registryOrThrow(Registries.STRUCTURE);
        return scene.village().dealings().sites().stream().filter(site -> structures.getHolder(site.structure()).filter(kind -> among.contains(kind) && isWelcome(scene, site, kind, day)).isPresent()).findFirst().map(site -> {
            RandomSource random = RandomSource.create((scene.village().id() * 31 + day) * 31 + text.hashCode());
            random.nextLong();
            boolean isLie = random.nextInt(lies) == 0;
            Lines said = isLie ? lie : truth;
            float way = random.nextFloat() * Mth.TWO_PI;
            float far = isLie ? Mth.lerp(random.nextFloat(), WRONG, WORSE) : random.nextFloat() * blur;
            BlockPos at = site.at().offset(Math.round(Mth.cos(way) * far), 0, Math.round(Mth.sin(way) * far));
            return new Told(site, at, isLie, said.text() + "." + (1 + random.nextInt(said.versions())));
        });
    }

    private boolean isWelcome(Scene scene, Site site, Holder<Structure> kind, long day) {
        return guest.filter(guest -> guest.passing().contains(kind)
                && Notable.of(scene.level().registryAccess(), guest.who()).flatMap(Notable::passing).filter(rule -> rule.isDue(site.chunk(), day)).isEmpty()).isEmpty();
    }
}
