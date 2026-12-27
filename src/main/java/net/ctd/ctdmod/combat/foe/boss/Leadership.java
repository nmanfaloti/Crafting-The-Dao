package net.ctd.ctdmod.combat.foe.boss;

import java.util.List;

import com.mojang.serialization.Codec;
import com.mojang.serialization.codecs.RecordCodecBuilder;

import net.ctd.ctdmod.skill.art.QiArt;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.ExtraCodecs;

/**
 * How the head of a sect fights.
 *
 * @param phases from the first one, that starts with all their health
 * @param turn   the art that opens each other phase: nothing can hurt them meanwhile
 * @param leaves the arts one of which they always leave the manual of
 */
public record Leadership(Vigor vigor, Arena arena, List<Phase> phases, Ultimate ultimate, QiArt turn, int held, List<ResourceLocation> leaves, int experience) {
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

    /** @param from share of their health under which it starts @param rest ticks between two arts @param arts that come with it: they keep the others */
    public record Phase(float from, int rest, List<ResourceLocation> arts) {
        private static final Codec<Phase> CODEC = RecordCodecBuilder.create(in -> in.group(
                Codec.floatRange(0, 1).fieldOf("from").forGetter(Phase::from),
                ExtraCodecs.POSITIVE_INT.fieldOf("rest").forGetter(Phase::rest),
                ResourceLocation.CODEC.listOf().fieldOf("arts").forGetter(Phase::arts)).apply(in, Phase::new));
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
            ExtraCodecs.NON_NEGATIVE_INT.fieldOf("experience").forGetter(Leadership::experience)).apply(in, Leadership::new));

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
