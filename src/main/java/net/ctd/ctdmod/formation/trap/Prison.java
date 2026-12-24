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
import net.ctd.ctdmod.formation.FormationFriends;
import net.ctd.ctdmod.formation.FormationRunner;
import net.ctd.ctdmod.formation.FormationShape;
import net.ctd.ctdmod.formation.effect.FormationTicker;
import net.ctd.ctdmod.formation.effect.Grounding;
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

/** Keeps the prisoners of a running {@link PrisonEffect} in its zone until their time is over. */
final class Prison implements FormationTicker {
    private static final String MESSAGE = "message.ctdmod.formation.prison.";
    private static final String TAG_READY_TIME = "PrisonReadyTime";
    /** Who is farther than this out of the zone was taken away by something stronger. */
    private static final double LOST_DISTANCE = 10;

    private final ActiveFormation formation;
    /** What the prisoners were read from. */
    @Nullable
    private CompoundTag known;
    private List<Prisoner> prisoners = List.of();
    private final Map<UUID, Vec3> lastPlaces = new HashMap<>();
    /** Those who are in the world. */
    private final Set<LivingEntity> holding = new HashSet<>();
    private final Grounding grounding = new Grounding();

    Prison(ActiveFormation formation) {
        this.formation = formation;
    }

    /** When it can be used again. Also known on the client. */
    static long readyTime(ActiveFormation formation) {
        return formation.effectData().getLong(TAG_READY_TIME);
    }

    // LOCKING UP

    static void lockUp(ActiveFormation formation, PrisonEffect effect, ServerPlayer owner) {
        long now = formation.level().getGameTime();
        long left = readyTime(formation) - now;
        if (left > 0) {
            FormationRunner.tell(owner, Component.translatable(MESSAGE + "recharging",
                    Mth.positiveCeilDiv((int) left, PrisonEffect.TICKS_PER_SECOND)));
            return;
        }
        List<LivingEntity> enemies = FormationFriends.enemiesIn(formation);
        if (enemies.isEmpty()) {
            FormationRunner.tell(owner, Component.translatable(MESSAGE + "nobody"));
            return;
        }
        List<Prisoner> prisoners = new ArrayList<>(Prisoner.listOf(formation));
        for (LivingEntity enemy : enemies) {
            int ticks = effect.ticksFor(formation, enemy);
            prisoners.removeIf(prisoner -> prisoner.id().equals(enemy.getUUID()));
            prisoners.add(new Prisoner(enemy.getUUID(), enemy instanceof Player, false, now + ticks));
            hold(formation, enemy);
            if (enemy instanceof ServerPlayer player) {
                FormationRunner.tell(player, Component.translatable(MESSAGE + "locked_up",
                        Mth.positiveCeilDiv(ticks, PrisonEffect.TICKS_PER_SECOND)));
            }
        }
        CompoundTag data = formation.effectData().copy();
        Prisoner.save(data, prisoners);
        data.putLong(TAG_READY_TIME, now + effect.rechargeTicks(formation));
        formation.setEffectData(data);
        formation.level().playSound(null, formation.shape().core(), SoundEvents.IRON_DOOR_CLOSE, SoundSource.BLOCKS);
        FormationRunner.tell(owner, Component.translatable(MESSAGE + "closed", enemies.size()));
        formation.onUsed();
    }

    private static void hold(ActiveFormation formation, LivingEntity enemy) {
        FormationShape zone = formation.shape();
        enemy.setData(CTDAttachments.CONFINEMENT, new Confinement(zone.core(), zone.radius()));
    }

    // HOLDING

    @Override
    public void tick(ServerLevel level) {
        if (known != formation.effectData()) {
            known = formation.effectData();
            prisoners = Prisoner.listOf(formation);
        }
        holding.clear();
        if (prisoners.isEmpty()) {
            return;
        }
        List<Prisoner> held = new ArrayList<>();
        for (Prisoner prisoner : prisoners) {
            Prisoner still = keep(level, prisoner);
            if (still != null) {
                held.add(still);
            } else {
                lastPlaces.remove(prisoner.id());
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
        holding.forEach(entity -> entity.removeData(CTDAttachments.CONFINEMENT));
    }
}
