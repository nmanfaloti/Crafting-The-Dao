package net.ctd.ctdmod.formation.trap;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.UUID;

import org.jetbrains.annotations.Nullable;

import net.ctd.ctdmod.data.CTDAttachments;
import net.ctd.ctdmod.formation.ActiveFormation;
import net.ctd.ctdmod.formation.Cooldowns;
import net.ctd.ctdmod.formation.FormationFriends;
import net.ctd.ctdmod.formation.FormationRunner;
import net.ctd.ctdmod.formation.FormationShape;
import net.ctd.ctdmod.formation.effect.FormationTicker;
import net.ctd.ctdmod.formation.effect.Grounding;
import net.ctd.ctdmod.formation.effect.OwnerAlert;
import net.ctd.ctdmod.formation.rune.effect.GroundPrisonersEffect;
import net.ctd.ctdmod.formation.rune.effect.HurtAtWallEffect;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.phys.Vec3;

/**
 * Locks up the enemies who enter the zone of a running {@link PrisonEffect}, and keeps them there until their time is
 * over.
 */
final class Prison implements FormationTicker {
    private static final String MESSAGE = "message.ctdmod.formation.prison.";
    private static final String RESPITE = "prison_respite";
    /** Ticks between two looks at who entered. */
    private static final int CAPTURE_INTERVAL = 10;
    /** An enemy is locked up once this far inside, in blocks: the walls must not close on them. */
    private static final double CAPTURE_DEPTH = 1;
    /** Who is farther than this out of the zone was taken away by something stronger. */
    private static final double LOST_DISTANCE = 10;

    private final ActiveFormation formation;
    private final PrisonEffect effect;
    /** What the prisoners were read from. */
    @Nullable
    private CompoundTag known;
    private List<Prisoner> prisoners = List.of();
    private final Map<UUID, Vec3> lastPlaces = new HashMap<>();
    /** Those who are in the world. */
    private final Set<LivingEntity> holding = new HashSet<>();
    private final Grounding grounding = new Grounding();
    private boolean stopped;

    Prison(ActiveFormation formation, PrisonEffect effect) {
        this.formation = formation;
        this.effect = effect;
    }

    // LOCKING UP

    /** Adds the enemies who came in to the prisoners. Each one has a price, and the formation may stop without it. */
    private void capture(ServerLevel level, List<Prisoner> held) {
        int before = held.size();
        for (LivingEntity enemy : FormationFriends.enemiesIn(formation)) {
            if (held.size() >= effect.maxPrisoners()) {
                break;
            }
            if (!canHold(enemy)) {
                continue;
            }
            formation.useEnergy(effect.captureTicksFor(formation));
            if (stopped) {
                return;
            }
            held.add(lockUp(level, enemy));
        }
        if (held.size() > before) {
            level.playSound(null, formation.shape().core(), SoundEvents.IRON_DOOR_CLOSE, SoundSource.BLOCKS);
            formation.onUsed();
        }
    }

    /** Without a pause between two times, or with several prisons, a player could be held for ever. */
    private boolean canHold(LivingEntity enemy) {
        return formation.shape().containsDeeply(enemy.position(), CAPTURE_DEPTH)
                && !enemy.hasData(CTDAttachments.CONFINEMENT) && !Cooldowns.isRunning(enemy, RESPITE);
    }

    private Prisoner lockUp(ServerLevel level, LivingEntity enemy) {
        int ticks = effect.ticksFor(formation, enemy);
        hold(formation, enemy);
        holding.add(enemy);
        lastPlaces.put(enemy.getUUID(), enemy.position());
        if (enemy instanceof ServerPlayer player) {
            FormationRunner.tell(player, Component.translatable(MESSAGE + "locked_up",
                    Mth.positiveCeilDiv(ticks, PrisonEffect.TICKS_PER_SECOND)));
            OwnerAlert.tell(formation, player, MESSAGE + "captured");
        }
        return new Prisoner(enemy.getUUID(), enemy instanceof Player, false, level.getGameTime() + ticks);
    }

    private static void hold(ActiveFormation formation, LivingEntity enemy) {
        FormationShape zone = formation.shape();
        enemy.setData(CTDAttachments.CONFINEMENT, new Confinement(zone.core(), zone.blockReach(),
                zone.height()));
    }

    // HOLDING

    @Override
    public void tick(ServerLevel level) {
        if (known != formation.effectData()) {
            known = formation.effectData();
            prisoners = Prisoner.listOf(formation);
        }
        holding.clear();
        List<Prisoner> held = new ArrayList<>();
        for (Prisoner prisoner : prisoners) {
            Prisoner still = keep(level, prisoner);
            if (still != null) {
                held.add(still);
            } else {
                lastPlaces.remove(prisoner.id());
            }
        }
        // Those whose time is just over do not have to wait
        if (held.size() < prisoners.size() || level.getGameTime() % CAPTURE_INTERVAL == 0) {
            capture(level, held);
            if (stopped) {
                return;
            }
        }
        if (!held.equals(prisoners)) {
            Prisoner.saveTo(formation, held);
        }
        useRunes();
    }

    private void useRunes() {
        if (formation.runes().effects(GroundPrisonersEffect.class).findAny().isPresent()) {
            grounding.tick(holding);
        }
        formation.runes().effects(HurtAtWallEffect.class).forEach(applied -> holding.stream()
                .filter(Prison::touchesWall)
                .forEach(prisoner -> applied.effect().onTouch(formation, prisoner, applied.strength())));
    }

    private static boolean touchesWall(LivingEntity prisoner) {
        return Confinement.around(prisoner).filter(walls -> walls.isTouchedBy(prisoner)).isPresent();
    }

    /** Keeps a prisoner in the zone. Returns them as they are now, or {@code null} if they are free. */
    @Nullable
    private Prisoner keep(ServerLevel level, Prisoner prisoner) {
        long now = level.getGameTime();
        if (!(level.getEntity(prisoner.id()) instanceof LivingEntity entity)) {
            return keepMissing(level, prisoner, now);
        }
        Prisoner present = prisoner.back(now);
        boolean untouchable = entity instanceof Player player && (player.isCreative() || player.isSpectator());
        if (!present.isHeldAt(now) || !entity.isAlive() || untouchable) {
            if (entity instanceof Player) {
                Cooldowns.start(entity, RESPITE, effect.respiteSeconds() * PrisonEffect.TICKS_PER_SECOND);
            }
            free(entity);
            return null;
        }
        Vec3 place = entity.position();
        boolean inside = formation.shape().contains(place);
        if (inside) {
            holding.add(entity);
            lastPlaces.put(prisoner.id(), place);
            if (!entity.hasData(CTDAttachments.CONFINEMENT)) {
                hold(formation, entity); // Back in the game, or the formation was just loaded
            }
            return present;
        }
        if (!isMine(entity)) {
            return entity.hasData(CTDAttachments.CONFINEMENT) ? present : null; // Another prison may hold them
        }
        Vec3 last = lastPlaces.get(prisoner.id());
        if (last == null || !last.closerThan(place, LOST_DISTANCE)) {
            free(entity);
            return null;
        }
        holding.add(entity);
        entity.stopRiding();
        entity.teleportTo(last.x, last.y, last.z); // Something pushed them through the wall
        return present;
    }

    @Nullable
    private static Prisoner keepMissing(ServerLevel level, Prisoner prisoner, long now) {
        if (!prisoner.player()) {
            return prisoner.isHeldAt(now) ? prisoner : null;
        }
        ServerPlayer elsewhere = level.getServer().getPlayerList().getPlayer(prisoner.id());
        if (elsewhere != null) {
            elsewhere.removeData(CTDAttachments.CONFINEMENT); // In another dimension
            return null;
        }
        return prisoner.leaving(now);
    }

    private boolean isMine(LivingEntity entity) {
        return entity.getExistingData(CTDAttachments.CONFINEMENT)
                .filter(confinement -> confinement.core().equals(formation.shape().core())).isPresent();
    }

    private void free(LivingEntity entity) {
        if (isMine(entity)) {
            entity.removeData(CTDAttachments.CONFINEMENT);
            if (entity instanceof ServerPlayer player && player.isAlive()) {
                FormationRunner.tell(player, Component.translatable(MESSAGE + "free"));
            }
        }
    }

    /** Lets a prisoner out before the end. */
    static void release(ActiveFormation formation, LivingEntity entity) {
        entity.removeData(CTDAttachments.CONFINEMENT);
        Prisoner.remove(formation, entity.getUUID());
    }

    /** Stops the time of a player who leaves the game. */
    static void onLeaving(ActiveFormation formation, ServerPlayer player) {
        long now = player.level().getGameTime();
        Prisoner.saveTo(formation, Prisoner.listOf(formation).stream()
                .map(one -> one.id().equals(player.getUUID()) ? one.leaving(now) : one).toList());
    }

    @Override
    public void stop() {
        stopped = true;
        holding.forEach(entity -> entity.removeData(CTDAttachments.CONFINEMENT));
    }
}
