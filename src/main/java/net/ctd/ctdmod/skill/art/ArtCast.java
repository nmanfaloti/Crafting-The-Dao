package net.ctd.ctdmod.skill.art;

import net.ctd.ctdmod.CTDMod;
import net.ctd.ctdmod.combat.Blows;
import net.ctd.ctdmod.combat.Defence;
import net.ctd.ctdmod.combat.Defence.Outcome;
import net.ctd.ctdmod.combat.Fighter;
import net.ctd.ctdmod.combat.Incoming;
import net.ctd.ctdmod.combat.Signal;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.ResourceKey;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.damagesource.DamageType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.phys.Vec3;

/** A {@link QiArt} let loose by someone: whom it may touch, and what it does to them. On the server only. */
public final class ArtCast {
    private static final ResourceKey<DamageType> DAMAGE = ResourceKey.create(Registries.DAMAGE_TYPE, ResourceLocation.fromNamespaceAndPath(CTDMod.MODID, "qi_art"));

    private final LivingEntity author;
    private final QiArt art;
    private final int rank;
    private final Runnable served;
    private boolean serves;

    ArtCast(LivingEntity author, QiArt art, int rank, Runnable served) {
        this.author = author;
        this.art = art;
        this.rank = rank;
        this.served = served;
    }

    public LivingEntity author() {
        return author;
    }

    public ArtColor color() {
        return art.color();
    }

    public ServerLevel level() {
        return (ServerLevel) author.level();
    }

    /** Where its author looks, level. */
    public Vec3 heading() {
        return Vec3.directionFromRotation(0, author.getYRot());
    }

    public boolean mayTouch(LivingEntity target) {
        return target != author && target.isAlive() && !target.isSpectator() && !author.isPassengerOfSameVehicle(target) && Blows.mayHit(author, target);
    }

    /**
     * It reaches someone.
     *
     * @param from  where it comes from, for a weapon to be put in its way
     * @param share of its strength
     */
    public Outcome touch(LivingEntity target, Vec3 from, float share) {
        Fighter fighter = Fighter.of(target);
        Outcome outcome = fighter == null ? Outcome.RECEIVED
                : Defence.receive(fighter, new Incoming(author, from, Signal.NONE, art.posture() * share, art.ward().yieldsToWeapons(), true));
        if (outcome == Outcome.DODGED || outcome == Outcome.DEFLECTED) {
            return outcome;
        }
        float guarded = outcome == Outcome.GUARDED && fighter.rules() != null ? fighter.rules().guard().damage() : 1;
        float damage = art.damage(rank) * share * guarded * (target instanceof Player ? art.players() : 1);
        if (damage > 0) {
            target.invulnerableTime = 0;
            // the source tells no place: the defence above has already judged it
            target.hurt(new DamageSource(target.damageSources().source(DAMAGE).typeHolder(), null, author), damage);
        }
        if (!serves) {
            serves = true;
            served.run();
        }
        return outcome;
    }
}
