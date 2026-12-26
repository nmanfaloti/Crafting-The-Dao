package net.ctd.ctdmod.formation.effect;

import net.ctd.ctdmod.CTDMod;
import net.ctd.ctdmod.formation.ActiveFormation;
import net.ctd.ctdmod.formation.FormationManager;
import net.ctd.ctdmod.formation.FormationShape;
import net.ctd.ctdmod.formation.rune.effect.GrowPlantsEffect;
import net.minecraft.core.BlockPos;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.tags.TagKey;
import net.minecraft.util.RandomSource;
import net.minecraft.world.level.GameRules;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.BonemealableBlock;
import net.minecraft.world.level.block.CropBlock;
import net.minecraft.world.level.block.StemBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.chunk.LevelChunkSection;

/**
 * Makes the plants of a zone grow faster, by giving some more of the random ticks of the game. Overlapping zones do not
 * add up: the strongest one counts.
 */
public final class PlantGrowth {
    private static final TagKey<Block> PLANTS = TagKey.create(Registries.BLOCK,
            ResourceLocation.fromNamespaceAndPath(CTDMod.MODID, "grown_by_runes"));

    private PlantGrowth() {
    }

    /**
     * Gives the plants of the zone what they gain during some ticks.
     *
     * @param speed share of the normal speed added to it, which is only a part of what the formation adds if both its
     *              effect and its runes make plants grow
     */
    public static void grow(ActiveFormation formation, ServerLevel level, float speed, int ticks) {
        FormationShape shape = formation.shape();
        RandomSource random = level.getRandom();
        // The game gives this many random ticks to each block section, all over its blocks
        float ticksPerBlock = (float) level.getGameRules().getInt(GameRules.RULE_RANDOMTICKING) * ticks
                / LevelChunkSection.SECTION_SIZE;
        float expected = ticksPerBlock * shape.volume() * speed;
        int count = (int) expected + (random.nextFloat() < expected % 1 ? 1 : 0);
        for (int i = 0; i < count; i++) {
            BlockPos pos = shape.randomPosition(random);
            if (!shape.contains(pos.getCenter()) || !level.isLoaded(pos) || !level.shouldTickBlocksAt(pos)) {
                continue;
            }
            BlockState state = level.getBlockState(pos);
            if (canGrow(state)
                    && FormationManager.isStrongestAt(formation, pos.getCenter(), PlantGrowth::addedSpeedOf)) {
                state.randomTick(level, pos, random);
            }
        }
    }

    /** Whether it is a plant that can still grow. */
    public static boolean canGrow(BlockState state) {
        return state.is(PLANTS) && state.isRandomlyTicking();
    }

    /** Makes a plant that can still grow one stage larger, or one block higher if it has no stages. */
    public static void growOneStage(ServerLevel level, BlockPos pos) {
        BlockState plant = level.getBlockState(pos);
        RandomSource random = level.getRandom();
        if (plant.getBlock() instanceof CropBlock crop) {
            level.setBlock(pos, crop.getStateForAge(crop.getAge(plant) + 1), Block.UPDATE_CLIENTS);
        } else if (plant.getBlock() instanceof BonemealableBlock block && !(block instanceof StemBlock)) {
            if (block.isValidBonemealTarget(level, pos, plant)) {
                block.performBonemeal(level, random, pos, plant);
            }
        } else if (plant.is(HarvestHandler.HARVESTED)) {
            PlantAge.next(plant).ifPresentOrElse(next -> level.setBlock(pos, next, Block.UPDATE_CLIENTS),
                    () -> plant.randomTick(level, pos, random)); // A stem may give its fruit
        } else {
            PlantAge.oldest(plant).randomTick(level, pos, random); // Sugar canes and cacti count the ticks this way
        }
    }

    /** All that a formation adds to the speed of plants. */
    private static double addedSpeedOf(ActiveFormation formation) {
        double added = formation.efficiency() * formation.runes().effects(GrowPlantsEffect.class)
                .mapToDouble(applied -> applied.effect().speed() * applied.strength()).sum();
        return formation.formation().effect() instanceof EternalSpringEffect spring
                ? added + spring.addedSpeed(formation) : added;
    }
}
