package net.ctd.ctdmod.combat;

import net.ctd.ctdmod.combat.action.GuardAction;
import net.ctd.ctdmod.combat.mastery.Deed;
import net.ctd.ctdmod.combat.mastery.Deeds;
import net.ctd.ctdmod.network.CTDNetworking;
import net.ctd.ctdmod.network.DeflectFlashPayload;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.util.Mth;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.phys.Vec3;

/** What becomes of a blow: received, guarded, deflected or dodged, and what it does to the posture of both. */
public final class Defence {
    public enum Outcome { RECEIVED, GUARDED, DEFLECTED, DODGED }

    /** Share of its posture damage that a blow does to someone who does not guard: their body takes the rest. */
    private static final float OPEN = 0.6f;
    /** What a deflection takes from the attacker, and gives back to who deflects. */
    private static final float DEFLECTION = 22;
    private static final float REGAINED = 10;
    /** Same for their Qi, as a share of all they can hold. */
    private static final float QI = 0.02f;
    /** A red blow costs that much more to a guard, and to who gave it once deflected. */
    private static final float RED = 1.6f;
    /** Ticks a monster of the game staggers for. */
    private static final int STAGGER = 14;
    private static final int STILL = 6;
    private static final double RECOIL = 0.45;
    /** How far a deflection is seen from, in blocks. */
    private static final double SEEN = 32;

    private Defence() {
    }

    /** Decides without changing anything. */
    public static Outcome judge(Fighter target, Incoming blow) {
        if (blow.from() != null && target.isUntouched()) {
            return Outcome.DODGED;
        }
        if (!blow.stoppable() || blow.signal() == Signal.GOLD || !(target.action() instanceof GuardAction) && !target.turns() || !isAhead(target, blow.from())) {
            return Outcome.RECEIVED;
        }
        return target.turns() || target.isDeflecting() ? Outcome.DEFLECTED : Outcome.GUARDED;
    }

    private static boolean isAhead(Fighter target, Vec3 from) {
        if (from == null || target.rules() == null) {
            return false;
        }
        LivingEntity body = target.body();
        double x = from.x - body.getX();
        double z = from.z - body.getZ();
        float bearing = Mth.wrapDegrees((float) (Mth.atan2(z, x) * Mth.RAD_TO_DEG) - 90 - body.getYRot());
        return x * x + z * z < 1e-4 || Math.abs(bearing) <= target.rules().guard().arc() / 2;
    }

    /** Gives the blow to someone, but for the damage. */
    public static Outcome receive(Fighter target, Incoming blow) {
        Outcome outcome = judge(target, blow);
        float red = blow.signal() == Signal.RED ? RED : 1;
        boolean broken = false;
        switch (outcome) {
            case RECEIVED -> broken = target.losePosture(blow.posture() * OPEN);
            case GUARDED -> {
                Deeds.tell(target.body(), Deed.GUARD, blow.attacker());
                target.received(false);
                broken = target.losePosture(blow.posture() * red);
                feel(target.body(), SoundEvents.SHIELD_BLOCK, 0.8f, 1.35f, 6);
            }
            case DEFLECTED -> {
                Deeds.tell(target.body(), Deed.GUARD, blow.attacker());
                Deeds.tell(target.body(), Deed.DEFLECT, blow.attacker());
                target.received(true);
                target.posture().regain(REGAINED);
                CombatSync.open(target, Opening.COUNTER);
                CombatQi.regain(target.body(), QI);
                feel(target.body(), SoundEvents.ANVIL_LAND, 0.3f, 1.9f, 16);
                CTDNetworking.sendNear((ServerLevel) target.body().level(), target.body().position(), SEEN, new DeflectFlashPayload(meeting(target.body())));
                if (!blow.shot()) {
                    unsettle(blow.attacker(), target.body(), DEFLECTION * red);
                }
            }
            case DODGED -> Evasion.avoided(target, blow.attacker());
        }
        if (broken) {
            Deeds.tell(blow.attacker(), Deed.BREAK, target.body());
            Impact.BREAK.tell(blow.attacker(), target.body());
            feel(target.body(), SoundEvents.SHIELD_BREAK, 1, 0.7f, 24);
        }
        return outcome;
    }

    /** A blow was turned against who gave it: their posture suffers, or they stagger if they have none. */
    private static void unsettle(LivingEntity attacker, LivingEntity from, float cost) {
        Fighter fighter = Fighter.of(attacker);
        if (fighter != null) {
            if (fighter.losePosture(cost)) {
                Deeds.tell(from, Deed.BREAK, attacker);
                Impact.BREAK.tell(from, attacker);
                feel(attacker, SoundEvents.SHIELD_BREAK, 1, 0.7f, 24);
            }
        } else if (attacker != null) {
            attacker.addEffect(new MobEffectInstance(MobEffects.MOVEMENT_SLOWDOWN, STAGGER, STILL, false, false));
            attacker.knockback(RECOIL, from.getX() - attacker.getX(), from.getZ() - attacker.getZ());
        }
    }

    /** Where a blow meets the weapon of someone on guard. */
    private static Vec3 meeting(LivingEntity body) {
        return body.getEyePosition().add(Vec3.directionFromRotation(0, body.getYRot()).scale(1)).subtract(0, 0.1, 0);
    }

    /** Heard and seen by all, where the weapons meet. */
    private static void feel(LivingEntity body, SoundEvent sound, float volume, float pitch, int sparks) {
        ServerLevel level = (ServerLevel) body.level();
        Vec3 at = meeting(body);
        level.playSound(null, at.x, at.y, at.z, sound, body.getSoundSource(), volume, pitch);
        level.sendParticles(ParticleTypes.CRIT, at.x, at.y, at.z, sparks, 0.1, 0.1, 0.1, 0.35);
    }
}
