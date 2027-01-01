package net.ctd.ctdmod.skill.art.shape;

import java.util.List;
import java.util.Map;
import java.util.TreeMap;

import net.ctd.ctdmod.skill.art.ArtCast;
import net.ctd.ctdmod.skill.art.score.Mark;
import net.ctd.ctdmod.skill.art.score.Score;
import net.ctd.ctdmod.skill.art.score.Zone;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;

/** Talismans that hang over the ground, that any blow tears: they are marks from {@link #FIRST} on, each for the part of its number. */
public final class Talismans {
    /** From this index on, a mark is a talisman, and not what it calls. */
    public static final int FIRST = 100;
    /** How far from one someone may be and still tear it, in blocks. */
    private static final double ARM = 6;

    private Talismans() {
    }

    /** @param until when it burns by itself, if nobody tears it */
    static void hang(Score score, int which, int from, int until, Vec3 foot) {
        score.mark(FIRST + which, from, until, Math.min(until, score.lostAt(which)), foot, score.heading(), 1, 0);
    }

    static boolean hangs(Score score, int which, int at) {
        return at < score.lostAt(which);
    }

    /** Those that are torn at a tick. */
    static List<Integer> torn(ArtCast cast, Score score, int age) {
        Map<Integer, Zone.Thread> hanging = new TreeMap<>();
        AABB around = null;
        for (Mark mark : score.marks()) {
            if (mark.index() >= FIRST && age >= mark.from() && age < mark.until() && !score.isVague(mark)) {
                hanging.put(mark.index() - FIRST, new Zone.Thread(mark.place(), mark.place()));
                AABB own = AABB.ofSize(mark.place(), 2 * ARM, ARM, 2 * ARM);
                around = around == null ? own : around.minmax(own);
            }
        }
        return hanging.isEmpty() ? List.of() : ThreadCuts.cut(cast, hanging, around);
    }
}
