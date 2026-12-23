package net.ctd.ctdmod.worldgen;

import net.ctd.ctdmod.core.definition.CTDBlocks;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.tags.BlockTags;
import net.minecraft.util.Mth;
import net.minecraft.util.RandomSource;
import net.minecraft.world.level.WorldGenLevel;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.levelgen.feature.Feature;
import net.minecraft.world.level.levelgen.feature.FeaturePlaceContext;
import net.minecraft.world.level.levelgen.feature.configurations.NoneFeatureConfiguration;

/**
 * Veine Spirituelle : une petite salle à sol plat, où des veines de Qi partent du centre et remontent les parois,
 * avec quelques Pierres d'Esprit au sol.
 */
public class SpiritVeinFeature extends Feature<NoneFeatureConfiguration> {

    /** Demi-côté de la zone examinée ; reste dans les chunks que la génération autorise à modifier. */
    private static final int PORTEE = 7;
    /** Profondeur du sol sous le centre de la salle. */
    private static final int SOL = 2;
    /** Part minimale de roche dans l'enveloppe de la salle : elle s'ouvre peu sur les grottes voisines. */
    private static final float ROCHE_MIN = .85F;

    public SpiritVeinFeature() {
        super(NoneFeatureConfiguration.CODEC);
    }

    @Override
    public boolean place(FeaturePlaceContext<NoneFeatureConfiguration> context) {
        WorldGenLevel level = context.level();
        RandomSource random = context.random();
        BlockPos centre = context.origin();
        float rx = 3.6F + random.nextFloat() * 1.6F;
        float ry = 2.8F + random.nextFloat() * .8F;
        float rz = 3.6F + random.nextFloat() * 1.6F;

        if (!enPleineRoche(level, centre, rx, ry, rz)) {
            return false;
        }
        creuser(level, random, centre, rx, ry, rz);
        int branches = 5 + random.nextInt(3);
        float depart = random.nextFloat() * Mth.TWO_PI;
        for (int i = 0; i < branches; i++) {
            tracerVeine(level, random, centre, depart + Mth.TWO_PI * i / branches);
        }
        for (int i = 0; i < 6; i++) {
            poserPierre(level, random, centre);
        }
        return true;
    }

    /** Distance au centre, 1 sur la paroi. */
    private static float ellipse(BlockPos p, BlockPos centre, float rx, float ry, float rz) {
        return Mth.sqrt(Mth.square((p.getX() - centre.getX()) / rx) + Mth.square((p.getY() - centre.getY()) / ry)
            + Mth.square((p.getZ() - centre.getZ()) / rz));
    }

    private static Iterable<BlockPos> zone(BlockPos centre) {
        return BlockPos.betweenClosed(centre.offset(-PORTEE, -PORTEE, -PORTEE), centre.offset(PORTEE, PORTEE, PORTEE));
    }

    private static boolean enPleineRoche(WorldGenLevel level, BlockPos centre, float rx, float ry, float rz) {
        int enveloppe = 0;
        int roche = 0;
        for (BlockPos p : zone(centre)) {
            float e = ellipse(p, centre, rx, ry, rz);
            if (e > 1.45F) {
                continue;
            }
            BlockState state = level.getBlockState(p);
            if (!state.getFluidState().isEmpty()) {
                return false;
            }
            if (e >= 1) {
                enveloppe++;
                roche += state.isSolidRender(level, p) ? 1 : 0;
            }
        }
        return roche >= enveloppe * ROCHE_MIN;
    }

    private void creuser(WorldGenLevel level, RandomSource random, BlockPos centre, float rx, float ry, float rz) {
        for (BlockPos p : zone(centre)) {
            if (p.getY() >= centre.getY() - SOL && ellipse(p, centre, rx, ry, rz) + random.nextFloat() * .12F < 1) {
                remplacer(level, p, Blocks.CAVE_AIR.defaultBlockState());
            }
        }
    }

    /** Suit la paroi depuis le milieu du sol jusqu'en haut d'un mur, en serpentant. */
    private void tracerVeine(WorldGenLevel level, RandomSource random, BlockPos centre, float direction) {
        float ondulation = (random.nextFloat() - .5F) * 1.4F;
        float sommet = 5 + random.nextFloat() * 50;
        for (float site = -90; site < sommet; site += 3) {
            float lacet = direction + ondulation * Mth.sin((site + 90) * .05F);
            BlockPos paroi = paroi(level, centre, lacet, site * Mth.DEG_TO_RAD);
            if (paroi != null) {
                remplacer(level, paroi, CTDBlocks.SPIRIT_VEIN.block().defaultBlockState());
            }
        }
    }

    private void poserPierre(WorldGenLevel level, RandomSource random, BlockPos centre) {
        BlockPos sol = paroi(level, centre, random.nextFloat() * Mth.TWO_PI, -(28 + random.nextFloat() * 20) * Mth.DEG_TO_RAD);
        if (sol != null && level.isEmptyBlock(sol.above()) && level.getBlockState(sol).isFaceSturdy(level, sol, Direction.UP)) {
            level.setBlock(sol.above(), CTDBlocks.SPIRIT_STONES.block().defaultBlockState(), Block.UPDATE_CLIENTS);
        }
    }

    /** Premier bloc plein rencontré depuis le centre, ou {@code null} si la salle est ouverte de ce côté. */
    private static BlockPos paroi(WorldGenLevel level, BlockPos centre, float lacet, float site) {
        for (float d = 1; d < PORTEE; d += .25F) {
            BlockPos p = centre.offset(Math.round(d * Mth.cos(site) * Mth.cos(lacet)), Math.round(d * Mth.sin(site)),
                Math.round(d * Mth.cos(site) * Mth.sin(lacet)));
            if (level.getBlockState(p).isSolidRender(level, p)) {
                return p;
            }
        }
        return null;
    }

    private void remplacer(WorldGenLevel level, BlockPos p, BlockState state) {
        safeSetBlock(level, p, state, ancien -> !ancien.is(BlockTags.FEATURES_CANNOT_REPLACE));
    }
}
