package net.ctd.ctdmod.formation.effect;

import java.util.Collections;
import java.util.List;
import java.util.Optional;

import net.ctd.ctdmod.CTDMod;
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
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.properties.IntegerProperty;
import net.minecraft.world.level.block.state.properties.Property;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.event.level.BlockDropsEvent;
import net.neoforged.neoforge.event.level.BlockEvent;

/** Applies to harvests and farmland what the runes of a formation bring them, and teaches its owner. */
@EventBusSubscriber(modid = CTDMod.MODID)
public final class HarvestHandler {
    /** Plants that give more once they are grown. Those that can be put back at once would give items for ever. */
    private static final TagKey<Block> HARVESTED = TagKey.create(Registries.BLOCK,
            ResourceLocation.fromNamespaceAndPath(CTDMod.MODID, "harvested_crops"));

    /** Name of the property of the plants of the game that tells how grown they are. */
    private static final String AGE = "age";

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
        BlockState young = youngOf(event.getState());
        Item seed = young.getBlock().getCloneItemStack(level, pos, young).getItem();
        Optional<ItemEntity> seeds = event.getDrops().stream().filter(drop -> drop.getItem().is(seed)).findFirst();
        if (seeds.isPresent() && level.isEmptyBlock(pos) && young.canSurvive(level, pos)) {
            seeds.get().getItem().shrink(1);
            event.getDrops().removeIf(drop -> drop.getItem().isEmpty());
            level.setBlockAndUpdate(pos, young);
        }
    }

    /** The same plant, on the same side of its support, when it starts to grow. */
    private static BlockState youngOf(BlockState grown) {
        for (Property<?> property : grown.getProperties()) {
            if (property instanceof IntegerProperty age && age.getName().equals(AGE)) {
                return grown.setValue(age, Collections.min(age.getPossibleValues()));
            }
        }
        return grown;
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
