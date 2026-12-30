package net.ctd.ctdmod.combat.boon;

import net.ctd.ctdmod.combat.CombatInput;
import net.ctd.ctdmod.combat.CombatSync;
import net.ctd.ctdmod.combat.Fighter;
import net.ctd.ctdmod.combat.Incoming;
import net.ctd.ctdmod.combat.Signal;
import net.ctd.ctdmod.combat.action.TechniqueAction;
import net.ctd.ctdmod.combat.style.TechniqueProfile;
import net.minecraft.world.entity.player.Player;

/** They wait without moving: the first blow that comes does nothing to them, and a technique gives it back at once. If none comes, a lesser one leaves by itself. */
public final class Reply extends Boon {
    public static final String KEY = "reply";
    /** Ticks a creature gathers its answer for, to be seen. */
    private static final int ANNOUNCED = 4;

    private final ReplyProfile profile;
    private boolean given;

    Reply(ReplyProfile profile) {
        super(KEY, profile.ticks());
        this.profile = profile;
    }

    @Override
    public int charge() {
        return given ? 1 : 0;
    }

    /** A golden blow goes through it, as through any guard. */
    @Override
    public boolean absorbs(Incoming blow) {
        return left() > 0 && blow.signal() != Signal.GOLD;
    }

    @Override
    public void struck(Fighter fighter) {
        if (left() > 0 && !given) {
            give(fighter);
            CombatSync.boon(fighter, this);
        }
    }

    /** Only the server knows of the blow: whoever plays them has to be told. */
    @Override
    public void told(Fighter fighter, int charge) {
        if (charge > 0 && !given) {
            give(fighter);
        }
    }

    private void give(Fighter fighter) {
        given = true;
        cut(fighter);
        begin(fighter, profile.finale());
    }

    /** Nobody came. Both sides know it, unless they do something else by now. */
    @Override
    protected void ends(Fighter fighter) {
        if (!given && fighter.action() instanceof TechniqueAction && !fighter.isBroken()) {
            profile.lesser().ifPresent(lesser -> begin(fighter, lesser));
        }
    }

    private static void begin(Fighter fighter, TechniqueProfile technique) {
        fighter.beginTechnique(technique, fighter.body() instanceof Player ? 0 : ANNOUNCED);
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
