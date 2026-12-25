package net.ctd.ctdmod.formation.teleportation;

import java.util.Map;
import java.util.Optional;
import java.util.UUID;

import net.ctd.ctdmod.formation.ActiveFormation;
import net.ctd.ctdmod.formation.Cooldowns;
import net.ctd.ctdmod.formation.FormationRunner;
import net.ctd.ctdmod.formation.effect.TeleportationEffect;
import net.ctd.ctdmod.formation.rune.effect.RiftOpeningEffect;
import net.ctd.ctdmod.network.RiftPayload;
import net.minecraft.core.BlockPos;
import net.minecraft.core.GlobalPos;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.phys.Vec3;

/**
 * One opening of a rift between two linked formations: first waits for the arrival to be loaded, then lets travellers
 * through in both directions until it closes.
 */
final class SpatialRift {
    /** Ticks before travellers can go in, while the rift widens. */
    private static final String LESSON = "rift_lesson";
    private static final int WIDENING_TICKS = 20;
    /** How long the arrival may take to load. */
    private static final int MAX_LOADING_TICKS = 20 * 30;
    /** Strength of the push that keeps someone out. */
    private static final double PUSH = 0.45;
    private static final double PUSH_UP = 0.1;

    private final UUID frequency;
    private final ServerPlayer opener;
    private final TeleportationEffect effect;
    private final RiftPassage passage;
    private final int openTicks;
    private final RiftSide start;
    private final RiftSide end;
    private boolean open;
    private boolean closed;
    /** Ticks since it opened, or since it started to load the arrival. */
    private int age;
    private int travelers;

    /** @param formation where it is opened: its runes count as they are now, for all who go through */
    SpatialRift(UUID frequency, ServerPlayer opener, TeleportationEffect effect, ActiveFormation formation,
            RiftSide start, RiftSide end) {
        this.frequency = frequency;
        this.opener = opener;
        this.effect = effect;
        this.passage = RiftPassage.of(formation, effect);
        this.openTicks = effect.openTicksOf(formation);
        this.start = start;
        this.end = end;
        start.keepLoaded();
        end.keepLoaded();
    }

    UUID frequency() {
        return frequency;
    }

    int cooldown() {
        return effect.cooldownTicks();
    }

    /** Whether one of its two ends is there. */
    boolean isAt(GlobalPos place) {
        return start.isAt(place) || end.isAt(place);
    }

    /** Whether travellers can see it, and not only waiting for the arrival. */
    boolean isOpen() {
        return open;
    }

    boolean isClosed() {
        return closed;
    }

    void onBlockChanged(ServerLevel level, BlockPos pos) {
        start.onBlockChanged(level, pos);
        end.onBlockChanged(level, pos);
    }

    void tick() {
        age++;
        if (open) {
            tickOpen();
        } else {
            tickLoading();
        }
    }

    // OPENING

    private void tickLoading() {
        if (!start.isLoaded() || !end.isLoaded()) {
            if (age > MAX_LOADING_TICKS) {
                fail("not_loaded");
            }
            return;
        }
        Optional<FormationRunner> departure = start.formation();
        Optional<FormationRunner> arrival = end.formation();
        if (departure.isEmpty() || !departure.get().isActive()) {
            close();
            return;
        }
        Optional<SpatialLink> link = arrival.map(SpatialLinks::of).flatMap(links -> links.find(frequency));
        if (link.isEmpty()) {
            SpatialLinks.of(departure.get()).losing(frequency).saveTo(departure.get());
            fail(arrival.isEmpty() ? "arrival_lost" : "arrival_relinked");
            return;
        }
        if (!arrival.get().isActive()) {
            fail("arrival_off");
            return;
        }
        Optional<SpatialLink> startLink = SpatialLinks.of(departure.get()).find(frequency);
        if (startLink.isEmpty()) {
            close(); // Taken away while the arrival was loading
            return;
        }
        start.place(startLink.get());
        end.place(link.get());
        if (RiftArrival.find(end.level(), end.plane(), EntityType.PLAYER.getDimensions(), 1, 0, 0).isEmpty()) {
            fail("arrival_blocked");
            return;
        }
        open = true;
        age = 0;
        start.ignorePresent();
        end.ignorePresent();
        playSound(SoundEvents.END_PORTAL_FRAME_FILL);
        departure.get().runes().effects(RiftOpeningEffect.class).forEach(applied -> applied.effect()
                .onOpening(departure.get(), end.level(), end.plane().base(), applied.strength()));
    }

    private void fail(String reason) {
        FormationRunner.tell(opener, SpatialLinker.message(reason));
        close();
    }

    // OPEN

    private void tickOpen() {
        boolean loaded = start.isLoaded() && end.isLoaded();
        if (!loaded || age > openTicks || !isRunning(start) || !isRunning(end)) {
            close();
            return;
        }
        if (age > WIDENING_TICKS) {
            letThrough(start, end);
            letThrough(end, start);
        }
        if (!closed) {
            start.show(end, age, effect.maxSeenCreatures());
            end.show(start, age, effect.maxSeenCreatures());
        }
    }

    /** Whether the formation of a side still runs with this link. */
    private boolean isRunning(RiftSide side) {
        return side.formation().filter(FormationRunner::isActive)
                .filter(formation -> SpatialLinks.of(formation).find(frequency).isPresent()).isPresent();
    }

    private void letThrough(RiftSide from, RiftSide to) {
        for (Map.Entry<Entity, Vec3> entering : from.findEntering().entrySet()) {
            if (closed) {
                return;
            }
            Entity traveler = entering.getKey();
            int players = RiftPassage.playersOf(traveler).size();
            Optional<Component> refusal = passage.refusal(traveler, from.formation().orElseThrow());
            if (refusal.isEmpty() && !passage.travel(traveler, entering.getValue(), from, to)) {
                refusal = Optional.of(SpatialLinker.message("arrival_blocked"));
            }
            if (refusal.isPresent()) {
                pushBack(traveler, entering.getValue(), from.plane(), refusal.get());
            } else {
                onTravel(players);
            }
        }
    }

    private void onTravel(int players) {
        if (travelers == 0) {
            start.formation().ifPresent(this::teachOwner);
        }
        travelers += Math.max(players, 1);
        start.announce(end, RiftPayload.Event.CROSSED);
        end.announce(start, RiftPayload.Event.CROSSED);
        playSound(SoundEvents.ENDERMAN_TELEPORT);
        if (passage.power().travelers().filter(limit -> travelers >= limit).isPresent()) {
            close();
        }
    }

    /** Gives its XP to the owner, but not for each rift: opening many of them would teach too fast. */
    private void teachOwner(FormationRunner formation) {
        formation.onlineOwner().filter(owner -> Cooldowns.start(owner, LESSON, effect.xpIntervalTicks()))
                .ifPresent(owner -> formation.teachOwner(effect.xpPerOpening()));
    }

    private static void pushBack(Entity traveler, Vec3 previous, RiftPlane rift, Component reason) {
        double side = rift.ahead(previous) > 0 ? 1 : -1;
        Vec3 push = Vec3.atLowerCornerOf(rift.facing().getNormal()).scale(side * PUSH);
        traveler.setDeltaMovement(push.x, PUSH_UP, push.z);
        traveler.hurtMarked = true;
        RiftPassage.playersOf(traveler).forEach(player -> FormationRunner.tell(player, reason));
    }

    // CLOSING

    void close() {
        if (closed) {
            return;
        }
        closed = true;
        if (open) {
            start.announce(end, RiftPayload.Event.CLOSE);
            end.announce(start, RiftPayload.Event.CLOSE);
            playSound(SoundEvents.RESPAWN_ANCHOR_DEPLETE.value());
        }
        start.release();
        end.release();
    }

    private void playSound(SoundEvent sound) {
        for (RiftSide side : new RiftSide[] {start, end}) {
            Vec3 place = side.plane().base();
            side.level().playSound(null, place.x, place.y, place.z, sound, SoundSource.BLOCKS, 1, 1);
        }
    }
}
