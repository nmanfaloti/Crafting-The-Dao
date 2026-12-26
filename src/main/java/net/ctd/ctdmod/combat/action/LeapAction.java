package net.ctd.ctdmod.combat.action;

import java.util.HashSet;
import java.util.Set;

import javax.annotation.Nullable;

import net.ctd.ctdmod.combat.Blows;
import net.ctd.ctdmod.combat.CombatCue;
import net.ctd.ctdmod.combat.CombatInput;
import net.ctd.ctdmod.combat.Fighter;
import net.ctd.ctdmod.combat.Signal;
import net.ctd.ctdmod.combat.style.LeapProfile;
import net.ctd.ctdmod.combat.style.TechniqueProfile;
import net.ctd.ctdmod.combat.style.Tremor;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.level.ClipContext;
import net.minecraft.world.phys.Vec3;

/** Leaves the ground for the sky, out of reach, and comes back on whoever is there: the ground breaks under them. */
public final class LeapAction extends CombatAction {
    /** How far from whom they fall on they land, in blocks. */
    private static final double BESIDE = 1.6;
    /** Blocks per tick, aside. */
    private static final double FASTEST = 1.6;
    /** Ticks the ground may be late: a player is seen a little after where they are. */
    private static final int LATEST = 12;
    /** How far below the ground is looked for, in blocks. */
    private static final double DEEP = 64;

    private final TechniqueProfile profile;
    private final LeapProfile leap;
    private final Set<Entity> struck = new HashSet<>();
    private int wait;
    private int late;
    private double from;
    private double fall;
    @Nullable
    private LivingEntity target;
    private Vec3 to = Vec3.ZERO;

    /** @param wait ticks it is held for, gathered and announced */
    public LeapAction(TechniqueProfile profile, LeapProfile leap, int wait) {
        this.profile = profile;
        this.leap = leap;
        this.wait = wait;
    }

    /** When it touches, in ticks. */
    public int first() {
        return profile.blow().from();
    }

    /** How far from its target it is dangerous, in blocks. */
    public float reach() {
        return leap.reach();
    }

    @Override
    public void begin(Fighter fighter) {
        fighter.show(new CombatCue(fighter.style(), profile.blow().movement(), CombatCue.STANCE, wait > 0, wait > 0 ? Signal.GOLD : Signal.NONE), false);
    }

    @Override
    public void tick(Fighter fighter) {
        LivingEntity body = fighter.body();
        if (wait > 0 && age + 1 >= leap.from()) {
            if (--wait == 0) {
                fighter.show(CombatCue.release(fighter.style()), false);
            }
            return;
        }
        body.resetFallDistance();
        int lands = profile.blow().from();
        boolean decides = !body.level().isClientSide;
        if (decides && age + 1 == lands && !body.onGround() && late++ < LATEST) {
            return;
        }
        super.tick(fighter);
        if (age == leap.from()) {
            from = body.getY();
            target = leap.ahead() < 0 ? null : fighter.sighted(leap.reach());
            to = body.position().add(fighter.ahead().scale(leap.ahead()));
        }
        if (age >= leap.from() && age < lands) {
            fighter.fly(aside(body).add(0, age < leap.dive() ? rise(body) : dive(body, lands), 0));
        } else if (age == lands) {
            fighter.fly(Vec3.ZERO);
        }
        profile.blow().release(fighter, StrikeAction.sudden(profile.blow(), Signal.GOLD), age);
        for (Tremor tremor : profile.tremors()) {
            if (age == tremor.at() && decides) {
                Blows.shake(fighter, StrikeAction.sudden(profile.blow().with(tremor.posture(), tremor.force()), Signal.GOLD), tremor, struck);
            }
        }
    }

    /** Over whoever they fall on, wherever that one goes until the fall. */
    private Vec3 aside(LivingEntity body) {
        int left = leap.dive() - age;
        if (left <= 0) {
            return Vec3.ZERO;
        }
        if (target != null && target.isAlive()) {
            Vec3 way = target.position().subtract(body.position()).multiply(1, 0, 1);
            to = target.position().subtract(way.normalize().scale(Math.min(way.length(), BESIDE)));
        }
        Vec3 step = to.subtract(body.position()).multiply(1, 0, 1).scale(1.0 / left);
        return step.length() > FASTEST ? step.normalize().scale(FASTEST) : step;
    }

    /** Fast at first, then still. */
    private double rise(LivingEntity body) {
        double left = Math.max(0, 1 - (age + 1.0 - leap.from()) / (leap.top() - leap.from()));
        return Math.max(0, from + leap.height() * (1 - left * left) - body.getY());
    }

    private double dive(LivingEntity body, int lands) {
        if (age == leap.dive()) {
            Vec3 feet = body.position();
            double ground = body.level().clip(new ClipContext(feet, feet.subtract(0, DEEP, 0), ClipContext.Block.COLLIDER, ClipContext.Fluid.NONE, body)).getLocation().y;
            fall = (ground - feet.y) / (lands - leap.dive());
        }
        return fall;
    }

    @Override
    public boolean isUntouched() {
        return age >= leap.from() && age < profile.blow().from();
    }

    @Override
    public boolean isOver(Fighter fighter) {
        return age >= profile.blow().length();
    }

    @Override
    public boolean yields(CombatInput wanted) {
        return age >= profile.blow().next();
    }

    @Override
    public boolean remembers(CombatInput wanted, boolean server) {
        return age > profile.blow().to();
    }

    @Override
    public float pace() {
        return 0;
    }
}
