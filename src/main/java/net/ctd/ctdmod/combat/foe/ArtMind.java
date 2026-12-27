package net.ctd.ctdmod.combat.foe;

import java.util.List;
import java.util.function.Supplier;

import net.ctd.ctdmod.combat.Fighter;
import net.ctd.ctdmod.skill.Skill;
import net.ctd.ctdmod.skill.art.ArtAction;
import net.ctd.ctdmod.skill.art.QiArt;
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
    private final Supplier<List<Skill>> arts;
    private int rest = -1;

    public ArtMind(Mob body, Supplier<List<Skill>> arts) {
        this.body = body;
        this.arts = arts;
    }

    /** Nobody to fight any more. */
    public void calm() {
        rest = -1;
    }

    public void tick(DuelSkill skill) {
        rest = rest < 0 ? Mth.ceil(skill.artRest * FIRST) : Math.max(0, rest - 1);
    }

    /** Begins one if it is time to. Tells whether it did. */
    public boolean cast(Fighter fighter, LivingEntity target, DuelSkill skill) {
        if (rest != 0) {
            return false;
        }
        double distance = body.distanceTo(target);
        List<Skill> known = distance < NEAR ? List.of() : arts.get().stream().filter(one -> one.effect() instanceof QiArt art && distance <= art.shape().range() * WITHIN).toList();
        if (known.isEmpty() || !body.onGround() || !body.getSensing().hasLineOfSight(target)) {
            return false;
        }
        Skill chosen = known.get(body.getRandom().nextInt(known.size()));
        fighter.begin(new ArtAction(chosen.gesture(), (QiArt) chosen.effect()));
        rest = skill.artRest;
        return true;
    }
}
