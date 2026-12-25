package net.ctd.ctdmod.formation.rune.effect;

import java.util.List;

import net.ctd.ctdmod.formation.ActiveFormation;
import net.ctd.ctdmod.formation.FormationFriends;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.phys.Vec3;

/** What a rune of the formation that opens a rift does to the strangers waiting at the arrival. */
public interface RiftOpeningEffect extends RuneEffect {
    /** How far from the arrival. */
    float blocks();

    void onStranger(ServerPlayer stranger, float strength);

    /** The rift just opened. As everywhere, nothing happens to players where they may not fight. */
    default void onOpening(ActiveFormation formation, ServerLevel arrival, Vec3 place, float strength) {
        List<ServerPlayer> strangers = arrival.getPlayers(player -> player.position().closerThan(place, blocks())
                && FormationFriends.isEnemy(formation, player));
        strangers.forEach(player -> onStranger(player, strength));
    }
}
