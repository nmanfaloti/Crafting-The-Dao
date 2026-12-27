package net.ctd.ctdmod.combat.foe;

import net.ctd.ctdmod.combat.action.LeapAction;
import net.ctd.ctdmod.combat.action.FeintAction;
import net.ctd.ctdmod.combat.action.RouseAction;
import net.ctd.ctdmod.combat.Clash;
import net.ctd.ctdmod.combat.action.ClashAction;
import net.ctd.ctdmod.combat.action.TossedAction;
import java.util.List;
import java.util.function.Supplier;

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
import net.ctd.ctdmod.skill.Skill;
import net.ctd.ctdmod.skill.art.ArtAction;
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
    /** How much farther those stay whose turn it is not, in blocks. */
    private static final double ASIDE = 1.8;

    private enum Answer { NONE, DEFLECT, GUARD, DODGE }

    private final Mob body;
    private final Fighter fighter;
    private final ArtMind arts;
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
    /** Whether an attack is under way, and whether it has only started with a blow that did not come. */
    private boolean attacking;
    private boolean feinted;
    /** The blow in the void it has already seen. */
    @Nullable
    private CombatAction wasted;

    /** @param arts of Qi that it knows */
    DuelMind(Mob body, Supplier<List<Skill>> arts) {
        this.body = body;
        this.arts = new ArtMind(body, arts);
        this.fighter = Fighter.of(body);
    }

    /** Nobody to fight any more. */
    void calm() {
        arts.calm();
        blows = 0;
        seen = null;
        attacking = false;
        feinted = false;
        if (fighter.holdsGuard()) {
            fighter.press(CombatInput.UNGUARD);
        }
    }

    void tick(LivingEntity target, DuelTraits traits) {
        rest--;
        arts.tick(traits.skill());
        CombatStyle rules = fighter.rules();
        if (rules == null || !fighter.isFree() || fighter.isBroken()) {
            body.getNavigation().stop();
            return;
        }
        if (fighter.action() instanceof TossedAction || fighter.action() instanceof ClashAction || fighter.action() instanceof RouseAction) {
            body.getNavigation().stop();
            if (fighter.action() instanceof ClashAction clash && clash.age() % Clash.BEAT == 0 && Clash.isOnBeat(clash.age()) && body.getRandom().nextFloat() < traits.skill().rhythm) {
                fighter.press(CombatInput.STRIKE);
            }
            return;
        }
        DuelTurns turns = DuelTurns.of(target);
        if (attacking && !feinted && !isAttack(fighter.action())) {
            attacking = false;
            turns.pass(body);
        }
        boolean mine = turns.ask(body, target, rest <= 0);
        turnTo(target, fighter.action() instanceof StrikeAction strike && strike.age() >= strike.profile().from() - 1 || fighter.action() instanceof TechniqueAction || fighter.action() instanceof ArtAction art && art.isCommitted() ? COMMITTED : FOLLOWS);
        riposte(target, traits, rules);
        defend(target, traits);
        await(target, traits, mine);
        if (fighter.action() == null || fighter.action().yields(CombatInput.STRIKE) && !(fighter.action() instanceof GuardAction)) {
            if (!mine || fighter.action() != null || !arts.cast(fighter, target, traits.skill())) {
                attack(target, traits, rules, mine);
            }
            if (isAttack(fighter.action())) {
                attacking = true;
                turns.attack(body);
            }
        }
        if (fighter.action() == null || fighter.action() instanceof GuardAction) {
            move(target, rules, isOpen(target), mine);
        } else {
            body.getNavigation().stop();
        }
    }

    private static boolean isAttack(@Nullable CombatAction action) {
        return action instanceof StrikeAction || action instanceof TechniqueAction || action instanceof LeapAction || action instanceof FeintAction || action instanceof ArtAction;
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

    /** @param open whether it is time to finish them @param mine whether it is their turn to attack */
    private void move(LivingEntity target, CombatStyle rules, boolean open, boolean mine) {
        double distance = body.distanceTo(target);
        double reach = rules.strikes().getFirst().reach();
        if (mine && guard <= 0 || open || distance > FAR) {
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
        int spread = DuelTurns.of(target).spread(body, target);
        side = spread == 0 ? side : spread;
        double off = distance - reach - AWAY - (rest <= 0 ? ASIDE : 0);
        body.getMoveControl().strafe(off > SLACK ? CIRCLE : off < -SLACK ? -CIRCLE : 0, side * CIRCLE);
    }

    // ------------------------------------------------------------------ attacking

    private void attack(LivingEntity target, DuelTraits traits, CombatStyle rules, boolean mine) {
        double distance = body.distanceTo(target);
        if (isOpen(target) && distance < rules.execution().reach()) {
            fighter.press(CombatInput.STRIKE);
            return;
        }
        boolean follows = blows > 0 && fighter.action() instanceof StrikeAction;
        if (!follows && (rest > 0 || !mine)) {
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
        } else if (feinted) {
            feinted = false;
            combo(traits, rules, Signal.NONE, PLAIN);
        } else if (random.nextFloat() < traits.temperament().feints) {
            feinted = true;
            fighter.begin(new FeintAction(rules.heavy()));
            return;                                                                 // the real one comes right after
        } else {
            Signal signal = traits.signal(random);
            TechniqueProfile technique = technique(traits, rules);
            if (signal == Signal.GOLD && technique != null && fighter.tired(technique) <= 0 && random.nextBoolean()) {
                fighter.beginTechnique(technique, GOLD);
            } else if (signal == Signal.GOLD) {
                blows = random.nextFloat() < traits.presses() ? traits.combo(random) - 1 : 0;
                next = 0;
                strike(rules.heavy(), signal, GOLD);
            } else {
                combo(traits, rules, signal, signal == Signal.RED ? RED : PLAIN);
            }
        }
        rest = traits.rest() + random.nextInt(traits.rest());
    }

    /** Someone roused keeps nothing for later. */
    @Nullable
    private TechniqueProfile technique(DuelTraits traits, CombatStyle rules) {
        return rules.secret().filter(secret -> traits.roused() && fighter.tired(secret) <= 0).or(rules::technique).orElse(null);
    }

    private void combo(DuelTraits traits, CombatStyle rules, Signal signal, int wait) {
        blows = traits.combo(body.getRandom()) - 1;
        next = 1;
        strike(rules.strikes().getFirst(), signal, wait);
    }

    /** A blow has just been turned away: whoever gave it is open to another. */
    private void riposte(LivingEntity target, DuelTraits traits, CombatStyle rules) {
        if (!(fighter.action() instanceof GuardAction raised) || raised.deflected() == 0 || raised == answered) {
            return;
        }
        answered = raised;
        if (body.getRandom().nextFloat() < traits.ripostes()) {
            guard = 0;
            rest = 0;
            fighter.press(CombatInput.UNGUARD);
            if (body.distanceTo(target) < reach(rules, 0)) {
                blows = traits.combo(body.getRandom()) - 1;
                next = 0;
                // announced: whoever was just deflected could not see it come otherwise
                strike(rules.counter().orElse(rules.strikes().getFirst()), Signal.RED, COUNTER);
                rest = traits.rest();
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

    /** The patient ones rest behind their weapon. */
    private void await(LivingEntity target, DuelTraits traits, boolean mine) {
        if (traits.temperament().waits && !mine && blows <= 0 && !isOpen(target) && body.distanceTo(target) < FAR && (fighter.action() == null || fighter.action() instanceof GuardAction)
                && (fighter.holdsGuard() || fighter.press(CombatInput.GUARD))) {
            guard = Math.max(guard, 2);
        }
    }

    /** Whoever strikes the void leaves themself open for a while. */
    private void punish(CombatAction action, double distance, DuelTraits traits) {
        if (action instanceof StrikeAction strike && strike != wasted && strike.age() > strike.profile().to() && !strike.hasTouched() && distance < strike.profile().reach() + AWAY) {
            wasted = strike;
            if (body.getRandom().nextFloat() < traits.temperament().punishes) {
                rest = 0;
            }
        }
    }

    private void defend(LivingEntity target, DuelTraits traits) {
        if (guard > 0 && --guard == 0) {
            fighter.press(CombatInput.UNGUARD);
        }
        Fighter other = Fighter.of(target);
        CombatAction action = other == null ? null : other.action();
        punish(action, body.distanceTo(target), traits);
        int left = action == null ? 0 : comes(action);
        if (left <= 0 || body.distanceTo(target) > reach(action) + THREAT) {
            return;
        }
        if (action != seen) {
            seen = action;
            boolean presses = blows > 0 && fighter.action() instanceof StrikeAction && body.getRandom().nextFloat() < traits.presses();
            answer = presses ? Answer.NONE : decide(action, traits);
        }
        switch (answer) {
            case DEFLECT -> raise(left <= LATE);
            case GUARD -> raise(left <= EARLY);
            case DODGE -> {
                if (left <= LATE && !(fighter.action() instanceof DodgeAction)) {
                    RandomSource random = body.getRandom();
                    fighter.press(random.nextInt(3) == 0 ? CombatInput.DODGE_BACK : random.nextBoolean() ? CombatInput.DODGE_LEFT : CombatInput.DODGE_RIGHT);
                    answer = Answer.NONE;
                    rest = random.nextFloat() < traits.ripostes() ? 0 : rest;
                }
            }
            default -> {
            }
        }
    }

    /** Ticks before this one touches, or 0 if it does not, or no longer. */
    private static int comes(CombatAction action) {
        return action instanceof StrikeAction strike ? strike.profile().from() - strike.age()
                : action instanceof TechniqueAction technique ? technique.first() - technique.age()
                : action instanceof LeapAction leap ? leap.first() - leap.age() : 0;
    }

    private static double reach(CombatAction action) {
        return action instanceof StrikeAction strike ? strike.profile().reach() : action instanceof LeapAction leap ? leap.reach() : ((TechniqueAction) action).reach();
    }

    private Answer decide(CombatAction action, DuelTraits traits) {
        float draw = body.getRandom().nextFloat();
        if (action instanceof TechniqueAction || action instanceof LeapAction) {                                    // nothing else saves from it
            return draw < traits.dodges() + traits.deflects() ? Answer.DODGE : Answer.NONE;
        }
        return draw < traits.deflects() ? Answer.DEFLECT : draw < traits.deflects() + traits.guards() ? Answer.GUARD
                : draw < traits.deflects() + traits.guards() + traits.dodges() ? Answer.DODGE : Answer.NONE;
    }

    private void raise(boolean now) {
        if (now && fighter.press(CombatInput.GUARD)) {
            guard = GUARDS_FOR;
            answer = Answer.NONE;
        }
    }
}
