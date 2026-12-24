package net.ctd.ctdmod.formation.rune.effect;

import com.mojang.serialization.MapCodec;
import com.mojang.serialization.codecs.RecordCodecBuilder;

import net.ctd.ctdmod.CTDMod;
import net.ctd.ctdmod.formation.ActiveFormation;
import net.ctd.ctdmod.formation.FormationManager;
import net.ctd.ctdmod.formation.FormationShape;
import net.minecraft.core.BlockPos;
import net.minecraft.core.registries.Registries;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.tags.TagKey;
import net.minecraft.util.ExtraCodecs;
import net.minecraft.util.RandomSource;
import net.minecraft.world.level.GameRules;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.chunk.LevelChunkSection;

/**
 * Makes the plants of the zone grow faster, by giving some more of the random ticks of the game. Overlapping zones do
 * not add up: the strongest one counts.
 *
 * @param speed share of the normal speed added to it
 */
public record GrowPlantsEffect(float speed) implements RuneEffect {
    public static final TagKey<Block> PLANTS = TagKey.create(Registries.BLOCK,
            ResourceLocation.fromNamespaceAndPath(CTDMod.MODID, "grown_by_runes"));

    private static final int TICKS_PER_SECOND = 20;

    public static final MapCodec<GrowPlantsEffect> CODEC = RecordCodecBuilder.mapCodec(instance -> instance.group(
            ExtraCodecs.POSITIVE_FLOAT.fieldOf("speed").forGetter(GrowPlantsEffect::speed)
    ).apply(instance, GrowPlantsEffect::new));

    @Override
    public MapCodec<GrowPlantsEffect> codec() {
        return CODEC;
    }

    @Override
    public Component describe(float strength) {
        return RuneEffect.line("grow_plants", RuneEffect.number(speed * strength * 100));
    }

    @Override
    public void tick(ActiveFormation formation, ServerLevel level, float strength) {
        FormationShape shape = formation.shape();
        RandomSource random = level.getRandom();
        // The game gives this many random ticks to each block section, all over its blocks
        float ticksPerBlock = (float) level.getGameRules().getInt(GameRules.RULE_RANDOMTICKING) * TICKS_PER_SECOND
                / LevelChunkSection.SECTION_SIZE;
        float expected = ticksPerBlock * shape.volume() * speed * strength * formation.efficiency();
        int count = (int) expected + (random.nextFloat() < expected % 1 ? 1 : 0);
        for (int i = 0; i < count; i++) {
            BlockPos pos = shape.randomPosition(random);
            if (!level.isLoaded(pos) || !level.shouldTickBlocksAt(pos)) {
                continue;
            }
            BlockState state = level.getBlockState(pos);
            if (state.is(PLANTS) && state.isRandomlyTicking()
                    && FormationManager.isStrongestAt(formation, pos.getCenter(), GrowPlantsEffect::powerOf)) {
                state.randomTick(level, pos, random);
            }
        }
    }

    private static double powerOf(ActiveFormation formation) {
        return formation.efficiency() * formation.runes().effects(GrowPlantsEffect.class)
                .mapToDouble(applied -> applied.effect().speed() * applied.strength()).sum();
    }
}
