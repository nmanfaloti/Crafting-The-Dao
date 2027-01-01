package net.ctd.ctdmod.combat.foe.boss;

import java.util.List;
import java.util.Optional;

import com.mojang.serialization.Codec;
import com.mojang.serialization.codecs.RecordCodecBuilder;

import net.ctd.ctdmod.combat.foe.Flow;
import net.ctd.ctdmod.combat.foe.boss.world.BossWorld;
import net.ctd.ctdmod.skill.art.QiArt;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.ExtraCodecs;
import net.minecraft.world.BossEvent;

/**
 * How the head of a sect fights.
 *
 * @param phases from the first one, that starts with all their health
 * @param turn   the art that opens each other phase: nothing can hurt them meanwhile
 * @param leaves the arts one of which they always leave the manual of
 * @param world  where they take the fight to
 * @param bar    the colour of their life
 */
public record Leadership(Vigor vigor, Arena arena, List<Phase> phases, Ultimate ultimate, QiArt turn, int held, List<ResourceLocation> leaves, int experience, Optional<BossWorld> world, BossEvent.BossBarColor bar) {
    private static final Codec<BossEvent.BossBarColor> COLOR = Codec.STRING.xmap(BossEvent.BossBarColor::byName, BossEvent.BossBarColor::getName);

    /**
     * @param health   in half hearts, against one player
     * @param more     what each other player adds to it, as a share
     * @param steady   resistance to what pushes them, 0 to 1
     */
    public record Vigor(float health, float more, float steady) {
        private static final Codec<Vigor> CODEC = RecordCodecBuilder.create(in -> in.group(
                ExtraCodecs.POSITIVE_FLOAT.fieldOf("health").forGetter(Vigor::health),
                Codec.floatRange(0, 10).fieldOf("each_player_more").forGetter(Vigor::more),
                Codec.floatRange(0, 1).fieldOf("steady").forGetter(Vigor::steady)).apply(in, Vigor::new));

        float against(int players) {
            return health * (1 + more * Math.max(0, players - 1));
        }
    }

    /** @param radius that they do not leave, in blocks @param forgets ticks without anyone in it before they start again */
    public record Arena(float radius, int forgets) {
        private static final Codec<Arena> CODEC = RecordCodecBuilder.create(in -> in.group(
                ExtraCodecs.POSITIVE_FLOAT.fieldOf("radius").forGetter(Arena::radius),
                ExtraCodecs.POSITIVE_INT.fieldOf("forgets").forGetter(Arena::forgets)).apply(in, Arena::new));
    }

    /** @param at ticks since the trial began @param movement of their style, that goes with it */
    public record Wave(int at, String movement, QiArt art) {
        private static final Codec<Wave> CODEC = RecordCodecBuilder.create(in -> in.group(
                ExtraCodecs.NON_NEGATIVE_INT.fieldOf("at").forGetter(Wave::at),
                Codec.STRING.fieldOf("movement").forGetter(Wave::movement),
                QiArt.CODEC.codec().fieldOf("art").forGetter(Wave::art)).apply(in, Wave::new));
    }

    /**
     * What makes a trial a duel: they come down among the others while it goes on, and can be struck.
     *
     * @param after ticks since the trial began, before which they only gather it
     * @param rest  ticks between two arts
     * @param within how far from the middle of their place they go, in blocks: nobody draws them out of what closes
     * @param arts  the only ones they use meanwhile: those that the room left is enough for
     */
    public record Duel(int after, int rest, float within, List<ResourceLocation> arts) {
        private static final Codec<Duel> CODEC = RecordCodecBuilder.create(in -> in.group(
                ExtraCodecs.POSITIVE_INT.fieldOf("after").forGetter(Duel::after),
                ExtraCodecs.POSITIVE_INT.fieldOf("rest").forGetter(Duel::rest),
                ExtraCodecs.POSITIVE_FLOAT.fieldOf("within").forGetter(Duel::within),
                ResourceLocation.CODEC.listOf().fieldOf("arts").forGetter(Duel::arts)).apply(in, Duel::new));
    }

    /**
     * A moment when nothing can touch them, unless it is a duel, and others have to avoid what they let loose. They are out of breath after it.
     *
     * @param first ticks from the start of the phase to the first one, and {@code every} from one to the next
     * @param lasts ticks
     * @param opens ticks they are then helpless
     * @param rises how high over the ground they stand, in blocks
     * @param hides whether nobody sees them meanwhile
     * @param duel  how they fight while it goes on, if they do
     */
    public record Trial(int first, int every, int lasts, int opens, float rises, boolean hides, Optional<Duel> duel, List<Wave> waves) {
        private static final Codec<Trial> CODEC = RecordCodecBuilder.create(in -> in.group(
                ExtraCodecs.POSITIVE_INT.fieldOf("first").forGetter(Trial::first),
                ExtraCodecs.POSITIVE_INT.fieldOf("every").forGetter(Trial::every),
                ExtraCodecs.POSITIVE_INT.fieldOf("lasts").forGetter(Trial::lasts),
                ExtraCodecs.POSITIVE_INT.fieldOf("opens").forGetter(Trial::opens),
                Codec.floatRange(0, 6).fieldOf("rises").forGetter(Trial::rises),
                Codec.BOOL.optionalFieldOf("hides", false).forGetter(Trial::hides),
                Duel.CODEC.optionalFieldOf("duel").forGetter(Trial::duel),
                ExtraCodecs.nonEmptyList(Wave.CODEC.listOf()).fieldOf("waves").forGetter(Trial::waves)).apply(in, Trial::new));
    }

    /** What becomes of their place while they fight on it. @param first ticks from the start of the phase, and {@code every} from one to the next */
    public record Ground(int first, int every, QiArt art) {
        private static final Codec<Ground> CODEC = RecordCodecBuilder.create(in -> in.group(
                ExtraCodecs.POSITIVE_INT.fieldOf("first").forGetter(Ground::first),
                ExtraCodecs.POSITIVE_INT.fieldOf("every").forGetter(Ground::every),
                QiArt.CODEC.codec().fieldOf("art").forGetter(Ground::art)).apply(in, Ground::new));

        boolean comes(int age) {
            return age >= first && (age - first) % every == 0;
        }
    }

    /**
     * @param from  share of their health under which it starts
     * @param rest  ticks between two arts
     * @param arts  that come with it: they keep the others
     * @param flow  how they duel meanwhile; without it, as others of their level do
     */
    public record Phase(float from, int rest, List<ResourceLocation> arts, Optional<Flow> flow, Optional<Trial> trial, List<Ground> grounds) {
        private static final Codec<Phase> CODEC = RecordCodecBuilder.create(in -> in.group(
                Codec.floatRange(0, 1).fieldOf("from").forGetter(Phase::from),
                ExtraCodecs.POSITIVE_INT.fieldOf("rest").forGetter(Phase::rest),
                ResourceLocation.CODEC.listOf().fieldOf("arts").forGetter(Phase::arts),
                Flow.CODEC.optionalFieldOf("flow").forGetter(Phase::flow),
                Trial.CODEC.optionalFieldOf("trial").forGetter(Phase::trial),
                Ground.CODEC.listOf().optionalFieldOf("grounds", List.of()).forGetter(Phase::grounds)).apply(in, Phase::new));
    }

    /**
     * @param from  share of their health under which they use it
     * @param every ticks between two
     * @param falls ticks from its beginning to its blow: they do nothing else
     * @param opens ticks they are then helpless
     */
    public record Ultimate(ResourceLocation art, float from, int every, int falls, int opens) {
        private static final Codec<Ultimate> CODEC = RecordCodecBuilder.create(in -> in.group(
                ResourceLocation.CODEC.fieldOf("art").forGetter(Ultimate::art),
                Codec.floatRange(0, 1).fieldOf("from").forGetter(Ultimate::from),
                ExtraCodecs.POSITIVE_INT.fieldOf("every").forGetter(Ultimate::every),
                ExtraCodecs.POSITIVE_INT.fieldOf("falls").forGetter(Ultimate::falls),
                ExtraCodecs.POSITIVE_INT.fieldOf("opens").forGetter(Ultimate::opens)).apply(in, Ultimate::new));
    }

    public static final Codec<Leadership> CODEC = RecordCodecBuilder.create(in -> in.group(
            Vigor.CODEC.fieldOf("vigor").forGetter(Leadership::vigor),
            Arena.CODEC.fieldOf("arena").forGetter(Leadership::arena),
            ExtraCodecs.nonEmptyList(Phase.CODEC.listOf()).fieldOf("phases").forGetter(Leadership::phases),
            Ultimate.CODEC.fieldOf("ultimate").forGetter(Leadership::ultimate),
            QiArt.CODEC.codec().fieldOf("turn").forGetter(Leadership::turn),
            ExtraCodecs.POSITIVE_INT.fieldOf("held").forGetter(Leadership::held),
            ResourceLocation.CODEC.listOf().fieldOf("leaves").forGetter(Leadership::leaves),
            ExtraCodecs.NON_NEGATIVE_INT.fieldOf("experience").forGetter(Leadership::experience),
            BossWorld.CODEC.optionalFieldOf("world").forGetter(Leadership::world),
            COLOR.optionalFieldOf("bar", BossEvent.BossBarColor.PINK).forGetter(Leadership::bar)).apply(in, Leadership::new));

    /** The phase that this share of their health belongs to. */
    public int phaseAt(float health) {
        int phase = 0;
        while (phase + 1 < phases.size() && health <= phases.get(phase + 1).from) {
            phase++;
        }
        return phase;
    }

    /** All that they may use in a phase. */
    public List<ResourceLocation> artsIn(int phase) {
        return phases.subList(0, phase + 1).stream().flatMap(one -> one.arts.stream()).distinct().toList();
    }
}
