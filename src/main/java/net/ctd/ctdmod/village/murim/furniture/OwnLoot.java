package net.ctd.ctdmod.village.murim.furniture;

import net.ctd.ctdmod.compat.lootr.LootrLoot;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.player.Player;
import net.neoforged.fml.ModList;

/** How each one finds their own things in what a village has filled, when a mod does that. */
public interface OwnLoot {
    /** All share the same things, as in the game. */
    OwnLoot NONE = new OwnLoot() {
    };
    OwnLoot INSTANCE = ModList.get().isLoaded("lootr") ? new LootrLoot() : NONE;

    default boolean isOn() {
        return false;
    }

    /** Shows this player what is there for them. */
    default void open(StorageEntity storage, ServerPlayer player) {
    }

    default boolean isOpen(StorageEntity storage, Player player) {
        return false;
    }
}
