package net.ctd.ctdmod.formation.effect;

import java.util.ArrayList;
import java.util.List;
import java.util.Optional;

import net.ctd.ctdmod.CTDMod;
import net.ctd.ctdmod.core.definition.CTDHerbs;
import net.ctd.ctdmod.formation.ActiveFormation;
import net.ctd.ctdmod.formation.FormationManager;
import net.ctd.ctdmod.formation.rune.RuneValues;
import net.ctd.ctdmod.formation.rune.effect.HarvestToInventoryEffect;
import net.minecraft.Util;
import net.minecraft.core.BlockPos;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.tags.TagKey;
import net.minecraft.util.RandomSource;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;
import net.minecraft.world.level.block.state.properties.DoubleBlockHalf;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.event.level.BlockDropsEvent;
import net.neoforged.neoforge.event.level.BlockEvent;

/** Applies to harvests and farmland what the runes of a formation bring them, and teaches its owner. */
@EventBusSubscriber(modid = CTDMod.MODID)
public final class HarvestHandler {
    /** Plants that give more once they are grown. Those that can be put back at once would give items for ever. */
    static final TagKey<Block> HARVESTED = TagKey.create(Registries.BLOCK,
            ResourceLocation.fromNamespaceAndPath(CTDMod.MODID, "harvested_crops"));


    private HarvestHandler() {
    }

    @SubscribeEvent
    public static void onDrops(BlockDropsEvent event) {
        List<ItemEntity> drops = event.getDrops();
        // Once grown, they do not need random ticks any more
        if (drops.isEmpty() || !event.getState().is(HARVESTED) || event.getState().isRandomlyTicking()) {
            return;
        }
        RandomSource random = event.getLevel().getRandom();
        if (random.nextFloat() < chance(event.getLevel(), event.getPos(), RuneValues.HARVEST_CHANCE)) {
            Util.getRandom(drops, random).getItem().grow(1);
        }
        if (event.getBreaker() instanceof Player player) {
            if (random.nextFloat() < chance(event.getLevel(), event.getPos(), RuneValues.REPLANT_CHANCE)) {
                replant(event);
            }
            if (goesToInventory(event)) {
                drops.removeIf(drop -> pickUp(player, drop.getItem()));
            }
            FormationManager.at(event.getLevel(), event.getPos().getCenter()).stream()
                    .filter(formation -> formation.formation().effect() instanceof EternalSpringEffect)
                    .forEach(ActiveFormation::onUsed);
        }
    }

    /** Puts the plant back, with one of the seeds it gave. Does nothing if it gave none. */
    private static void replant(BlockDropsEvent event) {
        ServerLevel level = event.getLevel();
        BlockPos pos = event.getPos();
        BlockState young = PlantAge.youngest(event.getState());
        Item seed = young.getBlock().getCloneItemStack(level, pos, young).getItem();
        Optional<ItemEntity> seeds = event.getDrops().stream().filter(drop -> drop.getItem().is(seed)).findFirst();
        if (seeds.isPresent() && level.isEmptyBlock(pos) && young.canSurvive(level, pos)) {
            seeds.get().getItem().shrink(1);
            event.getDrops().removeIf(drop -> drop.getItem().isEmpty());
            level.setBlockAndUpdate(pos, young);
        }
    }

    /** Whether a plant can give a full harvest. The lower half of a tall one counts for both. */
    public static boolean isRipe(BlockState plant) {
        return plant.is(HARVESTED) && !plant.isRandomlyTicking() && !isUpperHalf(plant);
    }

    private static boolean isUpperHalf(BlockState plant) {
        return plant.getOptionalValue(BlockStateProperties.DOUBLE_BLOCK_HALF)
                .filter(half -> half == DoubleBlockHalf.UPPER).isPresent();
    }

    /**
     * Harvests a ripe plant without anyone, and puts it back with one of its seeds. The harvest falls on the ground. Qi cuts as
     * cleanly as jade: spirit herbs stay pure.
     *
     * @param times what the harvest is multiplied by
     */
    public static void harvest(ServerLevel level, BlockPos pos, int times) {
        BlockState plant = level.getBlockState(pos);
        List<ItemStack> drops = new ArrayList<>(Block.getDrops(plant, level, pos, null, null, CTDHerbs.JADE_SHEARS.stack(1)));
        drops.forEach(drop -> drop.setCount(drop.getCount() * times));
        RandomSource random = level.getRandom();
        if (!drops.isEmpty() && random.nextFloat() < chance(level, pos, RuneValues.HARVEST_CHANCE)) {
            Util.getRandom(drops, random).grow(1);
        }
        BlockState young = PlantAge.youngest(plant);
        Item seed = young.getBlock().getCloneItemStack(level, pos, young).getItem();
        drops.stream().filter(drop -> drop.is(seed)).findFirst().ifPresent(drop -> drop.shrink(1));
        if (plant.hasProperty(BlockStateProperties.DOUBLE_BLOCK_HALF)) { // Or both halves would break
            level.setBlock(pos.above(), Blocks.AIR.defaultBlockState(),
                    Block.UPDATE_CLIENTS | Block.UPDATE_KNOWN_SHAPE);
        }
        level.setBlockAndUpdate(pos, young);
        drops.forEach(drop -> Block.popResource(level, pos, drop));
    }

    private static boolean goesToInventory(BlockDropsEvent event) {
        return FormationManager.at(event.getLevel(), event.getPos().getCenter()).stream().anyMatch(
                formation -> formation.runes().effects(HarvestToInventoryEffect.class).findAny().isPresent());
    }

    /** Whether the player had enough room for all of it. If not, the rest is left in the stack. */
    private static boolean pickUp(Player player, ItemStack harvest) {
        int count = harvest.getCount();
        player.getInventory().add(harvest);
        if (harvest.getCount() < count) {
            player.level().playSound(null, player.blockPosition(), SoundEvents.ITEM_PICKUP, SoundSource.PLAYERS, 0.2f,
                    1.5f);
        }
        return harvest.isEmpty();
    }

    @SubscribeEvent
    public static void onTrample(BlockEvent.FarmlandTrampleEvent event) {
        if (event.getLevel() instanceof ServerLevel level
                && level.getRandom().nextFloat() < chance(level, event.getPos(), RuneValues.FARMLAND_CHANCE)) {
            event.setCanceled(true);
        }
    }

    /** The best chance given by the formations of a place. */
    private static float chance(ServerLevel level, BlockPos pos, ResourceLocation value) {
        Optional<ActiveFormation> best = FormationManager.strongestAt(level, pos.getCenter(),
                formation -> chance(formation, value));
        return best.map(formation -> chance(formation, value)).orElse(0f);
    }

    private static float chance(ActiveFormation formation, ResourceLocation value) {
        return formation.runes().change(value, 0, formation.efficiency());
    }
}
