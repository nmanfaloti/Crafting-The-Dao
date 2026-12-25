package net.ctd.ctdmod.combat.foe;

import net.ctd.ctdmod.combat.Clash;
import net.ctd.ctdmod.combat.action.ClashAction;
import net.ctd.ctdmod.combat.action.TossedAction;
import org.jetbrains.annotations.Nullable;

import net.ctd.ctdmod.combat.CombatInput;
import net.ctd.ctdmod.combat.Fighter;
import net.ctd.ctdmod.combat.Signal;
import net.ctd.ctdmod.combat.action.CombatAction;
import net.ctd.ctdmod.combat.action.DodgeAction;
import net.ctd.ctdmod.combat.action.GuardAction;
import net.ctd.ctdmod.combat.action.StrikeAction;
import net.ctd.ctdmod.combat.action.TechniqueAction;
import net.ctd.ctdmod.combat.style.CombatStyle;
import net.ctd.ctdmod.combat.style.StrikeProfile;
import net.ctd.ctdmod.combat.style.TechniqueProfile;
import net.minecraft.util.Mth;
import net.minecraft.util.RandomSource;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.phys.Vec3;

/** What a creature that duels decides: when to come and when to keep away, what to strike with, and how to meet a blow. It only does what a player could. */
final class DuelMind {
    /** How far it stays between two attacks, from the reach of its weapon, in blocks. */
    private static final double AWAY = 1.6;
    private static final double SLACK = 0.7;
    /** It strikes from this much nearer than its reach. */
    private static final double INSIDE = 0.6;
    private static final double RUN = 1.15;
    /** Ticks between two looks for a way. */
    private static final int PATH = 5;
    private static final float CIRCLE = 0.45f;
    /** Ticks before it circles the other way, at least, and more by chance. */
    private static final int TURN = 30;
    private static final int TURN_MORE = 50;
    /** How fast it turns to its opponent, in degrees per tick; hardly once a blow is started, so that it can be avoided. */
    private static final float FOLLOWS = 25;
    private static final float COMMITTED = 3;
    /** Ticks a blow is held for, when it is announced, by its signal, and when it is not. */
    private static final int RED = 9;
    private static final int GOLD = 13;
    private static final int PLAIN = 2;
    private static final int COUNTER = 5;
    /** Ticks before the blow falls at which it raises its weapon to deflect; earlier, it only guards. */
    private static final int LATE = 2;
    private static final int EARLY = 6;
    private static final int GUARDS_FOR = 9;
    /** A blow this near its reach is a threat, in blocks. */
    private static final double THREAT = 1;
    /** Farther than this, in blocks, it follows without waiting. */
    private static final double FAR = 7;

    private enum Answer { NONE, DEFLECT, GUARD, DODGE }

    private final Mob body;
    private final Fighter fighter;
    private int rest;
    private int blows;
    private int next;
    private int side = 1;
    private int turn;
    private int guard;
    /** The action of the opponent it has made up its mind about. */
    @Nullable
    private CombatAction seen;
    /** The guard whose deflection it has already answered, or chosen not to. */
    @Nullable
    private CombatAction answered;
    private Answer answer = Answer.NONE;

    DuelMind(Mob body) {
        this.body = body;
        this.fighter = Fighter.of(body);
    }

    /** Nobody to fight any more. */
    void calm() {
        blows = 0;
        seen = null;
        if (fighter.holdsGuard()) {
            fighter.press(CombatInput.UNGUARD);
        }
    }

    void tick(LivingEntity target, DuelSkill skill) {
        rest--;
        CombatStyle rules = fighter.rules();
        if (rules == null || !fighter.isFree() || fighter.isBroken()) {
            body.getNavigation().stop();
            return;
        }
        if (fighter.action() instanceof TossedAction || fighter.action() instanceof ClashAction) {
            body.getNavigation().stop();
            if (fighter.action() instanceof ClashAction clash && clash.age() % Clash.BEAT == 0 && Clash.isOnBeat(clash.age()) && body.getRandom().nextFloat() < skill.rhythm) {
                fighter.press(CombatInput.STRIKE);
            }
            return;
        }
        turnTo(target, fighter.action() instanceof StrikeAction strike && strike.age() >= strike.profile().from() - 1 || fighter.action() instanceof TechniqueAction ? COMMITTED : FOLLOWS);
        riposte(target, skill, rules);
        defend(target, skill);
        if (fighter.action() == null || fighter.action().yields(CombatInput.STRIKE) && !(fighter.action() instanceof GuardAction)) {
            attack(target, skill, rules);
        }
        if (fighter.action() == null || fighter.action() instanceof GuardAction) {
            move(target, rules, isOpen(target));
        } else {
            body.getNavigation().stop();
        }
    }

    private void turnTo(LivingEntity target, float speed) {
        Vec3 way = target.position().subtract(body.position());
        float yaw = (float) (Mth.atan2(way.z, way.x) * Mth.RAD_TO_DEG) - 90;
        body.setYRot(Mth.approachDegrees(body.getYRot(), yaw, speed));
        body.setYHeadRot(body.getYRot());
        body.setYBodyRot(body.getYRot());
        body.getLookControl().setLookAt(target);
    }

    private static boolean isOpen(LivingEntity target) {
        Fighter other = Fighter.of(target);
        return other != null && other.isOpen();
    }

    // ------------------------------------------------------------------ moving

    /** @param open whether it is time to finish them */
    private void move(LivingEntity target, CombatStyle rules, boolean open) {
        double distance = body.distanceTo(target);
        double reach = rules.strikes().getFirst().reach();
        if (rest <= 0 && guard <= 0 || open || distance > FAR) {
            if (body.getNavigation().isDone() || body.tickCount % PATH == 0) {
                body.getNavigation().moveTo(target, RUN);
            }
            return;
        }
        body.getNavigation().stop();
        if (--turn <= 0) {
            side = body.getRandom().nextBoolean() ? 1 : -1;
            turn = TURN + body.getRandom().nextInt(TURN_MORE);
        }
        double off = distance - reach - AWAY;
        body.getMoveControl().strafe(off > SLACK ? CIRCLE : off < -SLACK ? -CIRCLE : 0, side * CIRCLE);
    }

    // ------------------------------------------------------------------ attacking

    private void attack(LivingEntity target, DuelSkill skill, CombatStyle rules) {
        double distance = body.distanceTo(target);
        if (isOpen(target) && distance < rules.execution().reach()) {
            fighter.press(CombatInput.STRIKE);
            return;
        }
        boolean follows = blows > 0 && fighter.action() instanceof StrikeAction;
        if (!follows && rest > 0) {
            return;
        }
        if (!follows && (distance >= reach(rules, 0) - INSIDE || !body.getSensing().hasLineOfSight(target))) {
            return;                                                                 // it still has to come nearer
        }
        RandomSource random = body.getRandom();
        if (follows) {
            blows--;
            if (distance < reach(rules, next) + THREAT) {
                strike(rules.strikes().get(next++ % rules.strikes().size()), Signal.NONE, 0);
            }
        } else {
            Signal signal = skill.signal(random);
            TechniqueProfile technique = rules.technique().orElse(null);
            if (signal == Signal.GOLD && technique != null && fighter.tired(technique) <= 0 && random.nextBoolean()) {
                fighter.beginTechnique(technique, GOLD);
            } else if (signal == Signal.GOLD) {
                blows = random.nextFloat() < skill.presses ? skill.combo(random) - 1 : 0;
                next = 0;
                strike(rules.heavy(), signal, GOLD);
            } else {
                combo(skill, rules, signal, signal == Signal.RED ? RED : PLAIN);
            }
        }
        rest = skill.rest + random.nextInt(skill.rest);
    }

    private void combo(DuelSkill skill, CombatStyle rules, Signal signal, int wait) {
        blows = skill.combo(body.getRandom()) - 1;
        next = 1;
        strike(rules.strikes().getFirst(), signal, wait);
    }

    /** A blow has just been turned away: whoever gave it is open to another. */
    private void riposte(LivingEntity target, DuelSkill skill, CombatStyle rules) {
        if (!(fighter.action() instanceof GuardAction raised) || raised.deflected() == 0 || raised == answered) {
            return;
        }
        answered = raised;
        if (body.getRandom().nextFloat() < skill.ripostes) {
            guard = 0;
            rest = 0;
            fighter.press(CombatInput.UNGUARD);
            if (body.distanceTo(target) < reach(rules, 0)) {
                blows = skill.combo(body.getRandom()) - 1;
                next = 0;
                // announced: whoever was just deflected could not see it come otherwise
                strike(rules.counter().orElse(rules.strikes().getFirst()), Signal.RED, COUNTER);
                rest = skill.rest;
            }
        }
    }

    private static double reach(CombatStyle rules, int blow) {
        return rules.strikes().get(blow % rules.strikes().size()).reach();
    }

    private void strike(StrikeProfile blow, Signal signal, int wait) {
        fighter.begin(new StrikeAction(blow, signal, (who, held) -> held < wait, 1, 0));
    }

    // ------------------------------------------------------------------ defending

    private void defend(LivingEntity target, DuelSkill skill) {
        if (guard > 0 && --guard == 0) {
            fighter.press(CombatInput.UNGUARD);
        }
        Fighter other = Fighter.of(target);
        CombatAction action = other == null ? null : other.action();
        int left = action == null ? 0 : comes(action);
        if (left <= 0 || body.distanceTo(target) > reach(action) + THREAT) {
            return;
        }
        if (action != seen) {
            seen = action;
            boolean presses = blows > 0 && fighter.action() instanceof StrikeAction && body.getRandom().nextFloat() < skill.presses;
            answer = presses ? Answer.NONE : decide(action, skill);
        }
        switch (answer) {
            case DEFLECT -> raise(left <= LATE);
            case GUARD -> raise(left <= EARLY);
            case DODGE -> {
                if (left <= LATE && !(fighter.action() instanceof DodgeAction)) {
                    RandomSource random = body.getRandom();
                    fighter.press(random.nextInt(3) == 0 ? CombatInput.DODGE_BACK : random.nextBoolean() ? CombatInput.DODGE_LEFT : CombatInput.DODGE_RIGHT);
                    answer = Answer.NONE;
                    rest = random.nextFloat() < skill.ripostes ? 0 : rest;
                }
            }
            default -> {
            }
        }
    }

    /** Ticks before this one touches, or 0 if it does not, or no longer. */
    private static int comes(CombatAction action) {
        return action instanceof StrikeAction strike ? strike.profile().from() - strike.age()
                : action instanceof TechniqueAction technique ? technique.first() - technique.age() : 0;
    }

    private static double reach(CombatAction action) {
        return action instanceof StrikeAction strike ? strike.profile().reach() : ((TechniqueAction) action).reach();
    }

    private Answer decide(CombatAction action, DuelSkill skill) {
        float draw = body.getRandom().nextFloat();
        if (action instanceof TechniqueAction) {                                    // nothing else saves from it
            return draw < skill.dodges + skill.deflects ? Answer.DODGE : Answer.NONE;
        }
        return draw < skill.deflects ? Answer.DEFLECT : draw < skill.deflects + skill.guards ? Answer.GUARD
                : draw < skill.deflects + skill.guards + skill.dodges ? Answer.DODGE : Answer.NONE;
    }

    private void raise(boolean now) {
        if (now && fighter.press(CombatInput.GUARD)) {
            guard = GUARDS_FOR;
            answer = Answer.NONE;
        }
    }
}
