package net.ctd.ctdmod.skill;

import net.ctd.ctdmod.combat.Fighter;
import net.ctd.ctdmod.combat.action.CombatAction;
import net.ctd.ctdmod.combat.action.LeapAction;
import net.ctd.ctdmod.combat.action.StrikeAction;
import net.ctd.ctdmod.combat.action.TechniqueAction;
import net.ctd.ctdmod.combat.mastery.StyleMastery;
import net.ctd.ctdmod.combat.style.CombatStyle;
import net.ctd.ctdmod.combat.style.StrikeProfile;
import net.ctd.ctdmod.combat.style.TechniqueProfile;
import net.ctd.ctdmod.data.CTDAttachments;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;

/** Someone whose Qi is sealed: neither skill, nor technique, nor flame. They still walk, strike, guard and dodge. Known on both sides. */
public final class Seal {
    private Seal() {
    }

    public static boolean isSealed(Entity body) {
        return body.getExistingData(CTDAttachments.SEALED_UNTIL).filter(until -> body.level().getGameTime() < until).isPresent();
    }

    /** From now on, for this many ticks. */
    public static void put(LivingEntity body, int ticks) {
        body.setData(CTDAttachments.SEALED_UNTIL, body.level().getGameTime() + ticks);
        Fighter fighter = Fighter.of(body);
        if (fighter != null) {
            fighter.await(Seal::holds);
        }
    }

    public static void lift(LivingEntity body) {
        body.removeData(CTDAttachments.SEALED_UNTIL);
    }

    /** Whatever began a technique, be it the mind of a creature or the end of an older one, it goes no farther. */
    private static boolean holds(Fighter fighter) {
        if (!isSealed(fighter.body())) {
            return false;
        }
        if (isTechnique(fighter)) {
            fighter.giveUp(fighter.action());
        }
        return true;
    }

    private static boolean isTechnique(Fighter fighter) {
        CombatAction action = fighter.action();
        if (action instanceof TechniqueAction || action instanceof LeapAction) {
            return true;
        }
        CombatStyle rules = fighter.rules();
        return action instanceof StrikeAction strike && rules != null
                && (isBlow(rules.technique().orElse(null), strike.profile()) || isBlow(StyleMastery.secret(fighter.body(), fighter.style(), rules).orElse(null), strike.profile()));
    }

    private static boolean isBlow(TechniqueProfile technique, StrikeProfile blow) {
        return technique != null && technique.blow().equals(blow);
    }
}
