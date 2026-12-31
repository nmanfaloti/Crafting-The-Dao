package net.ctd.ctdmod.combat.boon;

import net.ctd.ctdmod.combat.Blows;
import net.ctd.ctdmod.combat.CombatSync;
import net.ctd.ctdmod.combat.Defence;
import net.ctd.ctdmod.combat.Fighter;
import net.ctd.ctdmod.combat.Incoming;
import net.ctd.ctdmod.combat.Signal;
import net.ctd.ctdmod.combat.feat.Current;
import net.ctd.ctdmod.combat.feat.Ongoing;
import net.ctd.ctdmod.combat.mastery.Deed;
import net.ctd.ctdmod.combat.mastery.Deeds;
import net.ctd.ctdmod.combat.CombatInput;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.phys.Vec3;

/**
 * Their blade waits for another one and sticks to it: whoever gives the first blow is taken by their own strength for a whole turn around
 * them, then a technique meets them where they come back. What is shot is only turned aside.
 */
public final class Cling extends Boon {
    public static final String KEY = "cling";

    private final ClingProfile profile;
    /** Ticks since someone was taken, or -1. */
    private int turning = -1;

    Cling(ClingProfile profile) {
        super(KEY, profile.ticks() + profile.turns());
        this.profile = profile;
    }

    @Override
    public int charge() {
        return turning >= 0 ? 1 : 0;
    }

    /** A golden blow goes through it, as through any guard. */
    @Override
    public boolean absorbs(Incoming blow) {
        return left() > 0 && blow.stoppable() && blow.signal() != Signal.GOLD;
    }

    @Override
    public void absorbed(Fighter fighter, Incoming blow) {
        if (turning >= 0 || blow.shot() || blow.attacker() == null) {
            return;
        }
        take(fighter);
        CombatSync.boon(fighter, this);
        Deeds.tell(fighter.body(), Deed.DEFLECT, blow.attacker());
        Defence.unsettle(blow.attacker(), fighter.body(), profile.posture());
        carry(fighter.body(), blow.attacker());
    }

    /** Only the server knows of the blow: whoever plays them has to be told. */
    @Override
    public void told(Fighter fighter, int charge) {
        if (charge > 0 && turning < 0) {
            take(fighter);
        }
    }

    private void take(Fighter fighter) {
        turning = 0;
        fighter.beginTechnique(profile.finale(), 0);
    }

    private void carry(LivingEntity body, LivingEntity taken) {
        int[] left = {profile.turns()};
        Ongoing.start(body, () -> {
            Blows.send(taken, Current.around(body.position(), taken.position(), profile.radius(), Mth.TWO_PI / profile.turns()).add(0, Math.min(0, taken.getDeltaMovement().y), 0));
            return --left[0] > 0 && taken.isAlive() && taken.level() == body.level();
        });
    }

    @Override
    protected void tick(Fighter fighter) {
        if (turning >= 0 ? ++turning >= profile.turns() : left() <= profile.turns()) {
            cut(fighter);
        }
    }

    @Override
    public boolean stands() {
        return left() > 0;
    }

    /** The finger that asked for it is still on the key. */
    @Override
    public boolean takes(Fighter fighter, CombatInput input) {
        return input == CombatInput.TECHNIQUE && left() > 0;
    }
}
