package net.ctd.ctdmod.skill.art.shape;

import java.util.List;

import com.mojang.serialization.MapCodec;
import com.mojang.serialization.codecs.RecordCodecBuilder;

import net.ctd.ctdmod.skill.SkillEffect.Fact;
import net.ctd.ctdmod.skill.art.score.Force;
import net.ctd.ctdmod.skill.art.score.Score;
import net.ctd.ctdmod.skill.art.score.ScoreShape;
import net.ctd.ctdmod.skill.art.score.Zone;
import net.minecraft.util.ExtraCodecs;
import net.minecraft.world.phys.Vec3;

/**
 * The ground around its author is cut in rings, one in the other. The one they stand in opens, and burns for a while; then the one they fled to.
 *
 * @param times how many of them open
 * @param rings how many there are, {@code first} how far the one in the middle goes, {@code wide} each other one; the last one goes as far as {@code field}
 * @param burns ticks each burns once it is open, {@code again} from one touch to the next
 * @param ember strength of that, as a share of the first flame
 */
public record NineHellsShape(float field, int times, int rings, float first, float wide, float high, int burns, int again, float ember, Timing timing, Blow blow) implements ScoreShape {
    public static final String KIND = "nine_hells";
    public static final MapCodec<NineHellsShape> CODEC = RecordCodecBuilder.mapCodec(in -> in.group(
            ExtraCodecs.POSITIVE_FLOAT.fieldOf("field").forGetter(NineHellsShape::field),
            ExtraCodecs.POSITIVE_INT.fieldOf("times").forGetter(NineHellsShape::times),
            ExtraCodecs.POSITIVE_INT.fieldOf("rings").forGetter(NineHellsShape::rings),
            ExtraCodecs.POSITIVE_FLOAT.fieldOf("first").forGetter(NineHellsShape::first),
            ExtraCodecs.POSITIVE_FLOAT.fieldOf("wide").forGetter(NineHellsShape::wide),
            ExtraCodecs.POSITIVE_FLOAT.fieldOf("high").forGetter(NineHellsShape::high),
            ExtraCodecs.POSITIVE_INT.fieldOf("burns").forGetter(NineHellsShape::burns),
            ExtraCodecs.POSITIVE_INT.fieldOf("again").forGetter(NineHellsShape::again),
            ExtraCodecs.POSITIVE_FLOAT.fieldOf("ember").forGetter(NineHellsShape::ember),
            Timing.CODEC.forGetter(NineHellsShape::timing),
            Blow.CODEC.forGetter(NineHellsShape::blow)).apply(in, NineHellsShape::new));

    @Override
    public String kind() {
        return KIND;
    }

    @Override
    public float range() {
        return field;
    }

    public float inner(int ring) {
        return ring == 0 ? 0 : first + wide * (ring - 1);
    }

    public float outer(int ring) {
        return ring == rings - 1 ? field : first + wide * ring;
    }

    /** @param far from the middle, in blocks */
    public int ring(double far) {
        return far < first ? 0 : Math.min(rings - 1, 1 + (int) ((far - first) / wide));
    }

    @Override
    public void write(Score score) {
        Vec3 middle = score.ground(score.origin());
        int after = score.newGroup();
        for (int i = 0; i < times; i++) {
            int opens = timing.strikes(i);
            int ring = ring(score.prey(timing.warns(i)).subtract(middle).horizontalDistance());
            Zone zone = ring == 0 ? new Zone.Disc(middle, outer(0), high) : new Zone.Rim(middle, inner(ring), outer(ring), high);
            score.mark(i, timing.warns(i), opens, opens + burns, middle, score.heading(), outer(ring), inner(ring));
            score.beat(opens, zone, 1, score.newGroup(), 0, blow.isFelt() ? Force.away(middle, blow.push(), blow.lift()) : null, false, blow.scar());
            for (int tick = again; tick <= burns; tick += again) {
                score.beat(opens + tick, zone, ember, after, again, null, false, 0);
            }
        }
    }

    @Override
    public List<Fact> facts() {
        return List.of(Fact.of("qi_art", "count", times));
    }
}
