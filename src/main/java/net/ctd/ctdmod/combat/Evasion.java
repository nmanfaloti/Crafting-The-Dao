package net.ctd.ctdmod.combat;

import java.util.List;

import javax.annotation.Nullable;

import net.ctd.ctdmod.combat.action.DodgeAction;
import net.ctd.ctdmod.combat.foe.CombatFoe;
import net.ctd.ctdmod.combat.mastery.Deed;
import net.ctd.ctdmod.combat.mastery.Deeds;
import net.ctd.ctdmod.network.CTDNetworking;
import net.ctd.ctdmod.network.PerfectDodgePayload;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.monster.Enemy;
import net.minecraft.world.entity.player.Player;

/** A blow avoided at the last moment: those who fight whoever did it are left behind for an instant. On the server only. */
public final class Evasion {
    /** Ticks the others are slowed for, and how far, in blocks. */
    private static final int SLOWED = 18;
    private static final double AROUND = 8;
    /** The same for the monsters of the game, that only walk. */
    private static final int HEAVY_LEGS = 4;
    private static final double SEEN = 32;

    private Evasion() {
    }

    /** They avoided a blow. Only counts at the very start of the dodge, and once. @param attacker who gave it, if anyone is known to have */
    static void avoided(Fighter fighter, @Nullable LivingEntity attacker) {
        if (!(fighter.action() instanceof DodgeAction dodge) || !dodge.perfects(fighter.late())) {
            return;
        }
        LivingEntity body = fighter.body();
        ServerLevel level = (ServerLevel) body.level();
        CombatSync.open(fighter, Opening.FLOW);
        Deeds.tell(body, Deed.DODGE, attacker);
        if (fighter.boon() != null) {
            fighter.boon().avoided(fighter, attacker);
        }
        List<Integer> slowed = body instanceof Player ? level.getEntitiesOfClass(Mob.class, body.getBoundingBox().inflate(AROUND), mob -> mob.isAlive() && slows(mob))
                .stream().filter(mob -> mob instanceof CombatFoe).map(Mob::getId).toList() : List.of();
        CTDNetworking.sendNear(level, body.position(), SEEN, new PerfectDodgePayload(body.getId(), dodge.start(), slowed, SLOWED));
    }

    private static boolean slows(Mob mob) {
        if (mob instanceof CombatFoe) {
            Fighter.of(mob).slow(SLOWED);
            return true;
        }
        if (mob instanceof Enemy) {
            mob.addEffect(new MobEffectInstance(MobEffects.MOVEMENT_SLOWDOWN, SLOWED, HEAVY_LEGS, false, false));
        }
        return false;
    }
}
