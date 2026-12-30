package net.ctd.ctdmod.combat.foe;

import java.util.List;
import java.util.Optional;

import org.jetbrains.annotations.Nullable;

import net.ctd.ctdmod.combat.Fighter;
import net.ctd.ctdmod.skill.Skill;
import net.ctd.ctdmod.skill.art.ArtAction;
import net.ctd.ctdmod.skill.art.ArtShape;
import net.ctd.ctdmod.skill.art.QiArt;
import net.ctd.ctdmod.skill.art.shape.CrossingShape;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Mob;

/** When a creature that duels casts an art of Qi, and which one. */
public final class ArtMind {
    /** Nearer than this, in blocks, its weapon is enough. */
    private static final double NEAR = 3.5;
    /** Share of the range of an art it waits to be within: its opponent moves too. */
    private static final double WITHIN = 0.8;
    /** How soon the first one may come, as a share of the rest between two. */
    private static final float FIRST = 0.35f;

    private final Mob body;
    private final Teachings arts;
    private int rest = -1;
    /** Never the same one twice in a row, if they know another. */
    @Nullable
    private Skill last;

    public ArtMind(Mob body, Teachings arts) {
        this.body = body;
        this.arts = arts;
    }

    /** Nobody to fight any more. */
    public void calm() {
        rest = -1;
    }

    public void tick(DuelSkill skill) {
        rest = rest < 0 ? Mth.ceil(arts.rest(skill) * FIRST) : Math.max(0, rest - 1);
    }

    private void begin(Fighter fighter, Skill chosen, DuelSkill skill) {
        fighter.begin(new ArtAction(chosen.gesture(), (QiArt) chosen.effect()));
        last = chosen;
        rest = arts.rest(skill);
    }

    /** Goes through someone who runs away, if it knows how to and they are near enough. Tells whether it did. */
    boolean cross(Fighter fighter, LivingEntity target, DuelSkill skill) {
        Optional<Skill> crossing = arts.arts().stream().filter(one -> one.effect() instanceof QiArt art && art.shape() instanceof CrossingShape shape && body.distanceTo(target) <= shape.range()).findFirst();
        if (crossing.isEmpty() || !body.onGround() || !body.getSensing().hasLineOfSight(target)) {
            return false;
        }
        begin(fighter, crossing.get(), skill);
        return true;
    }

    private static boolean suits(ArtShape shape, double distance) {
        return distance <= shape.range() * WITHIN && (distance >= NEAR || shape.isForNear());
    }

    /** Begins one if it is time to. Tells whether it did. */
    public boolean cast(Fighter fighter, LivingEntity target, DuelSkill skill) {
        if (rest != 0) {
            return false;
        }
        double distance = body.distanceTo(target);
        List<Skill> known = arts.arts().stream().filter(one -> one.effect() instanceof QiArt art && suits(art.shape(), distance)).toList();
        if (known.isEmpty() || !body.onGround() || !body.getSensing().hasLineOfSight(target)) {
            return false;
        }
        List<Skill> others = known.stream().filter(one -> one != last).toList();
        begin(fighter, (others.isEmpty() ? known : others).get(body.getRandom().nextInt(Math.max(1, others.size()))), skill);
        return true;
    }
}
