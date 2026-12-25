package net.ctd.ctdmod.formation.effect;

import java.util.Comparator;
import java.util.List;
import java.util.Optional;
import java.util.function.Predicate;

import org.jetbrains.annotations.Nullable;

import net.ctd.ctdmod.data.CultivationUtil;
import net.ctd.ctdmod.formation.ActiveFormation;
import net.ctd.ctdmod.formation.FormationFriends;
import net.ctd.ctdmod.formation.FormationManager;
import net.ctd.ctdmod.formation.QiPrice;
import net.ctd.ctdmod.formation.rune.effect.JumpEffect;
import net.ctd.ctdmod.formation.rune.effect.SoonerPerKillEffect;
import net.ctd.ctdmod.network.FormationWarningPayload;
import net.minecraft.Util;
import net.minecraft.core.BlockPos;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.protocol.game.ClientboundAddEntityPacket;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LightningBolt;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.level.ChunkPos;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import net.neoforged.neoforge.network.PacketDistributor;

/** The lightning of a running {@link NineThundersEffect}. A circle on the ground warns where it will fall. */
final class ThunderStorm implements FormationTicker {
    private static final String TAG_READY_TIME = "ThunderReadyTime";
    private static final int STRIKE_INTERVAL = 20;
    /** From the warning to the lightning. */
    private static final int WARNING_TICKS = 10;
    /** Ticks between two looks for a target. */
    private static final int CHECK_INTERVAL = 5;
    /** Who left this circle avoided the lightning. */
    static final float REACH = 1.5f;
    private static final double REACH_UP = 3;

    private final ActiveFormation formation;
    private final NineThundersEffect effect;
    /** When the next series can start without Qi. */
    private long readyTime;
    private long nextStrike;
    /** Share of the series it already won back with its kills. */
    private float spared;
    /** Qi the owner gave for the series. */
    private float paid;
    /** Strikes left in the series, or 0 while it gathers. */
    private int strikesLeft;
    /** Where the next lightning will fall, once announced. */
    @Nullable
    private Vec3 target;

    ThunderStorm(ActiveFormation formation, NineThundersEffect effect) {
        this.formation = formation;
        this.effect = effect;
        readyTime = savedReadyTime(formation);
    }

    /** When the next series could start, as it was last saved. Also known on the client. */
    static long savedReadyTime(ActiveFormation formation) {
        return formation.effectData().getLong(TAG_READY_TIME);
    }

    @Override
    public void tick(ServerLevel level) {
        long time = level.getGameTime();
        if (target != null && time >= nextStrike - STRIKE_INTERVAL + WARNING_TICKS) {
            strike(level, target);
            target = null;
            if (!formation.isActive()) {
                return; // It had no energy left
            }
        }
        if (strikesLeft == 0) {
            if (level.isThundering()) {
                readyTime--; // It gathers twice as fast
            }
        }
        if (time >= nextStrike && time % CHECK_INTERVAL == 0 && canStrike(time)) {
            aim(level).ifPresent(enemy -> announce(level, enemy.position()));
        }
    }

    private boolean canStrike(long time) {
        return strikesLeft > 0 || time >= readyTime || effect.priceOf(formation).isPresent();
    }

    /** One of the enemies under the open sky. */
    private Optional<LivingEntity> aim(ServerLevel level) {
        return Util.toShuffledList(FormationFriends.enemiesIn(formation).stream(), level.getRandom()).stream()
                .filter(enemy -> level.canSeeSky(BlockPos.containing(enemy.getEyePosition()))
                        && FormationManager.isStrongestAt(formation, enemy.position(), other -> powerOn(other, enemy)))
                .findFirst();
    }

    /** Overlapping storms do not add up: only the one with the most damage falls on an enemy. */
    private static double powerOn(ActiveFormation formation, LivingEntity enemy) {
        return formation.formation().effect() instanceof NineThundersEffect effect
                && FormationFriends.isEnemy(formation, enemy)
                ? FormationStrike.damageOf(formation, effect.damageOf(formation)) : 0;
    }

    private void announce(ServerLevel level, Vec3 place) {
        long time = level.getGameTime();
        if (strikesLeft == 0) {
            startSeries(time);
        }
        target = place;
        nextStrike = time + STRIKE_INTERVAL;
        strikesLeft--;
        if (strikesLeft == 0) {
            gather(time);
        }
        BlockPos core = formation.shape().core();
        PacketDistributor.sendToPlayersTrackingChunk(level, new ChunkPos(core),
                new FormationWarningPayload(core, place, WARNING_TICKS));
    }

    /** The owner pays for it if they can. Otherwise the storm had to gather. */
    private void startSeries(long time) {
        Optional<QiPrice> price = effect.priceOf(formation);
        price.ifPresent(QiPrice::pay);
        paid = price.map(QiPrice::qi).orElse(0f);
        spared = 0;
        strikesLeft = effect.strikesOf(formation);
        // Turning it off and on again, or leaving, does not give a new series
        gather(time + (long) strikesLeft * STRIKE_INTERVAL);
    }

    private void gather(long start) {
        saveReadyTime(start + Math.round(effect.rechargeTicks(formation) * (1 - spared)));
    }

    private void saveReadyTime(long time) {
        readyTime = time;
        CompoundTag data = formation.effectData().copy();
        data.putLong(TAG_READY_TIME, time);
        formation.setEffectData(data);
    }

    private void strike(ServerLevel level, Vec3 place) {
        showLightning(level, place);
        AABB reach = new AABB(place, place).inflate(REACH, REACH_UP, REACH);
        nearest(level, reach, place, REACH, enemy -> true).ifPresent(enemy -> {
            hurt(enemy, effect.damageOf(formation));
            formation.runes().effects(JumpEffect.class)
                    .forEach(applied -> jump(level, enemy, applied.effect(), applied.strength()));
        });
        formation.useEnergy(effect.energyPerStrike());
    }

    /** Hurts an enemy. Some runes give a part of the series back when it dies. */
    private void hurt(LivingEntity enemy, float damage) {
        FormationStrike.hit(formation, enemy, FormationStrike.THUNDER, damage);
        if (enemy.isAlive()) {
            return;
        }
        formation.runes().effects(SoonerPerKillEffect.class).forEach(applied -> {
            float before = spared;
            spared = Math.min(applied.effect().max(),
                    spared + applied.effect().share() * applied.strength() * formation.efficiency());
            // The storm may have gathered faster for a moment: what it won stays
            saveReadyTime(readyTime - Math.round(effect.rechargeTicks(formation) * (spared - before)));
            giveBack(paid * (spared - before));
        });
    }

    private void giveBack(float qi) {
        if (qi > 0) {
            formation.onlineOwner().ifPresent(owner -> CultivationUtil.modifyQi(owner, qi));
        }
    }

    /** The lightning goes on to another enemy. */
    private void jump(ServerLevel level, LivingEntity first, JumpEffect jump, float strength) {
        Vec3 from = first.position();
        nearest(level, new AABB(from, from).inflate(jump.blocks()), from, jump.blocks(), enemy -> enemy != first)
                .ifPresent(second -> {
                    showLightning(level, second.position());
                    hurt(second, effect.damageOf(formation) * jump.share() * strength);
                });
    }

    /** The enemy the closest to a place, looking around from above. */
    private Optional<LivingEntity> nearest(ServerLevel level, AABB box, Vec3 place, float reach,
            Predicate<LivingEntity> filter) {
        return level.getEntitiesOfClass(LivingEntity.class, box, enemy -> filter.test(enemy)
                        && enemy.position().subtract(place).horizontalDistance() <= reach
                        && FormationFriends.isEnemy(formation, enemy)).stream()
                .min(Comparator.comparingDouble(enemy -> enemy.distanceToSqr(place)));
    }

    /** Only the clients know this lightning: in the world, it would light fires and charge creepers. */
    private static void showLightning(ServerLevel level, Vec3 place) {
        List<ServerPlayer> viewers = level.getChunkSource().chunkMap
                .getPlayers(new ChunkPos(BlockPos.containing(place)), false);
        if (viewers.isEmpty()) {
            return;
        }
        LightningBolt bolt = EntityType.LIGHTNING_BOLT.create(level);
        bolt.moveTo(place);
        ClientboundAddEntityPacket packet = new ClientboundAddEntityPacket(bolt, 0, BlockPos.containing(place));
        viewers.forEach(player -> player.connection.send(packet));
    }
}
