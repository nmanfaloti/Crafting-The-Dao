package net.ctd.ctdmod.skill.art.shape;

import java.util.List;

import com.mojang.serialization.Codec;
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
 * An open hand as large as a field comes down flat, several times: one stands between its fingers.
 *
 * @param size half of its length, in blocks
 * @param turn degrees from one to the next
 */
public record PrintShape(float range, int count, float size, float high, float turn, Timing timing, Blow blow) implements ScoreShape {
    public static final String KIND = "print";
    /** Of its palm, as a share of its size. */
    public static final float PALM = 0.42f;
    private static final int STAYS = 20;

    /**
     * A finger, as shares of the size of the hand: the model has the same, see hand_open in tools/models3d/spirits.py, and so has its shadow, see PRINT in forge_light.fsh.
     *
     * @param aside where it starts from the middle of the palm, to the right, and {@code ahead} towards the fingers
     * @param degrees that it goes to the right @param half of its width
     */
    public record Finger(float aside, float ahead, float degrees, float length, float half) {
        /** Where it starts. @param way that of the hand */
        public Vec3 from(Vec3 palm, Vec3 way, float size) {
            return palm.add(way.scale(ahead * size)).add(Score.turned(way, 90).scale(aside * size));
        }
    }

    public static final List<Finger> FINGERS = List.of(new Finger(-0.20f, -0.30f, -49, 0.86f, 0.10f), new Finger(-0.335f, 0.30f, -23, 0.80f, 0.10f), new Finger(-0.115f, 0.34f, -7, 0.92f, 0.105f),
            new Finger(0.115f, 0.33f, 8, 0.86f, 0.10f), new Finger(0.325f, 0.25f, 25, 0.69f, 0.09f));

    public static final MapCodec<PrintShape> CODEC = RecordCodecBuilder.mapCodec(in -> in.group(
            ExtraCodecs.POSITIVE_FLOAT.fieldOf("range").forGetter(PrintShape::range),
            ExtraCodecs.intRange(1, 8).optionalFieldOf("count", 1).forGetter(PrintShape::count),
            ExtraCodecs.POSITIVE_FLOAT.fieldOf("size").forGetter(PrintShape::size),
            ExtraCodecs.POSITIVE_FLOAT.optionalFieldOf("high", 6f).forGetter(PrintShape::high),
            Codec.FLOAT.optionalFieldOf("turn", 0f).forGetter(PrintShape::turn),
            Timing.CODEC.forGetter(PrintShape::timing),
            Blow.CODEC.forGetter(PrintShape::blow)).apply(in, PrintShape::new));

    @Override
    public String kind() {
        return KIND;
    }

    /** Its mark is in the middle of the palm, and goes as the fingers do. */
    @Override
    public void write(Score score) {
        for (int i = 0; i < count; i++) {
            Vec3 palm = score.prey(timing.warns(i));
            Vec3 way = score.heading(turn * i);
            int strikes = timing.strikes(i);
            int group = score.newGroup();
            Force force = blow.isFelt() ? Force.away(palm, blow.push(), blow.lift()) : null;
            score.mark(i, timing.warns(i), strikes, strikes + STAYS, palm, way, size, high);
            score.beat(strikes, new Zone.Disc(palm, PALM * size, high), 1, group, 0, force, false, blow.scar());
            for (Finger finger : FINGERS) {
                score.beat(strikes, new Zone.Strip(finger.from(palm, way, size), Score.turned(way, finger.degrees), finger.length * size, finger.half * size, high), 1, group, 0, force, false, 0);
            }
        }
    }

    @Override
    public List<Fact> facts() {
        return List.of(Fact.of("qi_art", "radius", size), Fact.of("qi_art", "count", count));
    }
}
