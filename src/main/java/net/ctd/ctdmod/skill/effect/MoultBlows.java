package net.ctd.ctdmod.skill.effect;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.WeakHashMap;

import net.ctd.ctdmod.CTDMod;
import net.ctd.ctdmod.alchemy.flame.Grip;
import net.ctd.ctdmod.combat.Blows;
import net.ctd.ctdmod.combat.Defence;
import net.ctd.ctdmod.combat.Fighter;
import net.ctd.ctdmod.combat.Incoming;
import net.ctd.ctdmod.combat.Signal;
import net.ctd.ctdmod.network.CTDNetworking;
import net.ctd.ctdmod.network.MoultBlowPayload;
import net.ctd.ctdmod.skill.Seal;
import net.ctd.ctdmod.skill.ward.Wards;
import net.minecraft.resources.ResourceKey;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.damagesource.DamageType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.phys.Vec3;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.event.level.LevelEvent;
import net.neoforged.neoforge.event.tick.LevelTickEvent;

/** The palms of those who have just left their skin, see {@link CicadaMoult}. They are free meanwhile. A world without any has nothing to do. */
@EventBusSubscriber(modid = CTDMod.MODID)
final class MoultBlows {
    private static final ResourceKey<DamageType> PALM = InnerBlast.damage("skill_strike");
    /** How far one is seen from, in blocks. */
    private static final double SEEN = 48;
    /** Where the palm lands, as a share of the height of the body. */
    private static final double SHOULDERS = 0.68;

    private static final Map<ServerLevel, List<Palm>> READY = new WeakHashMap<>();

    private record Palm(ServerPlayer caster, LivingEntity target, CicadaMoult.Blow blow, int rank, long lands) {
        private void land(ServerLevel level) {
            if (!canStrike(level)) {
                return;
            }
            Fighter fighter = Fighter.of(target);
            Incoming palm = new Incoming(caster, caster.position(), Signal.NONE, blow.force().posture(), true, false);
            if (fighter != null) {
                if (Defence.judge(fighter, palm) != Defence.Outcome.RECEIVED) {
                    Defence.receive(fighter, palm);
                    return;
                }
                fighter.losePosture(Wards.yields(target, blow.force().posture()));
            }
            caster.setLastHurtMob(target);
            float damage = blow.damage(rank) * (target instanceof ServerPlayer ? blow.players() : 1);
            if (target.isDamageSourceBlocked(target.damageSources().playerAttack(caster)) || !InnerBlast.hurt(caster, target, PALM, damage)) {
                return;
            }
            Vec3 way = target.position().subtract(caster.position()).multiply(1, 0, 1).normalize();
            Vec3 at = target.position().add(0, target.getBbHeight() * SHOULDERS, 0).subtract(way.scale(target.getBbWidth() / 2));
            CTDNetworking.sendNear(level, at, SEEN, new MoultBlowPayload(at, way));
        }

        private boolean canStrike(ServerLevel level) {
            return caster.isAlive() && target.isAlive() && caster.level() == level && target.level() == level
                    && !Grip.isStunned(caster) && !Seal.isSealed(caster) && !Fighter.of(caster).isBroken()
                    && Blows.mayHit(caster, target) && !LightningStep.isLeaping(target)
                    && target.getBoundingBox().distanceToSqr(caster.getEyePosition()) <= blow.reach() * blow.reach() && caster.hasLineOfSight(target);
        }
    }

    private MoultBlows() {
    }

    static void ready(ServerPlayer caster, LivingEntity target, CicadaMoult.Blow blow, int rank) {
        ServerLevel level = caster.serverLevel();
        READY.computeIfAbsent(level, any -> new ArrayList<>()).add(new Palm(caster, target, blow, rank, level.getGameTime() + blow.delay()));
    }

    @SubscribeEvent
    static void onTick(LevelTickEvent.Post event) {
        if (READY.isEmpty() || !(event.getLevel() instanceof ServerLevel level) || !READY.containsKey(level)) {
            return;
        }
        long now = level.getGameTime();
        List<Palm> palms = READY.get(level);
        List<Palm> landing = palms.stream().filter(palm -> palm.lands <= now).toList();
        palms.removeAll(landing);
        if (palms.isEmpty()) {
            READY.remove(level);
        }
        // what one sets off may ready another
        landing.forEach(palm -> palm.land(level));
    }

    @SubscribeEvent
    static void onUnload(LevelEvent.Unload event) {
        if (event.getLevel() instanceof ServerLevel level) {
            READY.remove(level);
        }
    }
}
