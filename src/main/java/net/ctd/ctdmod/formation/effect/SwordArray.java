package net.ctd.ctdmod.formation.effect;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;

import org.jetbrains.annotations.Nullable;

import net.ctd.ctdmod.formation.ActiveFormation;
import net.ctd.ctdmod.formation.FormationFriends;
import net.ctd.ctdmod.formation.FormationManager;
import net.ctd.ctdmod.network.SwordStrikePayload;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.level.ChunkPos;
import net.minecraft.world.level.ClipContext;
import net.minecraft.world.phys.HitResult;
import net.minecraft.world.phys.Vec3;
import net.minecraft.world.phys.shapes.CollisionContext;
import net.neoforged.neoforge.network.PacketDistributor;

/** The swords of a running {@link SwordArrayEffect}: they choose their targets, hit them and come back. */
final class SwordArray implements FormationTicker {
    /** Ticks between two looks at the zone. A sword at most leaves for each enemy each time. */
    private static final int CHECK_INTERVAL = 4;
    private static final int SWORDS_PER_TARGET = 4;
    /** Speed of the swords, in blocks per tick. */
    private static final double SPEED = 1.5;
    /** Height over the core from where the zone is also watched, for the places with a low ceiling. */
    private static final double LOW_EYE = 1.5;

    private static final class Sword {
        /** The enemy it left for, until it is back. */
        @Nullable
        private LivingEntity target;
        private long hitTime;
        private boolean hasHit;
    }

    private final ActiveFormation formation;
    private final SwordArrayEffect effect;
    private final List<Sword> swords = new ArrayList<>();

    SwordArray(ActiveFormation formation, SwordArrayEffect effect) {
        this.formation = formation;
        this.effect = effect;
    }

    @Override
    public void tick(ServerLevel level) {
        setCount(effect.powerOf(formation).swords());
        long time = level.getGameTime();
        int returnTicks = SwordArrayEffect.returnTicks(formation);
        for (int i = 0; i < swords.size(); i++) {
            Sword sword = swords.get(i);
            if (sword.target == null) {
                continue;
            }
            if (time >= sword.hitTime + returnTicks) {
                sword.target = null;
            } else if (time >= sword.hitTime && !sword.hasHit) {
                sword.hasHit = true;
                strike(level, i, sword.target);
                if (!formation.isActive()) {
                    return; // It had no energy left
                }
            }
        }
        if (time % CHECK_INTERVAL == 0 && freeSword() >= 0) {
            launch(level);
        }
    }

    /** The level of the owner may change while the formation runs. */
    private void setCount(int count) {
        while (swords.size() < count) {
            swords.add(new Sword());
        }
        while (swords.size() > count) {
            swords.removeLast();
        }
    }

    private int freeSword() {
        for (int i = 0; i < swords.size(); i++) {
            if (swords.get(i).target == null) {
                return i;
            }
        }
        return -1;
    }

    /** Sends a sword at each enemy, the nearest to the centre first. */
    private void launch(ServerLevel level) {
        List<LivingEntity> enemies = new ArrayList<>(FormationFriends.enemiesIn(formation));
        Vec3 center = formation.shape().core().getCenter();
        enemies.sort(Comparator.comparingDouble(enemy -> enemy.distanceToSqr(center)));
        for (LivingEntity enemy : enemies) {
            int free = freeSword();
            if (free < 0) {
                return;
            }
            // The walls last, as looking for them is slow
            if (swordsAt(enemy) < SWORDS_PER_TARGET
                    && FormationManager.isStrongestAt(formation, enemy.position(), other -> powerOn(other, enemy))
                    && sees(level, free, enemy)) {
                launch(level, free, enemy);
            }
        }
    }

    private int swordsAt(LivingEntity enemy) {
        int count = 0;
        for (Sword sword : swords) {
            if (sword.target == enemy) {
                count++;
            }
        }
        return count;
    }

    private void launch(ServerLevel level, int index, LivingEntity target) {
        double distance = position(index, level.getGameTime()).distanceTo(target.getBoundingBox().getCenter());
        int flight = Math.max(1, Mth.ceil(distance / SPEED));
        Sword sword = swords.get(index);
        sword.target = target;
        sword.hitTime = level.getGameTime() + flight;
        sword.hasHit = false;
        BlockPos core = formation.shape().core();
        PacketDistributor.sendToPlayersTrackingChunk(level, new ChunkPos(core),
                new SwordStrikePayload(core, index, target.getId(), flight));
    }

    /** Overlapping arrays do not add up: only the one with the most damage attacks an enemy. */
    private static double powerOn(ActiveFormation formation, LivingEntity enemy) {
        if (!(formation.formation().effect() instanceof SwordArrayEffect effect)
                || !FormationFriends.isEnemy(formation, enemy)) {
            return 0;
        }
        SwordArrayEffect.Power power = effect.powerOf(formation);
        return power.swords() * FormationStrike.damageOf(formation, power.damage());
    }

    private void strike(ServerLevel level, int index, LivingEntity target) {
        if (target.level() != level || !FormationFriends.isEnemy(formation, target) || !sees(level, index, target)) {
            return;
        }
        FormationStrike.hit(formation, target, FormationStrike.SWORD, effect.powerOf(formation).damage());
        level.playSound(null, target.getX(), target.getY(), target.getZ(), SoundEvents.TRIDENT_HIT,
                SoundSource.BLOCKS, 0.5f, 1.4f);
        formation.useEnergy(effect.energyPerStrike());
    }

    private Vec3 position(int index, long time) {
        return Vec3.atBottomCenterOf(formation.shape().core()).add(
                SwordOrbit.position(index, swords.size(), formation.shape().radius(), time, 0));
    }

    /**
     * Whether no wall stands between the target and the centre, or the sword. A sword over a ceiling or turning
     * through a closed room does not count.
     */
    private boolean sees(ServerLevel level, int index, LivingEntity target) {
        Vec3 center = Vec3.atBottomCenterOf(formation.shape().core()).add(0, LOW_EYE, 0);
        Vec3 eyes = target.getEyePosition();
        if (isFree(level, center, eyes)) {
            return true;
        }
        Vec3 sword = position(index, level.getGameTime());
        return isFree(level, center, sword) && isFree(level, sword, eyes);
    }

    private static boolean isFree(ServerLevel level, Vec3 from, Vec3 to) {
        return level.clip(new ClipContext(from, to, ClipContext.Block.COLLIDER,
                ClipContext.Fluid.NONE, CollisionContext.empty())).getType() == HitResult.Type.MISS;
    }
}
