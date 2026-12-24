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
            if (state.is(PLANTS) && state.isRandomlyTicking()
                    && FormationManager.isStrongestAt(formation, pos.getCenter(), PlantGrowth::addedSpeedOf)) {
                state.randomTick(level, pos, random);
            }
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
