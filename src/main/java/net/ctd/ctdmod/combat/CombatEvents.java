package net.ctd.ctdmod.combat;

import net.ctd.ctdmod.alchemy.flame.Grip;

import net.ctd.ctdmod.combat.action.LeapAction;
import net.neoforged.neoforge.event.entity.living.LivingFallEvent;
import net.neoforged.neoforge.event.entity.living.LivingKnockBackEvent;
import net.neoforged.neoforge.event.entity.player.PlayerEvent;
import net.ctd.ctdmod.CTDMod;
import net.ctd.ctdmod.combat.Defence.Outcome;
import net.ctd.ctdmod.combat.action.ExecutionAction;
import net.ctd.ctdmod.forge.weapon.SpiritWeaponItem;
import net.ctd.ctdmod.forge.weapon.WeaponPowers;
import net.ctd.ctdmod.meditation.MeditationServerHandler;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.phys.EntityHitResult;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.event.entity.ProjectileImpactEvent;
import net.neoforged.neoforge.event.entity.living.LivingDamageEvent;
import net.neoforged.neoforge.event.entity.living.LivingIncomingDamageEvent;
import net.neoforged.neoforge.event.entity.player.SweepAttackEvent;
import net.neoforged.neoforge.event.tick.PlayerTickEvent;

/** Where the fight meets the game: the time of the players, and the blows they receive. */
@EventBusSubscriber(modid = CTDMod.MODID)
public final class CombatEvents {
    /** Above this, the game would not let whoever was just hurt be hurt again. */
    private static final int SPARED = 10;
    /** Pieces of something that is cut as it flies. */
    private static final int HALVES = 6;

    private CombatEvents() {
    }

    public static void onInput(ServerPlayer player, CombatInput input) {
        Fighter fighter = Fighter.of(player);
        if ((input == CombatInput.TEMPER || input == CombatInput.ART) && Grip.isStunned(player)) {
            return;
        }
        if (input == CombatInput.TEMPER) {
            WeaponTemper.light(player);
        } else if (input != CombatInput.ART) {
            fighter.press(input);
        } else if (player.getMainHandItem().getItem() instanceof SpiritWeaponItem weapon && !fighter.isBroken()
                && (fighter.action() == null || fighter.action().yields(input))) {
            weapon.castPower(player);
        }
    }

    @SubscribeEvent
    static void onTick(PlayerTickEvent.Post event) {
        if (event.getEntity() instanceof ServerPlayer player) {
            Fighter fighter = Fighter.of(player);
            fighter.tick(!MeditationServerHandler.estEnMeditation(player) && !WeaponPowers.casts(player));
            CombatSync.send(fighter);
        }
    }

    @SubscribeEvent
    static void onSeen(PlayerEvent.StartTracking event) {
        Fighter fighter = Fighter.of(event.getTarget());
        if (fighter != null && event.getEntity() instanceof ServerPlayer watcher) {
            CombatSync.meet(watcher, fighter);
        }
    }

    @SubscribeEvent
    static void onDamage(LivingIncomingDamageEvent event) {
        if (!event.getEntity().level().isClientSide && event.getSource().getDirectEntity() == event.getSource().getEntity()) {
            Fighter giver = Fighter.of(event.getSource().getEntity());
            if (giver != null && giver.landing() != null) {
                event.setAmount(event.getAmount() * giver.landing().force());
            }
        }
        Fighter target = event.getEntity().level().isClientSide ? null : Fighter.of(event.getEntity());
        if (target == null || event.getEntity().invulnerableTime > SPARED || event.getAmount() <= 0) {
            return;
        }
        Incoming blow = Incoming.of(event.getSource(), event.getAmount());
        if (blow.from() == null) {
            return;
        }
        ExecutionAction execution = Executions.under(Fighter.of(blow.attacker()), event.getEntity());
        if (execution != null) {
            event.setAmount(event.getAmount() * execution.damage());
        }
        if (execution == null && target.boon() != null && target.boon().absorbs(blow)) {
            event.setCanceled(true);
            target.boon().absorbed(target, blow);
            return;
        }
        Outcome outcome = Defence.receive(target, blow);
        if (outcome == Outcome.DODGED || outcome == Outcome.DEFLECTED || outcome == Outcome.GUARDED && blow.shot()) {
            event.setCanceled(true);
        } else if (outcome == Outcome.GUARDED) {
            event.setAmount(event.getAmount() * target.rules().guard().damage());
            Fighter striker = Fighter.of(blow.attacker());
            if (striker != null && striker.landing() != null) {
                striker.landing().meet(event.getEntity());
            }
        }
        if (target.boon() != null && !event.isCanceled()) {
            event.setAmount(event.getAmount() * target.boon().suffers());
            target.boon().struck(target);
        }
    }

    /** Who stands like a mountain is not pushed. */
    @SubscribeEvent
    static void onPushed(LivingKnockBackEvent event) {
        if (Aftermath.stands(event.getEntity())) {
            event.setCanceled(true);
        }
    }

    /** Whoever leapt that high meant to come back. */
    @SubscribeEvent
    static void onFall(LivingFallEvent event) {
        Fighter fighter = Fighter.of(event.getEntity());
        if (fighter != null && fighter.action() instanceof LeapAction) {
            event.setCanceled(true);
        }
    }

    /** An execution between players leaves the victim alive, whatever they wear. */
    @SubscribeEvent
    static void onWound(LivingDamageEvent.Pre event) {
        if (event.getEntity() instanceof ServerPlayer victim && Executions.under(Fighter.of(event.getSource().getEntity()), victim) != null) {
            event.setNewDamage(Executions.spare(victim, event.getNewDamage()));
        }
    }

    /** The flame of a weapon goes with the wounds it makes. */
    @SubscribeEvent
    static void onWounded(LivingDamageEvent.Post event) {
        if (event.getNewDamage() > 0 && event.getSource().getEntity() instanceof LivingEntity striker && !striker.level().isClientSide
                && Fighter.of(striker) != null && Fighter.of(striker).landing() != null) {
            WeaponTemper.touch(striker, event.getEntity());
        }
    }

    /** What flies and is deflected goes where the player looks, as fast as it came. */
    @SubscribeEvent
    static void onImpact(ProjectileImpactEvent event) {
        if (!(event.getRayTraceResult() instanceof EntityHitResult hit) || event.getProjectile().level().isClientSide) {
            return;
        }
        Fighter target = Fighter.of(hit.getEntity());
        if (target == null || event.getProjectile().getOwner() == target.body()) {
            return;
        }
        LivingEntity shooter = event.getProjectile().getOwner() instanceof LivingEntity owner ? owner : null;
        Incoming blow = new Incoming(null, event.getProjectile().position(), Signal.NONE, 0, true, true);
        if (Defence.judge(target, blow) == Outcome.DEFLECTED) {
            Defence.receive(target, blow);
            double speed = event.getProjectile().getDeltaMovement().length();
            event.getProjectile().deflect((projectile, by, random) -> {
                projectile.setDeltaMovement(target.body().getLookAngle().scale(speed));
                projectile.hasImpulse = true;
            }, target.body(), target.body(), true);
            event.setCanceled(true);
        } else if (target.isUntouched()) {
            Evasion.avoided(target, shooter);
            event.setCanceled(true);
        }
    }

    /** The weapon already touches all that it sweeps. */
    @SubscribeEvent
    static void onSweep(SweepAttackEvent event) {
        if (!event.getEntity().level().isClientSide && Fighter.of(event.getEntity()).landing() != null) {
            event.setSweeping(false);
        }
    }
}
