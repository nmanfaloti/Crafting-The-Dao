package net.ctd.ctdmod.formation.rune.effect;

import java.util.List;

import com.mojang.serialization.MapCodec;

import net.ctd.ctdmod.CTDMod;
import net.ctd.ctdmod.formation.ActiveFormation;
import net.ctd.ctdmod.formation.ZoneBlocks;
import net.ctd.ctdmod.formation.storage.StorageContents;
import net.minecraft.core.registries.Registries;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.tags.TagKey;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.entity.AbstractFurnaceBlockEntity;
import net.minecraft.world.level.block.entity.BlockEntity;

/** The furnaces of a Storage take their fuel from its chests, when they have something to cook and none left. */
public record FeedFurnacesEffect() implements RuneEffect {
    /** What they may burn: not all that could, as a chest also holds wooden tools. */
    private static final TagKey<Item> FUELS = TagKey.create(Registries.ITEM,
            ResourceLocation.fromNamespaceAndPath(CTDMod.MODID, "storage_fuels"));
    // Slots of a furnace
    private static final int INPUT = 0;
    private static final int FUEL = 1;
    public static final MapCodec<FeedFurnacesEffect> CODEC = MapCodec.unit(new FeedFurnacesEffect());

    @Override
    public MapCodec<FeedFurnacesEffect> codec() {
        return CODEC;
    }

    @Override
    public Component describe(float strength) {
        return RuneEffect.line("feed_furnaces");
    }

    @Override
    public void tick(ActiveFormation formation, ServerLevel level, float strength) {
        List<BlockEntity> furnaces = ZoneBlocks.find(level, formation.shape(),
                block -> block instanceof AbstractFurnaceBlockEntity furnace && !furnace.getItem(INPUT).isEmpty()
                        && furnace.getItem(FUEL).isEmpty());
        if (furnaces.isEmpty()) {
            return;
        }
        StorageContents chests = StorageContents.of(formation);
        for (BlockEntity furnace : furnaces) {
            ItemStack fuel = chests.takeMostCommon(FUELS);
            if (fuel.isEmpty()) {
                return;
            }
            ((AbstractFurnaceBlockEntity) furnace).setItem(FUEL, fuel);
            furnace.setChanged();
        }
    }
}
