package net.ctd.ctdmod.village.murim.post;

import java.util.Optional;

import net.ctd.ctdmod.combat.foe.WanderingCultivator;
import net.minecraft.core.BlockPos;

/** What a disciple does in a village during a part of the day. It remembers nothing: they all share it. */
public interface Post {
    /** Where they must be now, if there is a place for them. */
    Optional<BlockPos> place(Station at);

    /** They are there, now and until they have to be elsewhere. */
    void hold(Station at);

    /** They stop: to go to another place, or to fight. */
    default void leave(WanderingCultivator one) {
        if (one.isSleeping()) {
            one.stopSleeping();
        }
        one.stopRiding();
    }
}
