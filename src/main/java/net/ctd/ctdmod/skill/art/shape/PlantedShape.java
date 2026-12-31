package net.ctd.ctdmod.skill.art.shape;

import java.util.ArrayList;
import java.util.List;

import com.mojang.serialization.MapCodec;
import com.mojang.serialization.codecs.RecordCodecBuilder;

import net.ctd.ctdmod.combat.Fighter;
import net.ctd.ctdmod.combat.Reappear;
import net.ctd.ctdmod.combat.boon.Rushing;
import net.ctd.ctdmod.skill.SkillEffect.Fact;
import net.ctd.ctdmod.skill.art.ArtCast;
import net.ctd.ctdmod.skill.art.score.Force;
import net.ctd.ctdmod.skill.art.score.Score;
import net.ctd.ctdmod.skill.art.score.ScoreShape;
import net.ctd.ctdmod.skill.art.score.Track;
import net.ctd.ctdmod.skill.art.score.Zone;
import net.minecraft.util.ExtraCodecs;
import net.minecraft.world.phys.Vec3;

/**
 * Its author throws their weapon, that stays in the ground where whom they aim at was, and comes back to it in a single leap. The ground
 * bursts all around it as they land: one has to go away from the weapon.
 *
 * @param point  how far around it the weapon itself touches, in blocks, and {@code radius} the burst
 * @param lands  ticks it flies
 * @param leaves ticks it waits there before they come, and {@code takes} how long they are in the air
 * @param share  what the weapon does, as a share of what the burst does
 */
public record PlantedShape(float range, float point, float radius, float high, int lands, int leaves, int takes, float share, Blow blow) implements ScoreShape {
    public static final String KIND = "planted";
    /** Its marks: the weapon in the ground, then the burst. */
    public static final int WEAPON = 0;
    public static final int BURST = 1;
    private static final int STAYS = 16;

    public static final MapCodec<PlantedShape> CODEC = RecordCodecBuilder.mapCodec(in -> in.group(
            ExtraCodecs.POSITIVE_FLOAT.fieldOf("range").forGetter(PlantedShape::range),
            ExtraCodecs.POSITIVE_FLOAT.fieldOf("point").forGetter(PlantedShape::point),
            ExtraCodecs.POSITIVE_FLOAT.fieldOf("radius").forGetter(PlantedShape::radius),
            ExtraCodecs.POSITIVE_FLOAT.optionalFieldOf("high", 4f).forGetter(PlantedShape::high),
            ExtraCodecs.POSITIVE_INT.fieldOf("lands").forGetter(PlantedShape::lands),
            ExtraCodecs.POSITIVE_INT.fieldOf("leaves").forGetter(PlantedShape::leaves),
            ExtraCodecs.POSITIVE_INT.fieldOf("takes").forGetter(PlantedShape::takes),
            ExtraCodecs.POSITIVE_FLOAT.optionalFieldOf("share", 0.4f).forGetter(PlantedShape::share),
            Blow.CODEC.forGetter(PlantedShape::blow)).apply(in, PlantedShape::new));

    @Override
    public String kind() {
        return KIND;
    }

    /** When the ground bursts, in ticks. */
    public int bursts() {
        return lands + leaves + takes;
    }

    @Override
    public void write(Score score) {
        Vec3 prey = score.prey(0);
        Vec3 way = score.toward(prey);
        Vec3 from = score.origin();
        Vec3 at = score.ground(prey);
        float far = (float) at.subtract(from).horizontalDistance();
        score.mark(WEAPON, 0, lands, bursts() + STAYS, at, way, point, far);
        score.mark(BURST, 0, bursts(), bursts() + STAYS, at, way, radius, far);
        score.track(WEAPON, 0, straight(from, at, lands), way, point);
        score.track(BURST, lands + leaves, straight(from, at, takes), way, radius);
        score.beat(lands, new Zone.Disc(at, point, high), share, score.newGroup(), 0, null, false, 0);
        score.beat(bursts(), new Zone.Disc(at, radius, high), 1, score.newGroup(), 0, blow.isFelt() ? Force.away(at, blow.push(), blow.lift()) : null, false, blow.scar());
    }

    private static List<Vec3> straight(Vec3 from, Vec3 to, int ticks) {
        List<Vec3> points = new ArrayList<>();
        for (int i = 0; i <= ticks; i++) {
            points.add(from.lerp(to, (double) i / ticks));
        }
        return points;
    }

    @Override
    public void carry(ArtCast cast, Score score, int age) {
        Fighter fighter = Fighter.of(cast.author());
        if (age == lands + leaves && fighter != null && fighter.boon() == null) {
            fighter.grant(new Rushing(takes));
        } else if (age == bursts()) {
            Track leap = score.tracks().getLast();
            Reappear.near(cast.author(), leap.points().getLast(), leap.points().getFirst(), leap.way());
        }
    }

    @Override
    public List<Fact> facts() {
        return List.of(Fact.of("qi_art", "width", 2 * radius));
    }
}
