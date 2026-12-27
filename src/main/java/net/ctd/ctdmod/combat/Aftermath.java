package net.ctd.ctdmod.combat;

import net.ctd.ctdmod.combat.style.StrikeProfile;
import net.ctd.ctdmod.combat.action.TossedAction;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.phys.Vec3;
import net.ctd.ctdmod.combat.action.StaggerAction;
import net.ctd.ctdmod.combat.action.StrikeAction;
import net.ctd.ctdmod.combat.foe.CombatFoe;
import net.ctd.ctdmod.combat.mastery.Deed;
import net.ctd.ctdmod.combat.mastery.Deeds;
import net.ctd.ctdmod.combat.style.AerialProfile;
import net.ctd.ctdmod.combat.style.CombatStyle;
import net.minecraft.world.entity.LivingEntity;

/** What a blow that went in does, beyond the wound. On the server only. */
public final class Aftermath {
    /** Who is thrown up at least this fast can be followed. */
    private static final double HIGH = 0.6;

    private Aftermath() {
    }

    static void of(Fighter striker, StrikeAction blow, LivingEntity target) {
        CombatStyle rules = striker.rules();
        if (rules == null) {
            return;
        }
        if (rules.isGreat(blow.profile())) {
            Impact.GREAT_BLOW.tell(striker.body(), target);
        }
        if (rules.counter().filter(blow.profile()::equals).isPresent()) {
            interrupt(target);
            Deeds.tell(striker.body(), Deed.COUNTER, target);
        }
        if (!target.onGround() && rules.aerial().map(AerialProfile::slam).filter(blow.profile()::equals).isPresent()) {
            Deeds.tell(striker.body(), Deed.SLAM, target);
        }
        move(striker, blow.profile(), target);
    }

    /** Sends someone where the blow goes; from the air, it keeps them there. */
    private static void move(Fighter striker, StrikeProfile blow, LivingEntity target) {
        boolean aloft = striker.flight().isOn();
        if (blow.push() == 0 && blow.lift() == 0 && !aloft) {
            return;
        }
        Vec3 away = target.position().subtract(striker.body().position()).multiply(1, 0, 1).normalize().scale(blow.push());
        if (!fling(target, away.add(0, blow.lift() == 0 ? aloft ? Flight.HOVER : target.getDeltaMovement().y : blow.lift(), 0)) || blow.lift() == 0) {
            return;
        }
        // a player only loses hold of their body when they really leave the ground
        Fighter fighter = target.isAlive() && (target instanceof CombatFoe || blow.lift() >= HIGH) ? Fighter.of(target) : null;
        if (fighter != null && fighter.isFree() && !fighter.isBroken()) {
            fighter.begin(new TossedAction());
            CombatSync.toss(fighter);
        }
        if (blow.lift() >= HIGH && target.isAlive() && striker.rules().aerial().isPresent()) {
            striker.flight().aim(target);
            CombatSync.open(striker, Opening.CHASE);
        }
    }

    /** Gives this speed to someone, as far as they let themselves be moved. Tells whether they were. */
    public static boolean fling(LivingEntity body, Vec3 speed) {
        double gives = 1 - body.getAttributeValue(Attributes.KNOCKBACK_RESISTANCE);
        if (gives <= 0 || stands(body)) {
            return false;
        }
        body.setDeltaMovement(speed.scale(gives));
        body.hasImpulse = true;
        body.resetFallDistance();
        if (body instanceof ServerPlayer) {
            body.hurtMarked = true;
        }
        return true;
    }

    /** Whether nothing moves them for now. */
    static boolean stands(LivingEntity body) {
        Fighter fighter = Fighter.of(body);
        return fighter != null && fighter.boon() != null && fighter.boon().stands();
    }

    /** What a creature was doing is cut short. A player keeps hold of their own body. */
    private static void interrupt(LivingEntity target) {
        Fighter fighter = target instanceof CombatFoe && target.isAlive() ? Fighter.of(target) : null;
        if (fighter != null && fighter.isFree() && !fighter.isBroken() && !fighter.isUntouched() && !stands(target) && !(fighter.action() instanceof TossedAction)) {
            fighter.begin(new StaggerAction());
        }
    }
}
