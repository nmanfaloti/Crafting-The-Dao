package net.ctd.ctdmod.formation.effect;

import com.mojang.serialization.MapCodec;

import net.ctd.ctdmod.formation.ActiveFormation;
import net.ctd.ctdmod.formation.FormationFriends;
import net.ctd.ctdmod.formation.guest.GuestRight;
import net.ctd.ctdmod.formation.storage.StorageHoppers;
import net.ctd.ctdmod.items.formation.VoidStoneItem;
import net.ctd.ctdmod.menu.StorageMenu;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.player.Player;

/** Gives access to all the chests of the zone from the centre, see {@code docs/specs/formations-stockage.md}. */
public record StorageEffect() implements FormationEffect {
    public static final MapCodec<StorageEffect> CODEC = MapCodec.unit(new StorageEffect());

    @Override
    public MapCodec<StorageEffect> codec() {
        return CODEC;
    }

    @Override
    public FormationTicker start(ActiveFormation formation) {
        return new StorageHoppers(formation);
    }

    @Override
    public boolean useCenter(ActiveFormation formation, Player player) {
        if (player.getMainHandItem().getItem() instanceof VoidStoneItem) {
            return false; // Engraves the formation on the stone
        }
        if (player instanceof ServerPlayer serverPlayer
                && FormationFriends.checkRight(formation, serverPlayer, GuestRight.STORAGE)) {
            StorageMenu.open(formation, serverPlayer);
        }
        return true;
    }
}
