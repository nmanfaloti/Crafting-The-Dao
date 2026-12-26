package net.ctd.ctdmod.formation.phantom;

import java.util.HashSet;
import java.util.Optional;
import java.util.Set;

import net.ctd.ctdmod.formation.ActiveFormation;
import net.ctd.ctdmod.formation.FormationFriends;
import net.ctd.ctdmod.formation.effect.FormationSight;
import net.ctd.ctdmod.formation.effect.FormationTicker;
import net.ctd.ctdmod.formation.effect.RuneInvisibility;
import net.ctd.ctdmod.formation.rune.effect.HideFriendsEffect;
import net.ctd.ctdmod.formation.rune.effect.HighlightVisitorsEffect;
import net.minecraft.SharedConstants;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.LivingEntity;

/** Follows a running {@link PhantomWallEffect}: who places its blocks, who comes, and what its runes do to them. */
final class PhantomWall implements FormationTicker {
    /** Ticks between two looks at the blocks and at who is there. */
    private static final int CHECK_INTERVAL = 20;
    /** Ticks between two looks at who enters or leaves the zone. */
    private static final int ENTITY_INTERVAL = 5;
    /** How long the second click that removes all the blocks is waited for. */
    private static final int CLEAR_TICKS = 100;

    private final ActiveFormation formation;
    private final PhantomWallEffect effect;
    /** Those in the zone, while runes need it. */
    private Optional<Set<LivingEntity>> inside = Optional.empty();
    private boolean started;
    private long nextLesson;
    /** Since when the second click is waited for, if it is. */
    private long clearingSince;

    PhantomWall(ActiveFormation formation, PhantomWallEffect effect) {
        this.formation = formation;
        this.effect = effect;
    }

    @Override
    public void tick(ServerLevel level) {
        if (!started) {
            started = true;
            stopPlacing();
        }
        long time = level.getGameTime();
        if (time % CHECK_INTERVAL == 0) {
            PhantomPlacing.check(formation, effect);
            PhantomPlacing.forgetCovered(formation);
            teach(level, time);
        }
        followClearing(time);
        if (time % ENTITY_INTERVAL == 0) {
            followVisitors();
        }
    }

    /** The owner has to ask it again after the formation stopped, or the server did. */
    private void stopPlacing() {
        PhantomBlocks data = PhantomBlocks.of(formation);
        if (data.placer().isPresent()) {
            data.placedBy(Optional.empty()).saveTo(formation);
        }
    }

    private void followClearing(long time) {
        PhantomBlocks data = PhantomBlocks.of(formation);
        if (!data.clearing()) {
            clearingSince = time;
        } else if (time - clearingSince > CLEAR_TICKS) {
            data.clearing(false).saveTo(formation);
        }
    }

    /** The owner learns from the strangers who come close to the wall. */
    private void teach(ServerLevel level, long time) {
        if (time >= nextLesson && !effect.shownBy(formation).isEmpty() && level.players().stream()
                .anyMatch(player -> formation.shape().isNear(player.getBoundingBox(), effect.noticeRange())
                        && FormationFriends.isIntruder(formation, player))) {
            nextLesson = time + effect.noticeTicks();
            formation.onUsed();
        }
    }

    // RUNES

    private void followVisitors() {
        boolean needed = formation.runes().effects(HighlightVisitorsEffect.class).findAny().isPresent()
                || formation.runes().effects(HideFriendsEffect.class).findAny().isPresent();
        if (!needed) {
            inside = Optional.empty();
            return;
        }
        Set<LivingEntity> present =
                new HashSet<>(FormationFriends.livingIn(formation, formation.shape(), LivingEntity::isAlive));
        // Those already there when the rune is added did not enter
        inside.ifPresent(before -> {
            present.stream().filter(entity -> !before.contains(entity)).forEach(this::onEnter);
            before.stream().filter(entity -> !present.contains(entity)).forEach(this::onLeave);
        });
        inside = Optional.of(present);
    }

    private void onEnter(LivingEntity entity) {
        if (FormationFriends.isEnemy(formation, entity)) {
            formation.runes().effects(HighlightVisitorsEffect.class).forEach(rune -> FormationSight.highlight(
                    formation, entity, ticks(rune.effect().seconds() * rune.strength())));
        }
    }

    private void onLeave(LivingEntity entity) {
        if (entity instanceof ServerPlayer player && player.isAlive() && player.level() == formation.level()
                && FormationFriends.isFriend(formation, player)) {
            formation.runes().effects(HideFriendsEffect.class).forEach(rune -> RuneInvisibility.hide(player,
                    ticks(rune.effect().seconds() * rune.strength())));
        }
    }

    private static int ticks(float seconds) {
        return Math.round(seconds * SharedConstants.TICKS_PER_SECOND);
    }
}
