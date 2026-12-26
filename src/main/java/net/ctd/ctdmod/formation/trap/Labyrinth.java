package net.ctd.ctdmod.formation.trap;

import java.util.HashSet;
import java.util.List;
import java.util.Optional;
import java.util.Set;

import net.ctd.ctdmod.data.CTDAttachments;
import net.ctd.ctdmod.formation.ActiveFormation;
import net.ctd.ctdmod.formation.FormationFriends;
import net.ctd.ctdmod.formation.FormationRunner;
import net.ctd.ctdmod.formation.FormationShape;
import net.ctd.ctdmod.formation.SafePlace;
import net.ctd.ctdmod.formation.effect.FormationTicker;
import net.ctd.ctdmod.formation.effect.GravityFieldEffect;
import net.ctd.ctdmod.formation.fusion.FusionLink;
import net.ctd.ctdmod.formation.rune.effect.ReturnEffect;
import net.minecraft.core.BlockPos;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.RelativeMovement;
import net.minecraft.world.phys.Vec3;

/** The enemies lost in a running {@link LabyrinthEffect}. */
final class Labyrinth implements FormationTicker {
    /** Ticks between two looks for those who entered. */
    private static final int CHECK_INTERVAL = 5;
    /** How far from the edge someone is brought back, not to go out again at once. */
    private static final double EDGE_ROOM = 1;
    /** Heights to try, from the one they had. */
    private static final int[] HEIGHTS = {0, 1, -1, 2, -2, 3, -3, 4, -4, 5, -5};

    private final ActiveFormation formation;
    private final LabyrinthEffect effect;
    private final Set<LivingEntity> lost = new HashSet<>();

    Labyrinth(ActiveFormation formation, LabyrinthEffect effect) {
        this.formation = formation;
        this.effect = effect;
    }

    @Override
    public void tick(ServerLevel level) {
        if (level.getGameTime() % CHECK_INTERVAL == 0) {
            for (LivingEntity enemy : FormationFriends.enemiesIn(formation)) {
                // Where two labyrinths overlap, the first one keeps them
                if (!GravityFieldEffect.isBoss(enemy) && !enemy.hasData(CTDAttachments.LABYRINTH_STAY)) {
                    enemy.setData(CTDAttachments.LABYRINTH_STAY,
                            new LabyrinthStay(formation.shape().core(), level.getGameTime()));
                    lost.add(enemy);
                }
            }
        }
        if (lost.isEmpty()) {
            return;
        }
        for (LivingEntity enemy : List.copyOf(lost)) {
            if (!keep(level, enemy)) {
                lost.remove(enemy);
                enemy.removeData(CTDAttachments.LABYRINTH_STAY);
            }
            if (!formation.isActive()) {
                return; // It had no energy left
            }
        }
    }

    /** Brings an enemy back if they left the zone. Returns whether they are still lost. */
    private boolean keep(ServerLevel level, LivingEntity enemy) {
        // Without it, they left by a way that the labyrinth allows
        Optional<LabyrinthStay> stay = enemy.getExistingData(CTDAttachments.LABYRINTH_STAY);
        if (stay.isEmpty() || enemy.isRemoved() || enemy.level() != level) {
            return false;
        }
        if (formation.shape().contains(enemy.position())) {
            return true;
        }
        boolean free = level.getGameTime() - stay.get().since() >= effect.freeExitTicks(formation);
        if (free || enemy.hasData(CTDAttachments.CONFINEMENT) || !FormationFriends.isEnemy(formation, enemy)
                || LabyrinthEffect.doorTo(formation.shape().core(), enemy.position()) == effect.goodDoor(formation)) {
            return false;
        }
        Optional<Vec3> place = findPlace(level, enemy);
        place.ifPresent(found -> bringBack(level, enemy, found));
        return place.isPresent();
    }

    /** Where they can stand on the other side of the zone, or closer to the centre. */
    private Optional<Vec3> findPlace(ServerLevel level, LivingEntity enemy) {
        FormationShape zone = formation.shape();
        Vec3 center = zone.core().getCenter();
        double kept = Math.min(1, (zone.reach() - EDGE_ROOM) / zone.distanceFromCore(enemy.getX(), enemy.getZ()));
        double x = (center.x - enemy.getX()) * kept;
        double z = (center.z - enemy.getZ()) * kept;
        for (int step = 0; step <= zone.blockReach(); step++) {
            double share = 1 - (double) step / zone.blockReach();
            for (int height : HEIGHTS) {
                Vec3 place = new Vec3(center.x + x * share, enemy.getBlockY() + height, center.z + z * share);
                if (zone.contains(place) && SafePlace.isFree(level,
                        enemy.getDimensions(enemy.getPose()).makeBoundingBox(place))) {
                    return Optional.of(place);
                }
            }
        }
        return Optional.empty();
    }

    private void bringBack(ServerLevel level, LivingEntity enemy, Vec3 place) {
        enemy.stopRiding();
        // They keep looking the same way: they still walk to where they wanted to go
        enemy.teleportTo(level, place.x, place.y, place.z, RelativeMovement.ROTATION, 0, 0);
        enemy.resetFallDistance();
        level.playSound(null, BlockPos.containing(place), SoundEvents.ENDERMAN_TELEPORT, enemy.getSoundSource(), 0.5f,
                0.6f);
        if (enemy instanceof ServerPlayer player) {
            FormationRunner.tell(player, Component.translatable("message.ctdmod.formation.labyrinth.returned"));
        }
        formation.runes().effects(ReturnEffect.class)
                .forEach(applied -> applied.effect().onReturn(formation, enemy, applied.strength()));
        FusionLink.tell(formation, (power, world) -> power.onReturned(world, enemy));
        formation.onUsed();
        formation.useEnergy(effect.energyPerReturn());
    }

    @Override
    public void stop() {
        lost.forEach(enemy -> enemy.removeData(CTDAttachments.LABYRINTH_STAY));
    }
}
