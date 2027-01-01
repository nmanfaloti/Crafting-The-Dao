package net.ctd.ctdmod.combat.foe.boss;

import java.util.Optional;

import javax.annotation.Nullable;

import net.ctd.ctdmod.combat.boon.Lurking;
import net.ctd.ctdmod.combat.Fighter;
import net.ctd.ctdmod.combat.Reappear;
import net.ctd.ctdmod.combat.action.HoverAction;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.phys.Vec3;

/** A {@link Leadership.Trial} under way: they stand out of reach, in the air if it says so, and all that others can do is not to be struck; or they come and fight meanwhile. On the server only. */
final class TrialRun {
    /** Share of the way that is left that they rise by at each tick, and the most, in blocks. */
    private static final double EASE = 0.2;
    private static final double FASTEST = 0.6;
    /** Ticks they are given to be on the ground again before they are out of breath anyway. */
    private static final int LANDS = 16;

    private final Mob body;
    private final Leadership.Trial rules;
    private final int rank;
    private final Vec3 home;
    private final double high;
    private final HoverAction pose = new HoverAction();
    @Nullable
    private Lurking lurking;
    private int age;

    /** @param home the middle of their place, that they go back to first */
    TrialRun(Mob body, Leadership.Trial rules, int rank, Vec3 home) {
        this.body = body;
        this.rules = rules;
        this.rank = rank;
        this.home = home;
        Reappear.near(body, home, body.position(), Vec3.directionFromRotation(0, body.getYRot()));
        high = body.getY() + rules.rises();
        body.setNoGravity(rules.rises() > 0);
        Fighter.of(body).begin(pose);
        if (rules.hides()) {
            lurking = new Lurking(rules.lasts());
            Fighter.of(body).grant(lurking);
        }
    }

    /** How they fight at this moment, if they do. */
    Optional<Leadership.Duel> duel() {
        return rules.duel().filter(duel -> age > duel.after() && age <= rules.lasts());
    }

    /** One tick more. Tells whether it goes on. */
    boolean tick() {
        if (rules.duel().filter(duel -> age == duel.after()).isPresent()) {
            land();
        }
        if (age < rules.lasts()) {
            duel().ifPresentOrElse(duel -> keepWithin(duel.within()), this::hold);
            rules.waves().stream().filter(wave -> wave.at() == age).forEach(this::strike);
        } else if (age == rules.lasts()) {
            land();
        } else if (body.onGround() || age > rules.lasts() + LANDS) {
            Fighter.of(body).breakFor(rules.opens());
            return false;
        }
        age++;
        return true;
    }

    private void hold() {
        double lift = rules.rises() > 0 ? Mth.clamp((high - body.getY()) * EASE, -FASTEST, FASTEST) : body.getDeltaMovement().y;
        body.setDeltaMovement(0, lift, 0);
        body.hasImpulse = true;
    }

    private void keepWithin(float far) {
        Vec3 off = body.position().subtract(home).multiply(1, 0, 1);
        if (off.length() > far) {
            Vec3 edge = home.add(off.normalize().scale(far));
            body.setPos(edge.x, body.getY(), edge.z);
        }
    }

    private void strike(Leadership.Wave wave) {
        if (duel().isPresent()) {                                               // their body is busy with the fight
            wave.art().unleash(body, rank, () -> { });
            return;
        }
        if (body.getTarget() != null) {
            body.lookAt(body.getTarget(), 360, 360);
            body.setYBodyRot(body.getYRot());
        }
        pose.swing(Fighter.of(body), wave.movement());
        wave.art().unleash(body, rank, () -> { });
    }

    /** Whatever happens to them, they do not stay in the air. */
    void land() {
        body.setNoGravity(false);
        pose.stop();
        if (lurking != null) {
            lurking.leave(Fighter.of(body));
            lurking = null;
        }
    }
}
