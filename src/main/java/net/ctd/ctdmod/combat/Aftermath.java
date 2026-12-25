package net.ctd.ctdmod.combat;

import net.ctd.ctdmod.combat.action.StaggerAction;
import net.ctd.ctdmod.combat.action.StrikeAction;
import net.ctd.ctdmod.combat.foe.CombatFoe;
import net.ctd.ctdmod.combat.style.CombatStyle;
import net.minecraft.world.entity.LivingEntity;

/** What a blow that went in does, beyond the wound. On the server only. */
final class Aftermath {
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
        }
    }

    /** What a creature was doing is cut short. A player keeps hold of their own body. */
    private static void interrupt(LivingEntity target) {
        Fighter fighter = target instanceof CombatFoe && target.isAlive() ? Fighter.of(target) : null;
        if (fighter != null && fighter.isFree() && !fighter.isBroken() && !fighter.isUntouched()) {
            fighter.begin(new StaggerAction());
        }
    }
}
