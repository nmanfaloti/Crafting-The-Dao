package net.ctd.ctdmod.skill.art.shape;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;

import net.ctd.ctdmod.combat.Fighter;
import net.ctd.ctdmod.combat.action.StrikeAction;
import net.ctd.ctdmod.combat.action.TechniqueAction;
import net.ctd.ctdmod.skill.art.ArtCast;
import net.ctd.ctdmod.skill.art.score.Zone;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;

/** Who cuts the threads of an art: any blow given before one of them does, with a weapon or a bare hand. */
final class ThreadCuts {
    /** How far a hand reaches without the style of a weapon, in blocks. */
    private static final double HAND = 3;
    /** How far aside of where they look a blow still cuts, as a cosine; so near, all of it does. */
    private static final double AHEAD = 0.35;
    private static final double AGAINST = 1;

    private ThreadCuts() {
    }

    /** Which of these threads are cut now. @param threads by their numbers @param around where those who may cut them are looked for */
    static List<Integer> cut(ArtCast cast, Map<Integer, Zone.Thread> threads, AABB around) {
        List<Integer> cut = new ArrayList<>();
        for (LivingEntity one : cast.level().getEntitiesOfClass(LivingEntity.class, around, cast::mayTouch)) {
            double reach = reach(one);
            if (reach > 0) {
                threads.forEach((number, thread) -> {
                    if (!cut.contains(number) && reaches(one, thread, reach)) {
                        cut.add(number);
                    }
                });
            }
        }
        return cut;
    }

    /** How far the blow they give at this very tick goes, 0 if they give none. */
    private static double reach(LivingEntity one) {
        Fighter fighter = Fighter.of(one);
        if (fighter != null && fighter.action() instanceof StrikeAction blow) {
            return blow.age() >= blow.profile().from() && blow.age() <= blow.profile().to() ? blow.profile().reach() : 0;
        }
        if (fighter != null && fighter.action() instanceof TechniqueAction technique) {
            return technique.age() >= technique.first() ? technique.reach() : 0;
        }
        return one.swinging && one.swingTime <= 1 ? HAND : 0;
    }

    private static boolean reaches(LivingEntity one, Zone.Thread thread, double reach) {
        if (thread.away(one.position()) > reach) {
            return false;
        }
        Vec3 line = thread.to().subtract(thread.from()).multiply(1, 0, 1);
        Vec3 off = one.position().subtract(thread.from()).multiply(1, 0, 1);
        double along = Math.clamp(off.dot(line) / Math.max(1e-6, line.lengthSqr()), 0, 1);
        Vec3 way = line.scale(along).subtract(off);
        return way.length() < AGAINST || way.normalize().dot(Vec3.directionFromRotation(0, one.getYRot())) > AHEAD;
    }
}
