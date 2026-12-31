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
 * What falls over the whole field by bands, with as much room between two of them as each is wide. The next bands are turned, and one of
 * them is always where they are then.
 *
 * @param salvos how many times it falls, {@code turn} degrees from one to the next
 * @param bands  struck at once: an odd number, the middle one is theirs
 * @param width  of each, and of the room between them, in blocks
 */
public record BandsShape(float range, int salvos, float turn, int bands, float width, float length, float high, Timing timing, Blow blow) implements ScoreShape {
    public static final String KIND = "bands";
    private static final int STAYS = 12;

    public static final MapCodec<BandsShape> CODEC = RecordCodecBuilder.mapCodec(in -> in.group(
            ExtraCodecs.POSITIVE_FLOAT.fieldOf("range").forGetter(BandsShape::range),
            ExtraCodecs.intRange(1, 8).fieldOf("salvos").forGetter(BandsShape::salvos),
            Codec.FLOAT.optionalFieldOf("turn", 90f).forGetter(BandsShape::turn),
            ExtraCodecs.intRange(1, 15).fieldOf("bands").forGetter(BandsShape::bands),
            ExtraCodecs.POSITIVE_FLOAT.fieldOf("width").forGetter(BandsShape::width),
            ExtraCodecs.POSITIVE_FLOAT.fieldOf("length").forGetter(BandsShape::length),
            ExtraCodecs.POSITIVE_FLOAT.optionalFieldOf("high", 6f).forGetter(BandsShape::high),
            Timing.CODEC.forGetter(BandsShape::timing),
            Blow.CODEC.forGetter(BandsShape::blow)).apply(in, BandsShape::new));

    @Override
    public String kind() {
        return KIND;
    }

    @Override
    public void write(Score score) {
        for (int salvo = 0; salvo < salvos; salvo++) {
            Vec3 prey = score.prey(timing.warns(salvo));
            Vec3 way = score.heading(turn * salvo);
            Vec3 aside = Score.turned(way, 90);
            int strikes = timing.strikes(salvo);
            int group = score.newGroup();
            for (int band = -(bands / 2); band <= bands / 2; band++) {
                Vec3 from = prey.add(aside.scale(2 * band * width)).subtract(way.scale(length / 2));
                score.mark(salvo, timing.warns(salvo), strikes, strikes + STAYS, from, way, width / 2, length);
                score.beat(strikes, new Zone.Strip(from, way, length, width / 2, high), 1, group, 0, blow.isFelt() ? Force.along(way, blow.push(), blow.lift()) : null, false, band == 0 ? blow.scar() : 0);
            }
        }
    }

    @Override
    public List<Fact> facts() {
        return List.of(Fact.of("qi_art", "width", width), Fact.of("qi_art", "count", salvos));
    }
}
