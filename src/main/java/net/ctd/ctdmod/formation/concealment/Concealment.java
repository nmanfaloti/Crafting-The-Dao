package net.ctd.ctdmod.formation.concealment;

import java.util.ArrayDeque;
import java.util.Comparator;
import java.util.Deque;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.Set;
import java.util.UUID;
import java.util.function.BiConsumer;
import java.util.function.Consumer;

import org.jetbrains.annotations.Nullable;

import net.ctd.ctdmod.formation.ActiveFormation;
import net.ctd.ctdmod.formation.FormationFriends;
import net.ctd.ctdmod.formation.MonsterAttention;
import net.ctd.ctdmod.formation.effect.FormationSight;
import net.ctd.ctdmod.formation.effect.FormationTicker;
import net.ctd.ctdmod.formation.rune.RuneValues;
import net.ctd.ctdmod.formation.rune.effect.GrowIllusionEffect;
import net.ctd.ctdmod.formation.rune.effect.HideFriendsEffect;
import net.ctd.ctdmod.formation.rune.effect.HighlightVisitorsEffect;
import net.ctd.ctdmod.formation.rune.effect.RuneEffect;
import net.ctd.ctdmod.mixin.ChunkMapAccessor;
import net.ctd.ctdmod.mixin.PlayerChunkSenderAccessor;
import net.ctd.ctdmod.mixin.TrackedEntityAccessor;
import net.minecraft.core.BlockPos;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.protocol.game.ClientboundLightUpdatePacket;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.level.ChunkPos;
import net.minecraft.world.level.chunk.LevelChunk;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;

/**
 * The zone hidden by a running {@link ConcealmentEffect}, and who sees it. Friends always do; strangers only while they
 * are in it. {@link ConcealedMessages} changes what the game tells the others.
 */
final class Concealment implements FormationTicker {
    private static final String TAG_HEIGHT = "HiddenHeight";
    private static final String TAG_PLANTS = "HiddenPlants";
    /** Ticks between two looks at what changes seldom: the runes, and who is a friend. */
    private static final int CHECK_INTERVAL = 20;
    /** Ticks between two looks at the entities of the zone. */
    private static final int ENTITY_INTERVAL = 2;
    /** This close to the zone is touching it. */
    private static final double CONTACT = 0.5;
    /** Who comes fast sees the zone this many ticks before touching it, as the message takes some time. */
    private static final int TICKS_AHEAD = 5;
    /** A longer move in one tick is a teleportation. */
    private static final double MAX_MOVE = 8;
    /** The light around is computed again after this many ticks at least. */
    private static final int LIGHT_INTERVAL = 20;
    /** Chunks sent again to a player in one tick, the closest first. All at once, they would freeze the server. */
    private static final int CHUNKS_PER_TICK = 4;
    private static final long NEVER = Long.MIN_VALUE / 2;

    private final ActiveFormation formation;
    private final ConcealmentEffect effect;
    private final ServerLevel level;
    /** What strangers see instead, for a formation that came with a structure. */
    @Nullable
    private final Disguise disguise;
    /** Not needed with a disguise. */
    @Nullable
    private final NaturalRelief relief;
    private HiddenZone zone;
    /** Who touches this box sees the zone. */
    private boolean plants;
    /** Made when a stranger first needs it. */
    @Nullable
    private FakeTerrain terrain;
    @Nullable
    private FakeLight light;
    private boolean lightIsOld;
    private long lightTime;
    private final Map<UUID, Viewer> viewers = new HashMap<>();
    private Set<Entity> inside = new HashSet<>();
    private boolean started;

    /** What the formation knows of a player. */
    private static final class Viewer {
        private boolean friend;
        private boolean sees;
        private long lastContact = NEVER;
        private Vec3 position = Vec3.ZERO;
        /** The chunks still to send again. */
        private final Deque<ChunkPos> waiting = new ArrayDeque<>();
    }

    Concealment(ActiveFormation formation, ConcealmentEffect effect) {
        this.formation = formation;
        this.effect = effect;
        this.level = (ServerLevel) formation.level();
        // Its runes are not known yet when its chunk is loaded, but nothing may be shown until then
        CompoundTag saved = formation.effectData();
        this.zone = HiddenZone.of(formation.shape(),
                Math.max(saved.getInt(TAG_HEIGHT), effect.heightOf(formation)), level);
        this.plants = saved.getBoolean(TAG_PLANTS) || hasPlants();
        this.disguise = Disguise.of(level, zone.core(), saved);
        this.relief = disguise == null ? new NaturalRelief(level, zone) : null;
        Concealments.add(level, this);
    }

    @Override
    public void stop() {
        Concealments.remove(level, this);
        for (ServerPlayer player : level.players()) {
            Viewer viewer = viewers.get(player.getUUID());
            if (viewer != null && (!viewer.sees || !viewer.waiting.isEmpty())) {
                resendTo(player);
                sendWaiting(player, viewer, Integer.MAX_VALUE); // It will not tick any more
                updateEntitiesFor(player);
            }
        }
    }

    HiddenZone zone() {
        return zone;
    }

    FakeTerrain terrain() {
        if (terrain == null) {
            terrain = disguise != null ? new FakeTerrain(level, zone, disguise)
                    : new FakeTerrain(level, zone, relief,
                            new FakePlants(plants ? plantsRune() : Optional.empty()));
        }
        return terrain;
    }

    FakeLight light() {
        long time = level.getGameTime();
        if (light == null || lightIsOld && time >= lightTime + LIGHT_INTERVAL) {
            light = new FakeLight(level, terrain());
            lightIsOld = !light.isComplete();
            lightTime = time;
        }
        return light;
    }

    /** Whether strangers see something else at a place. A disguise only hides the blocks it replaces. */
    boolean hides(BlockPos pos) {
        return zone.contains(pos) && (disguise == null || disguise.covers(pos));
    }

    void onBlockChanged(BlockPos pos) {
        if (disguise != null && terrain != null && zone.contains(pos) && !disguise.covers(pos)) {
            terrain.set(pos.getX(), pos.getY(), pos.getZ(), level.getBlockState(pos));
        }
        lightIsOld |= zone.distanceTo(pos.getX(), pos.getZ()) <= FakeLight.REACH;
    }

    private boolean hasPlants() {
        return formation.runes().effects(GrowIllusionEffect.class).findAny().isPresent();
    }

    /** What the rune that grows plants does, even if it is not known to be there yet. */
    private Optional<GrowIllusionEffect> plantsRune() {
        return formation.formation().runes().effects().values().stream().flatMap(List::stream)
                .filter(GrowIllusionEffect.class::isInstance).map(GrowIllusionEffect.class::cast).findFirst();
    }

    @Override
    public void tick(ServerLevel level) {
        if (!started) {
            started = true;
            level.players().stream().filter(this::hidesFrom).forEach(this::resendTo);
        }
        long time = level.getGameTime();
        boolean check = time % CHECK_INTERVAL == 0;
        if (check) {
            followRunes();
            Set<UUID> present = new HashSet<>();
            level.players().forEach(player -> present.add(player.getUUID()));
            viewers.keySet().retainAll(present);
        }
        for (ServerPlayer player : level.players()) {
            follow(player, viewerOf(player), time, check);
            sendWaiting(player, viewerOf(player), CHUNKS_PER_TICK);
        }
        if (time % ENTITY_INTERVAL == 0) {
            followEntities();
        }
    }

    // RUNES

    private void followRunes() {
        HiddenZone wanted = HiddenZone.of(formation.shape(), effect.heightOf(formation), level);
        boolean wantedPlants = hasPlants();
        if (wanted.equals(zone) && wantedPlants == plants && isSaved()) {
            return;
        }
        boolean changed = !wanted.equals(zone) || wantedPlants != plants;
        zone = wanted;
        plants = wantedPlants;
        CompoundTag data = formation.effectData().copy();
        data.putInt(TAG_HEIGHT, effect.heightOf(formation));
        data.putBoolean(TAG_PLANTS, plants);
        formation.setEffectData(data);
        if (changed) {
            terrain = null;
            light = null;
            Concealments.refresh(level);
            level.players().stream().filter(this::hidesFrom).forEach(player -> {
                resendTo(player);
                updateEntitiesFor(player);
            });
        }
    }

    private boolean isSaved() {
        return formation.effectData().getInt(TAG_HEIGHT) == effect.heightOf(formation)
                && formation.effectData().getBoolean(TAG_PLANTS) == plants;
    }

    /** How far the sounds of the zone go, 1 being the normal distance. */
    float soundReach() {
        return formation.isActive() ? formation.runes().change(RuneValues.SOUND_REACH, 1, 1) : 1;
    }

    private <T extends RuneEffect> void forEachRune(Class<T> type, BiConsumer<T, Float> action) {
        formation.runes().effects(type).forEach(applied -> action.accept(applied.effect(), applied.strength()));
    }

    // WHO SEES IT

    boolean hidesFrom(ServerPlayer player) {
        return !viewerOf(player).sees;
    }

    private Viewer viewerOf(ServerPlayer player) {
        return viewers.computeIfAbsent(player.getUUID(), id -> {
            Viewer viewer = new Viewer();
            viewer.position = player.position();
            viewer.friend = isFriend(player);
            if (player.level() == level && isTouchedBy(player, Vec3.ZERO)) {
                viewer.lastContact = level.getGameTime();
            }
            viewer.sees = viewer.friend || viewer.lastContact != NEVER;
            return viewer;
        });
    }

    /** A disguise is a secret passage: it fools everybody, even in creative mode, until they come close. */
    private boolean isFriend(ServerPlayer player) {
        return disguise == null && !FormationFriends.isStranger(formation, player);
    }

    private void follow(ServerPlayer player, Viewer viewer, long time, boolean check) {
        Vec3 move = player.position().subtract(viewer.position);
        viewer.position = player.position();
        if (check) {
            viewer.friend = isFriend(player);
        }
        if (isTouchedBy(player, move.length() > MAX_MOVE ? Vec3.ZERO : move.scale(TICKS_AHEAD))) {
            viewer.lastContact = time;
        }
        boolean sees = viewer.friend || time < viewer.lastContact + Math.max(1, effect.returnTicks());
        if (sees != viewer.sees) {
            viewer.sees = sees;
            resendTo(player);
            updateEntitiesFor(player);
        }
    }

    private boolean isTouchedBy(ServerPlayer player, Vec3 move) {
        AABB box = player.getRootVehicle().getBoundingBox().minmax(player.getBoundingBox()).expandTowards(move);
        return zone.isNear(box, CONTACT);
    }

    /** Asks to send the chunks again as the player sees them now, and the light around if the zone changes it. */
    private void resendTo(ServerPlayer player) {
        Deque<ChunkPos> waiting = viewerOf(player).waiting;
        waiting.clear();
        ChunkPos.rangeClosed(zone.firstChunk(FakeLight.REACH), zone.lastChunk(FakeLight.REACH))
                .sorted(Comparator.comparingInt(player.chunkPosition()::distanceSquared)).forEach(waiting::add);
    }

    private void sendWaiting(ServerPlayer player, Viewer viewer, int most) {
        for (int sent = 0; sent < most && !viewer.waiting.isEmpty();) {
            if (send(player, viewer.waiting.poll())) {
                sent++;
            }
        }
    }

    /** Whether there was something to send. */
    private boolean send(ServerPlayer player, ChunkPos pos) {
        LevelChunk chunk = level.getChunkSource().getChunkNow(pos.x, pos.z);
        if (chunk == null || !level.getChunkSource().chunkMap.getPlayers(pos, false).contains(player)) {
            return false;
        }
        if (zone.reaches(pos.x, pos.z, 0)) {
            PlayerChunkSenderAccessor.ctdmod$sendChunk(player.connection, level, chunk);
        } else if (light().changes(pos.x, pos.z)) {
            player.connection.send(new ClientboundLightUpdatePacket(pos, level.getLightEngine(), null, null));
        } else {
            return false;
        }
        return true;
    }

    // WHO IS IN IT

    private void followEntities() {
        List<Entity> found = zone.entities(level, Entity.class, entity -> true);
        if (found.size() == inside.size() && inside.containsAll(found)) {
            return; // Nobody moved in or out
        }
        Set<Entity> present = new HashSet<>(found);
        for (Entity entity : present) {
            if (!inside.contains(entity)) {
                updateViewersOf(entity);
                onEnter(entity);
            }
        }
        for (Entity entity : inside) {
            if (!present.contains(entity)) {
                updateViewersOf(entity);
                onLeave(entity);
            }
        }
        inside = present;
    }

    private void onEnter(Entity entity) {
        if (entity instanceof LivingEntity living && FormationFriends.isEnemy(formation, living)) {
            forEachRune(HighlightVisitorsEffect.class, (rune, strength) -> FormationSight.highlight(formation, living,
                    Math.round(rune.seconds() * strength * 20)));
        }
        if (entity instanceof ServerPlayer player) {
            MonsterAttention.loseSightOf(player, mob -> !zone.contains(mob.position()));
        }
    }

    private void onLeave(Entity entity) {
        if (entity instanceof ServerPlayer player && player.isAlive() && player.level() == level
                && FormationFriends.isFriend(formation, player)) {
            forEachRune(HideFriendsEffect.class, (rune, strength) -> player.addEffect(new MobEffectInstance(
                    MobEffects.INVISIBILITY, Math.round(rune.seconds() * strength * 20), 0, false, false, true)));
        }
    }

    private void updateEntitiesFor(ServerPlayer player) {
        inside.forEach(entity -> withTracker(entity, tracker -> tracker.ctdmod$updatePlayer(player)));
    }

    private void updateViewersOf(Entity entity) {
        withTracker(entity, tracker -> tracker.ctdmod$updatePlayers(level.players()));
    }

    /** Calls what decides which players know an entity, if there is one. */
    private void withTracker(Entity entity, Consumer<TrackedEntityAccessor> action) {
        Object tracker = ((ChunkMapAccessor) level.getChunkSource().chunkMap).ctdmod$trackers().get(entity.getId());
        if (tracker != null && !entity.isRemoved()) {
            action.accept((TrackedEntityAccessor) tracker);
        }
    }
}
