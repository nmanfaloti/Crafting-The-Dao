package net.ctd.ctdmod.skill.art.score;

import java.util.List;

import net.ctd.ctdmod.combat.feat.Loose;
import net.ctd.ctdmod.network.ArtPayload;
import net.ctd.ctdmod.network.CTDNetworking;
import net.ctd.ctdmod.skill.art.ArtCast;
import net.ctd.ctdmod.skill.art.ArtShape;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.phys.Vec3;

/** A shape that is known in whole as soon as it leaves: see {@link Score}. */
public interface ScoreShape extends ArtShape {
    /** How far it is told, in blocks. */
    double SEEN = 128;

    /** Writes all that it does. Nothing else may decide of it than what the score tells: it is written again each time that someone is found. */
    void write(Score score);

    /** What it does to its author at a tick of it, on the server. @param score as it is known then */
    default void carry(ArtCast cast, Score score, int age) {
    }

    /** The parts of it that someone breaks at a tick, by the numbers that its score knows them by: see {@link Score#lostAt}. On the server only. */
    default List<Integer> broken(ArtCast cast, Score score, int age) {
        return List.of();
    }

    /** It has just hurt someone. On the server only. */
    default void reached(ArtCast cast, LivingEntity target) {
    }

    @Override
    default void unleash(ArtCast cast) {
        Vec3 origin = cast.author().position();
        Vec3 place = cast.aim(range());
        long seed = cast.level().random.nextLong();
        Score score = new Score(cast.level(), origin, cast.heading(), place, seed);
        write(score);
        int id = ScoreRun.next();
        CTDNetworking.sendNear(cast.level(), origin, SEEN, new ArtPayload(id, cast.author().getId(), cast.look(), this, origin, cast.heading(), place, seed, cast.color()));
        Loose.add(new ScoreRun(cast, this, score, id));
    }
}
