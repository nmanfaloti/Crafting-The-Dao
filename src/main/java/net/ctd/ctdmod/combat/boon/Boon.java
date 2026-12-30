package net.ctd.ctdmod.combat.boon;

import javax.annotation.Nullable;

import net.ctd.ctdmod.combat.CombatInput;
import net.ctd.ctdmod.combat.CombatSync;
import net.ctd.ctdmod.combat.Fighter;
import net.ctd.ctdmod.combat.Incoming;
import net.ctd.ctdmod.combat.action.StrikeAction;
import net.minecraft.world.entity.LivingEntity;

/** What a technique leaves on whoever did it: for a while, they do not fight as usual. Lives on both sides like the actions; only the server hurts. */
public abstract class Boon {
    private final String key;
    private int left;

    protected Boon(String key, int ticks) {
        this.key = key;
        left = ticks;
    }

    public final String key() {
        return key;
    }

    /** Ticks before it ends. */
    public final int left() {
        return left;
    }

    /** How much it has gathered, for those who see it. */
    public int charge() {
        return 0;
    }

    /** One tick of their life. */
    public final void pass(Fighter fighter) {
        if (left > 0 && --left == 0) {
            CombatSync.boon(fighter, this);
            ends(fighter);
        }
        tick(fighter);
    }

    /** Ends sooner than it had to. */
    protected final void cut(Fighter fighter) {
        left = Math.min(left, 1);
    }

    protected void tick(Fighter fighter) {
    }

    /** Its time is over. */
    protected void ends(Fighter fighter) {
    }

    /** Whether nothing is left of it, not even what its end has started. */
    public boolean isOver() {
        return left <= 0;
    }

    /** They avoided a blow at the last moment. On the server only. */
    public void avoided(Fighter fighter, @Nullable LivingEntity attacker) {
    }

    /** Whether this blow does nothing at all to them: see {@link #absorbed}. On the server only. */
    public boolean absorbs(Incoming blow) {
        return false;
    }

    /** It has just stopped a blow. On the server only. */
    public void absorbed(Fighter fighter, Incoming blow) {
        struck(fighter);
    }

    /** Whether it is lost by who can no longer fight with their style. */
    public boolean needsStyle() {
        return true;
    }

    /** What the server says it has gathered, for whoever plays them. */
    public void told(Fighter fighter, int charge) {
    }

    /** A blow reached them, through a guard or not. On the server only. */
    public void struck(Fighter fighter) {
    }

    /** One of their blows went in. On the server only. */
    public void landed(Fighter fighter, StrikeAction blow, LivingEntity target) {
    }

    /** Share of the damage they still feel. */
    public float suffers() {
        return 1;
    }

    /** Whether they are nowhere for now: nothing touches them. */
    public boolean isAway() {
        return false;
    }

    /** Whether nothing moves nor breaks them. */
    public boolean stands() {
        return false;
    }

    /** What is asked may be meant for it. Tells whether it was. */
    public boolean takes(Fighter fighter, CombatInput input) {
        return false;
    }

    protected static boolean decides(Fighter fighter) {
        return !fighter.body().level().isClientSide;
    }
}
