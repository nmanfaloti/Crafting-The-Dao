package net.ctd.ctdmod.skill.effect;

import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.WeakHashMap;

import org.jetbrains.annotations.Nullable;

import net.ctd.ctdmod.CTDMod;
import net.ctd.ctdmod.core.definition.CTDMobEffects;
import net.ctd.ctdmod.data.CTDAttachments;
import net.ctd.ctdmod.network.SleevePayload;
import net.ctd.ctdmod.skill.PlayerSkills;
import net.ctd.ctdmod.skill.Resistance;
import net.ctd.ctdmod.skill.SkillKnowledge;
import net.ctd.ctdmod.skill.Skills;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.tags.DamageTypeTags;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.phys.EntityHitResult;
import net.minecraft.world.phys.Vec3;
import net.neoforged.bus.api.EventPriority;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.event.entity.EntityLeaveLevelEvent;
import net.neoforged.neoforge.event.entity.ProjectileImpactEvent;
import net.neoforged.neoforge.event.entity.living.LivingChangeTargetEvent;
import net.neoforged.neoforge.event.entity.living.LivingDeathEvent;
import net.neoforged.neoforge.event.entity.living.LivingIncomingDamageEvent;
import net.neoforged.neoforge.event.entity.player.PlayerEvent;
import net.neoforged.neoforge.event.server.ServerStoppingEvent;
import net.neoforged.neoforge.event.tick.PlayerTickEvent;

/**
 * What the sleeves hold, on the server. A creature leaves the world and is saved with the caster in one go; it only leaves the sleeve once
 * it is in the world again: when there is no room for it, it stays. A player never leaves the world, see {@link SleeveStay}.
 */
public final class SleeveHolds {
    /** Ticks between two looks for some room, when what has to come out cannot. */
    private static final int AGAIN = 20;
    private static final long NOBODY = Long.MIN_VALUE;
    /** Monsters this near forget whom the sleeve swallows, in blocks. */
    private static final double FORGET = 32;

    /** The players in a sleeve, by who swallowed them. */
    private static final Map<ServerPlayer, Guest> GUESTS = new WeakHashMap<>();

    private record Guest(ServerPlayer body, long until) {
    }

    private SleeveHolds() {
    }

    // ------------------------------------------------------------------ in

    /** Whether someone is in a sleeve. On both sides. */
    public static boolean isIn(Entity entity) {
        return entity instanceof Player && entity.hasData(CTDAttachments.IN_SLEEVE);
    }

    /** Whether the game lets it be kept. A player who can then resists the next ones: to ask last. */
    static boolean canTake(ServerPlayer caster, LivingEntity target, UniverseSleeve effect) {
        if (caster.hasData(CTDAttachments.SLEEVE_FULL) || !target.isAlive()) {
            return false;
        }
        return target instanceof ServerPlayer ? Resistance.overcome(target, effect.players().stay(), effect.players().resist())
                : target.getType().canSerialize();
    }

    static void take(ServerPlayer caster, LivingEntity target, UniverseSleeve effect) {
        long now = caster.level().getGameTime();
        if (target instanceof ServerPlayer player) {
            int stay = effect.players().stay();
            GUESTS.put(caster, new Guest(player, now + stay));
            player.setDeltaMovement(Vec3.ZERO);
            player.addEffect(new MobEffectInstance(CTDMobEffects.STUNNED, stay, 0, true, false, false));
            player.setData(CTDAttachments.IN_SLEEVE, new SleeveStay(caster.getUUID(), stay));
            player.level().getEntitiesOfClass(Mob.class, player.getBoundingBox().inflate(FORGET), mob -> mob.getTarget() == player).forEach(mob -> mob.setTarget(null));
        } else {
            CompoundTag body = new CompoundTag();
            if (!target.save(body)) {
                return;
            }
            caster.setData(CTDAttachments.SLEEVE, new SleeveKeep(body, now + effect.keeps()));
            target.discard();
        }
        caster.setData(CTDAttachments.SLEEVE_FULL, true);
    }

    // ------------------------------------------------------------------ out, because its owner wants

    static void release(ServerPlayer caster, UniverseSleeve effect) {
        Guest guest = GUESTS.get(caster);
        if (guest != null) {
            letGo(caster, guest, SleeveExit.ahead(caster, guest.body(), effect.out().distance()));
            return;
        }
        SleeveKeep kept = caster.getExistingData(CTDAttachments.SLEEVE).orElse(null);
        LivingEntity body = kept == null ? null : wake(caster.serverLevel(), kept, caster.position());
        if (body == null) {
            empty(caster);
            return;
        }
        Vec3 place = SleeveExit.ahead(caster, body, effect.out().distance()).orElse(null);
        if (place == null || SleeveExit.isForeign(caster, place)) {
            caster.displayClientMessage(Component.translatable("message.ctdmod.universe_sleeve." + (place == null ? "no_room" : "foreign")), true);
            return;
        }
        body.addEffect(new MobEffectInstance(CTDMobEffects.STUNNED, effect.out().stun(), 0, true, false, true));
        put(caster, caster.serverLevel(), body, place, effect.out().stun());
    }

    // ------------------------------------------------------------------ out, whatever its owner wants

    /** All that is in a sleeve comes out where its owner is. What finds no room stays with them, and tries again later. */
    private static void open(ServerPlayer caster, ServerLevel level) {
        Guest guest = GUESTS.get(caster);
        if (guest != null) {
            letGo(caster, guest, SleeveExit.near(level, caster.position(), guest.body(), place -> !Relocation.isBarred(guest.body(), place)));
        }
        caster.getExistingData(CTDAttachments.SLEEVE).ifPresent(kept -> {
            LivingEntity body = wake(level, kept, caster.position());
            if (body == null) {
                empty(caster);
            } else {
                SleeveExit.near(level, caster.position(), body, place -> true).ifPresent(place -> put(caster, level, body, place, 0));
            }
        });
    }

    /** What was kept, not in the world yet. Nothing if the game does not know it any more. */
    @Nullable
    private static LivingEntity wake(ServerLevel level, SleeveKeep kept, Vec3 at) {
        if (kept.isNothing() || !(EntityType.loadEntityRecursive(kept.body().copy(), level, entity -> entity) instanceof LivingEntity body)) {
            return null;
        }
        body.moveTo(at.x, at.y, at.z);
        return body;
    }

    /** Back in the world, and only then out of the sleeve. */
    private static void put(ServerPlayer caster, ServerLevel level, LivingEntity body, Vec3 place, int stun) {
        float yaw = caster.getYRot() + 180;
        body.moveTo(place.x, place.y, place.z, yaw, 0);
        body.setYHeadRot(yaw);
        body.setYBodyRot(yaw);
        body.setDeltaMovement(Vec3.ZERO);
        body.resetFallDistance();
        // after a crash the world may still have it
        if (level.getEntity(body.getUUID()) == null && !level.addFreshEntity(body)) {
            return;
        }
        empty(caster);
        SleevePayload.send(caster, SleevePayload.Moment.RELEASED, body, stun);
        level.playSound(null, place.x, place.y + 1, place.z, SoundEvents.CHORUS_FRUIT_TELEPORT, caster.getSoundSource(), 0.8f, 0.9f);
    }

    /** @param place where they come out; without one, where they never left */
    private static void letGo(ServerPlayer caster, Guest guest, Optional<Vec3> place) {
        ServerPlayer body = guest.body();
        GUESTS.remove(caster);
        caster.removeData(CTDAttachments.SLEEVE_FULL);
        boolean isThere = !body.isRemoved() && body.isAlive() && body.level() == caster.level();
        free(body);
        if (isThere) {
            place.ifPresent(to -> body.teleportTo(to.x, to.y, to.z));
            SleevePayload.send(caster, SleevePayload.Moment.RELEASED, body);
            UniverseSleeve.sound(body, SoundEvents.CHORUS_FRUIT_TELEPORT, 0.8f, 0.9f);
        }
    }

    private static void free(ServerPlayer body) {
        body.removeData(CTDAttachments.IN_SLEEVE);
        body.removeEffect(CTDMobEffects.STUNNED);
        body.setDeltaMovement(Vec3.ZERO);
        body.resetFallDistance();
    }

    private static void empty(ServerPlayer caster) {
        caster.removeData(CTDAttachments.SLEEVE);
        caster.removeData(CTDAttachments.SLEEVE_FULL);
    }

    // ------------------------------------------------------------------ time, and all that can happen meanwhile

    private static void tick(ServerPlayer player) {
        long now = player.level().getGameTime();
        if (player.hasData(CTDAttachments.SLEEVE_FULL)) {
            Guest guest = GUESTS.get(player);
            SleeveKeep kept = player.getExistingData(CTDAttachments.SLEEVE).orElse(null);
            if (guest != null && now >= guest.until() || kept != null && now >= kept.until() && (now - kept.until()) % AGAIN == 0) {
                open(player, player.serverLevel());
            }
        }
        if (player.hasData(CTDAttachments.IN_SLEEVE)) {
            long left = GUESTS.values().stream().filter(guest -> guest.body() == player).mapToLong(guest -> guest.until() - now).findFirst().orElse(NOBODY);
            if (left == NOBODY) {
                free(player);
            } else if (left > 0 && !player.hasEffect(CTDMobEffects.STUNNED)) {
                // nothing wakes them before their time
                player.addEffect(new MobEffectInstance(CTDMobEffects.STUNNED, (int) left, 0, true, false, false));
            }
        }
    }

    /** Someone leaves, dies, or goes to another dimension: what they hold comes out, and so do they. */
    private static void leaves(ServerPlayer player, ServerLevel level) {
        if (player.hasData(CTDAttachments.SLEEVE_FULL)) {
            open(player, level);
        }
        if (player.hasData(CTDAttachments.IN_SLEEVE)) {
            List.copyOf(GUESTS.entrySet()).stream().filter(entry -> entry.getValue().body() == player)
                    .forEach(entry -> letGo(entry.getKey(), entry.getValue(), Optional.empty()));
        }
    }

    /** Something may still be in it: the server stopped at once, or there was no room. */
    private static void comesBack(ServerPlayer player) {
        SleeveKeep kept = player.getExistingData(CTDAttachments.SLEEVE).orElse(null);
        if (kept == null) {
            player.removeData(CTDAttachments.SLEEVE_FULL);
            return;
        }
        player.setData(CTDAttachments.SLEEVE_FULL, true);
        int longest = skill(player).map(UniverseSleeve::keeps).orElse(0);
        if (longest == 0) {
            // the skill is gone: nothing else could take it out
            player.setData(CTDAttachments.SLEEVE, new SleeveKeep(kept.body(), player.level().getGameTime()));
            open(player, player.serverLevel());
        } else {
            player.setData(CTDAttachments.SLEEVE, new SleeveKeep(kept.body(), Math.min(kept.until(), player.level().getGameTime() + longest)));
        }
    }

    /** The one they know, if it still exists. */
    private static Optional<UniverseSleeve> skill(ServerPlayer player) {
        PlayerSkills known = SkillKnowledge.of(player);
        return known.learned().keySet().stream().flatMap(id -> Skills.get(player.registryAccess(), id).stream())
                .filter(skill -> skill.effect() instanceof UniverseSleeve).map(skill -> (UniverseSleeve) skill.effect()).findFirst();
    }

    @EventBusSubscriber(modid = CTDMod.MODID)
    static final class Events {
        private Events() {
        }

        @SubscribeEvent
        static void onTick(PlayerTickEvent.Post event) {
            if (event.getEntity() instanceof ServerPlayer player) {
                tick(player);
            }
        }

        /** Before the game saves them. */
        @SubscribeEvent
        static void onLogOut(PlayerEvent.PlayerLoggedOutEvent event) {
            if (event.getEntity() instanceof ServerPlayer player) {
                leaves(player, player.serverLevel());
            }
        }

        /** Before the game saves the world. */
        @SubscribeEvent
        static void onStop(ServerStoppingEvent event) {
            event.getServer().getPlayerList().getPlayers().forEach(player -> leaves(player, player.serverLevel()));
        }

        @SubscribeEvent(priority = EventPriority.LOWEST)
        static void onDeath(LivingDeathEvent event) {
            if (!event.isCanceled() && event.getEntity() instanceof ServerPlayer player) {
                leaves(player, player.serverLevel());
            }
        }

        /** To another dimension: they are still at their place in the one they leave. */
        @SubscribeEvent
        static void onLeave(EntityLeaveLevelEvent event) {
            if (event.getEntity() instanceof ServerPlayer player && event.getLevel() instanceof ServerLevel level) {
                leaves(player, level);
            }
        }

        @SubscribeEvent
        static void onLogIn(PlayerEvent.PlayerLoggedInEvent event) {
            if (event.getEntity() instanceof ServerPlayer player) {
                comesBack(player);
            }
        }

        @SubscribeEvent
        static void onRespawn(PlayerEvent.PlayerRespawnEvent event) {
            if (event.getEntity() instanceof ServerPlayer player) {
                comesBack(player);
            }
        }

        /** Before the fight judges the blow. */
        @SubscribeEvent(priority = EventPriority.HIGHEST)
        static void onDamage(LivingIncomingDamageEvent event) {
            if (isIn(event.getEntity()) && !event.getSource().is(DamageTypeTags.BYPASSES_INVULNERABILITY)) {
                event.setCanceled(true);
            }
        }

        @SubscribeEvent
        static void onProjectile(ProjectileImpactEvent event) {
            if (event.getRayTraceResult() instanceof EntityHitResult hit && isIn(hit.getEntity())) {
                event.setCanceled(true);
            }
        }

        @SubscribeEvent
        static void onTarget(LivingChangeTargetEvent event) {
            if (event.getNewAboutToBeSetTarget() != null && isIn(event.getNewAboutToBeSetTarget())) {
                event.setCanceled(true);
            }
        }
    }
}
