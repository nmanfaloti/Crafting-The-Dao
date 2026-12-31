package net.ctd.ctdmod.compat.lootr;

import net.ctd.ctdmod.village.murim.furniture.OwnLoot;
import net.ctd.ctdmod.village.murim.furniture.StorageEntity;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.ChestMenu;
import noobanidus.mods.lootr.common.api.BuiltInLootrTypes;
import noobanidus.mods.lootr.common.api.LootrAPI;
import noobanidus.mods.lootr.common.api.data.ILootrInfoProvider;
import noobanidus.mods.lootr.common.api.data.inventory.ILootrInventory;

/** The things of each player are kept by Lootr; the furniture stays as it is. Only loaded when that mod is there. */
public final class LootrLoot implements OwnLoot {
    @Override
    public boolean isOn() {
        return !LootrAPI.isDisabled();
    }

    @Override
    public void open(StorageEntity storage, ServerPlayer player) {
        LootrAPI.handleProviderOpen(ILootrInfoProvider.of(storage.lootId(), storage.getBlockPos(), storage.getContainerSize(), storage.getLootTable(), storage.getLootTableSeed(),
                storage.getDisplayName(), storage.getLevel().dimension(), null, BuiltInLootrTypes.SIMPLE), player);
    }

    @Override
    public boolean isOpen(StorageEntity storage, Player player) {
        return player.containerMenu instanceof ChestMenu menu && menu.getContainer() instanceof ILootrInventory things && things.getInfo().getInfoUUID().equals(storage.lootId());
    }
}
