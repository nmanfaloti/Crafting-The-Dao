package net.ctd.ctdmod.formation.fusion;

import net.ctd.ctdmod.formation.FormationFriends;
import net.ctd.ctdmod.formation.FormationLevel;
import net.ctd.ctdmod.formation.FormationRunner;
import net.ctd.ctdmod.formation.effect.FormationStrike;
import net.ctd.ctdmod.formation.effect.FormationTicker;
import net.ctd.ctdmod.network.FusionScenePayload;
import net.minecraft.core.BlockPos;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.resources.ResourceKey;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.level.ChunkPos;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import net.neoforged.neoforge.network.PacketDistributor;

import java.util.ArrayList;
import java.util.List;
import java.util.Optional;
import java.util.stream.Stream;

/** Two formations of the world that are merged now. Only on the server. */
public final class Fusion {
    private static final int LOOK_INTERVAL = 20;

    private final FormationRunner first;
    private final FormationRunner second;
    private final ResourceKey<FormationFusion> key;
    private final FormationFusion kind;
    private final FusionTicker ticker;

    Fusion(FormationRunner first, FormationRunner second, ResourceKey<FormationFusion> key, FormationFusion kind) {
        this.first = first;
        this.second = second;
        this.key = key;
        this.kind = kind;
        ticker = kind.power().start(this);
    }

    public FormationFusion kind() {
        return kind;
    }

    FormationRunner otherThan(FormationRunner one) {
        return one == first ? second : first;
    }

    /** Both formations call it, but it only acts once. */
    void tick(ServerLevel level, FormationRunner caller) {
        if (caller != first) {
            return;
        }
        if (isLookTime(level.getGameTime())) {
            FormationFusion.discover(key, first); // The owner may only come now
        }
        ticker.tick(level);
    }

    void stop() {
        ticker.stop();
    }

    FusionTicker ticker() {
        return ticker;
    }

    // FOR THE POWERS

    /** Whether a power may look for enemies now: once per second, and not all of them in the same tick. */
    public boolean isLookTime(long time) {
        return Math.floorMod(time + first.core().hashCode(), LOOK_INTERVAL) == 0;
    }

    /** What the numbers of its power are multiplied by: the weakest formation counts. */
    public float strength() {
        return kind.strength().get(powerLevel());
    }

    /** The level of the weakest formation. */
    public FormationLevel powerLevel() {
        return weakest(first, second);
    }

    static FormationLevel weakest(FormationRunner one, FormationRunner other) {
        return one.powerLevel().compareTo(other.powerLevel()) < 0 ? one.powerLevel() : other.powerLevel();
    }

    /** Where the two zones meet. */
    public Vec3 middle() {
        return zones().middle();
    }

    public MergedZones zones() {
        return MergedZones.of(first, second);
    }

    public FormationRunner first() {
        return first;
    }

    public FormationRunner second() {
        return second;
    }

    /** What one of the formations does by itself, if it is of this kind. */
    public <T extends FormationTicker> Optional<T> ticker(Class<T> type) {
        return Stream.of(first, second).map(FormationRunner::ticker).filter(type::isInstance).map(type::cast)
                .findFirst();
    }

    /** What its power saved with both formations. Do not change it. Also known on the client. */
    public CompoundTag data() {
        return first.fusion().data();
    }

    /** Replaces what its power saved. */
    public void setData(CompoundTag data) {
        first.fusion().setData(data);
        second.fusion().setData(data);
    }

    /** The same, without telling the players: for what changes often and is not seen. */
    public void keepData(CompoundTag data) {
        first.fusion().keepData(data);
        second.fusion().keepData(data);
    }

    public boolean covers(Vec3 place) {
        return first.shape().contains(place) || second.shape().contains(place);
    }

    /** The friends among the living players of both zones. */
    public List<ServerPlayer> friends() {
        MergedZones zones = zones();
        return level().getPlayers(player -> player.isAlive() && zones.contains(player.position())
                && FormationFriends.isFriend(first, player));
    }

    public boolean isEnemy(LivingEntity entity) {
        return FormationFriends.isEnemy(first, entity);
    }

    /** The enemies in both zones. */
    public List<LivingEntity> enemies() {
        List<LivingEntity> enemies = new ArrayList<>(FormationFriends.enemiesIn(first));
        for (LivingEntity enemy : FormationFriends.enemiesIn(second)) {
            if (!first.shape().contains(enemy.position())) {
                enemies.add(enemy);
            }
        }
        return enemies;
    }

    /** The enemies within a distance of a place, also out of the zones. */
    public List<LivingEntity> enemiesAround(Vec3 place, double blocks) {
        return level().getEntitiesOfClass(LivingEntity.class, new AABB(place, place).inflate(blocks),
                entity -> entity.position().closerThan(place, blocks) && isEnemy(entity));
    }

    /** Hurts an enemy with lightning. The strength is added to the damage. */
    public void strike(LivingEntity enemy, float damage) {
        strike(enemy, enemy.damageSources().source(FormationStrike.THUNDER), damage);
    }

    /** The same with something else. */
    public void strike(LivingEntity enemy, DamageSource source, float damage) {
        if (enemy.hurt(source, FormationStrike.runeDamageOf(first, damage * strength()))) {
            first.onUsed();
        }
    }

    /** Lets the players around see its power act at a place. Their game does the rest. */
    public void show(ServerLevel level, Vec3 place) {
        send(level, place, FusionScenePayload.START);
    }

    /** The same for something else it does, with a number of its own over {@link FusionScenePayload#START}. */
    public void show(ServerLevel level, Vec3 place, int act) {
        send(level, place, act);
    }

    /** Takes away what {@link #show} began, before its end. */
    public void hide(ServerLevel level, Vec3 place) {
        send(level, place, FusionScenePayload.END);
    }

    /** The same for something that looks like someone. */
    public void show(ServerLevel level, Vec3 place, int act, LivingEntity subject) {
        send(level, place, act, subject.getId());
    }

    private void send(ServerLevel level, Vec3 place, int act) {
        send(level, place, act, FusionScenePayload.NOBODY);
    }

    private void send(ServerLevel level, Vec3 place, int act, int subject) {
        PacketDistributor.sendToPlayersTrackingChunk(level, new ChunkPos(BlockPos.containing(place)),
                new FusionScenePayload(first.core(), key, place, act, subject));
    }

    public ServerLevel level() {
        return (ServerLevel) first.level();
    }
}
