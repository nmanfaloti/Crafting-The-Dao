package net.ctd.ctdmod.formation.fusion;

import net.ctd.ctdmod.formation.FormationRunner;
import net.ctd.ctdmod.formation.storage.StorageAnnex;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.phys.Vec3;
import java.util.List;

/** What two merged formations do, and what they remember meanwhile. */
@FunctionalInterface
public interface FusionTicker {
    /** Called at each tick while they are merged, on the server. */
    void tick(ServerLevel level);

    /** The shield of one of them stopped a shot or a lightning at a place. */
    default void onAbsorbed(ServerLevel level, Vec3 place) {
    }

    /** A labyrinth of one of them brought an enemy back. */
    default void onReturned(ServerLevel level, LivingEntity enemy) {
    }

    /** Someone held by one of them just died. */
    default void onPrisonerDeath(ServerLevel level, LivingEntity dead) {
    }

    /** A player used what it shows in the world, see {@code FusionUsePayload}. */
    default void onUsed(ServerLevel level, ServerPlayer player) {
    }

    /** What the screen of the Storage shows with its own chests, when one of them is a Storage. */
    default List<StorageAnnex> annexes() {
        return List.of();
    }

    /**
     * The owner asks for {@link FusionPower#action}.
     *
     * @param from the formation whose screen they use
     */
    default void act(FormationRunner from, ServerPlayer player) {
    }

    /** They are not merged any more: gives back what it holds in the world. */
    default void stop() {
    }
}
