package net.ctd.ctdmod.combat.action;

import java.util.Collection;
import java.util.HashSet;
import java.util.Set;

import net.ctd.ctdmod.combat.Blows;
import net.ctd.ctdmod.combat.CombatCue;
import net.ctd.ctdmod.combat.CombatInput;
import net.ctd.ctdmod.combat.CombatQi;
import net.ctd.ctdmod.combat.Fighter;
import net.ctd.ctdmod.combat.Opening;
import net.ctd.ctdmod.combat.Signal;
import net.ctd.ctdmod.combat.style.StrikeProfile;
import net.minecraft.world.entity.Entity;

/** A blow, light or heavy. Once started it goes to its end: only what follows it can be cut. */
public final class StrikeAction extends CombatAction {
    private static final float PACE = 0.5f;
    /** The server hears of a click a little sooner or later than its own clock tells. */
    private static final int LENIENT = 3;
    /** Ticks a light blow waits, gathered, while the button is still down: it may become a heavy one. More than the button takes to tell, late messages included. */
    private static final int UNDECIDED = 5;

    /** What a blow given after a perfect dodge takes more from a posture. */
    private static final float FLOW = 0.5f;

    /** Whether a gathered blow still waits. */
    public interface Hold {
        Hold NONE = (fighter, held) -> false;

        boolean goesOn(Fighter fighter, int held);
    }

    private final StrikeProfile profile;
    private final Signal signal;
    private final Hold hold;
    private final float chargeBonus;
    private final int fullCharge;
    private final float chargeQi;
    private final Set<Entity> struck = new HashSet<>();
    private int held;
    /** How much of the gathering counts, 0 to 1: as much as there was Qi for it. */
    private float charge;
    /** The share of its strength it has, if it has to be gathered. */
    private float share = 1;
    private boolean released;
    private boolean flows;
    private boolean tremor;
    private boolean shot;
    private float postures = 1;
    private float forces = 1;
    /** Whose guard it met. */
    private final Set<Entity> met = new HashSet<>();

    public StrikeAction(StrikeProfile profile, Signal signal, Hold hold, int fullCharge, float chargeBonus) {
        this(profile, signal, hold, fullCharge, chargeBonus, 0);
    }

    /** @param chargeQi what it costs to gather it whole, as a share of all the Qi of who strikes */
    public StrikeAction(StrikeProfile profile, Signal signal, Hold hold, int fullCharge, float chargeBonus, float chargeQi) {
        this.profile = profile;
        this.signal = signal;
        this.hold = hold;
        this.fullCharge = fullCharge;
        this.chargeBonus = chargeBonus;
        this.chargeQi = chargeQi;
        this.released = hold == Hold.NONE;
    }

    public static StrikeAction light(StrikeProfile profile) {
        return new StrikeAction(profile, Signal.NONE, (fighter, held) -> fighter.holdsAttack() && held < UNDECIDED, 1, 0);
    }

    /** One that nothing gathers. */
    public static StrikeAction sudden(StrikeProfile profile) {
        return sudden(profile, Signal.NONE);
    }

    public static StrikeAction sudden(StrikeProfile profile, Signal signal) {
        return new StrikeAction(profile, signal, Hold.NONE, 1, 0);
    }

    public StrikeProfile profile() {
        return profile;
    }

    public Signal signal() {
        return signal;
    }

    /** What it sets loose and touches from afar: the same blow, so many times what it takes from a posture and how much it hurts. */
    public StrikeAction flying(float posture, float force) {
        StrikeAction flying = new StrikeAction(profile, signal, Hold.NONE, fullCharge, chargeBonus);
        flying.charge = charge;
        flying.share = share;
        flying.flows = flows;
        flying.shot = true;
        flying.postures = posture;
        flying.forces = force;
        return flying;
    }

    /** Whether it touches from afar: a weapon that turns it does not shake who gave it. */
    public boolean isShot() {
        return shot;
    }

    /** How long it was gathered, 0 to 1. */
    public float charge() {
        return charge;
    }

    /** How many times the damage of the weapon it does. */
    public float force() {
        return share * profile.force() * forces;
    }

    /** Someone was in the way of what it set loose. */
    public void touch(Entity target) {
        struck.add(target);
    }

    /** What it takes from a posture: the longer it was gathered, the more. */
    public float posture() {
        return share * postures * profile.posture() * (1 + chargeBonus * charge) * (flows ? 1 + FLOW : 1);
    }

    /** Ticks it has waited so far, gathered. */
    public int held() {
        return held;
    }

    /** Someone stopped it on their weapon. */
    public void meet(Entity guard) {
        met.add(guard);
    }

    /** Those it has touched so far. */
    public Set<Entity> touched() {
        return struck;
    }

    /** It has already touched these: what it sets loose is for them. */
    StrikeAction touching(Collection<? extends Entity> others) {
        struck.addAll(others);
        return this;
    }

    /** It comes through the ground. */
    public StrikeAction asTremor() {
        tremor = true;
        return this;
    }

    public boolean isTremor() {
        return tremor;
    }

    /** Whether anyone was in its way, even if it did not go in. */
    public boolean hasTouched() {
        return !struck.isEmpty();
    }

    public boolean hasMet(Entity target) {
        return met.contains(target);
    }

    @Override
    public void begin(Fighter fighter) {
        flows = fighter.openings().take(Opening.FLOW);
        fighter.show(new CombatCue(fighter.style(), profile.movement(), CombatCue.STANCE, !released, signal), false);
        if (profile.lift() >= 0) {
            fighter.hover();
        }
    }

    @Override
    public void tick(Fighter fighter) {
        if (!released && age + 1 >= profile.from()) {
            if (hold.goesOn(fighter, held)) {
                held++;
                return;
            }
            released = true;
            share = profile.gather().map(gather -> gather.share(held)).orElse(1f);
            charge = Math.min(1, (float) held / fullCharge);
            charge *= CombatQi.spend(fighter.body(), chargeQi * charge);
            fighter.show(CombatCue.release(fighter.style()), false);
        }
        super.tick(fighter);
        if (age == 1 && profile.draw() != 0) {
            fighter.stepAhead(profile.draw());
        }
        if (age == profile.from()) {
            fighter.stepAhead(profile.step());
            if (profile.lift() < 0) {
                fighter.plunge();
            }
        }
        profile.carry(fighter, age);
        profile.release(fighter, this, age);
        if (profile.sweeps() && age >= profile.from() && age <= profile.to() && !fighter.body().level().isClientSide) {
            float into = age - profile.from();
            Blows.sweep(fighter, this, profile.sweepAt(into), profile.sweepAt(into + 1), struck);
        }
    }

    @Override
    public boolean isOver(Fighter fighter) {
        return age >= profile.length();
    }

    @Override
    public boolean yields(CombatInput wanted) {
        return switch (wanted) {
            case STRIKE -> age >= profile.next();
            // still gathering, a light blow becomes a heavy one
            case HEAVY -> age >= profile.next() || chargeBonus == 0 && profile.gather().isEmpty() && age < profile.from();
            default -> age > profile.to();
        };
    }

    /** Clicks before the blow falls are the same click, by a nervous finger. */
    @Override
    public boolean remembers(CombatInput wanted, boolean server) {
        return wanted != CombatInput.STRIKE || age + (server ? LENIENT : 0) >= profile.from();
    }

    @Override
    public float pace() {
        return PACE;
    }
}
