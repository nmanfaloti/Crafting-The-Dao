package net.ctd.ctdmod.combat;

import org.jetbrains.annotations.Nullable;

import net.ctd.ctdmod.combat.action.StrikeAction;
import net.minecraft.tags.DamageTypeTags;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.phys.Vec3;

/**
 * A blow on its way to someone.
 *
 * @param from      where it comes from, or nothing if it comes from nowhere: nobody can dodge that
 * @param posture   what it takes from a posture
 * @param stoppable whether a weapon can stop it
 */
public record Incoming(@Nullable LivingEntity attacker, @Nullable Vec3 from, Signal signal, float posture, boolean stoppable, boolean shot) {
    /** What the blows of those who have no style take: some, and more if they hurt more. */
    private static final float ANY = 8;
    private static final float PER_DAMAGE = 1.5f;
    private static final float MOST = 40;

    public static Incoming of(LivingEntity attacker, StrikeAction blow) {
        return new Incoming(attacker, attacker.position(), blow.signal(), blow.posture() * WeaponTemper.pressure(attacker), true, blow.isShot());
    }

    public static Incoming of(DamageSource source, float damage) {
        LivingEntity attacker = source.getEntity() instanceof LivingEntity living ? living : null;
        Fighter fighter = Fighter.of(attacker);
        if (fighter != null && fighter.landing() != null) {
            return of(attacker, fighter.landing());
        }
        boolean stoppable = source.getDirectEntity() != null && !source.is(DamageTypeTags.BYPASSES_SHIELD) && !source.is(DamageTypeTags.IS_EXPLOSION)
                && !source.is(DamageTypeTags.IS_FIRE) && !source.is(DamageTypeTags.IS_LIGHTNING) && !source.is(DamageTypeTags.IS_FALL);
        Vec3 from = source.is(DamageTypeTags.IS_FALL) || source.is(DamageTypeTags.BYPASSES_INVULNERABILITY) ? null : source.getSourcePosition();
        return new Incoming(attacker, from, Signal.NONE, Math.min(MOST, ANY + PER_DAMAGE * damage), stoppable, source.is(DamageTypeTags.IS_PROJECTILE));
    }
}
