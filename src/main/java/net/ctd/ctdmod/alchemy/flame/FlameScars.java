package net.ctd.ctdmod.alchemy.flame;

import java.util.Optional;

import net.ctd.ctdmod.CTDMod;
import net.ctd.ctdmod.combat.foe.boss.world.BossWorld;
import net.minecraft.core.BlockPos;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.tags.TagKey;
import net.minecraft.util.Mth;
import net.minecraft.util.RandomSource;
import net.minecraft.world.level.GameRules;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.BonemealableBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.levelgen.Heightmap;
import net.minecraft.world.level.material.Fluids;
import net.minecraft.world.phys.Vec3;

/**
 * What the greatest flames do to the land. Only wild ground suffers ({@link #TAG}), never what players build, and only
 * where the {@code mobGriefing} rule allows it.
 */
final class FlameScars {
    static final TagKey<Block> TAG = TagKey.create(Registries.BLOCK, ResourceLocation.fromNamespaceAndPath(CTDMod.MODID, "flame_scars"));
    /** How far above and below a place the plants are looked for. */
    private static final int LEVELS = 3;

    private FlameScars() {
    }

    private static boolean allowed(ServerLevel level) {
        return !BossWorld.is(level) && level.getGameRules().getBoolean(GameRules.RULE_MOBGRIEFING);
    }

    /** A bowl of ground is gone. */
    static void crater(ServerLevel level, Vec3 centre, float radius) {
        if (!allowed(level)) {
            return;
        }
        BlockPos middle = BlockPos.containing(centre);
        int reach = Mth.ceil(radius);
        for (BlockPos pos : BlockPos.betweenClosed(middle.offset(-reach, -reach, -reach), middle.offset(reach, reach, reach))) {
            double depth = (pos.getY() + 0.5 - centre.y) * 1.8;                   // wider than deep
            double far = Math.sqrt(Mth.square(pos.getX() + 0.5 - centre.x) + Mth.square(pos.getZ() + 0.5 - centre.z) + depth * depth);
            if (far < radius - level.random.nextFloat() * 0.6f && level.getBlockState(pos).is(TAG)) {
                level.setBlock(pos.immutable(), Blocks.AIR.defaultBlockState(), Block.UPDATE_ALL);
            }
        }
    }

    /** The top of the ground somewhere in this circle, if it can be torn off. */
    static Optional<BlockPos> loose(ServerLevel level, Vec3 centre, float radius) {
        if (!allowed(level)) {
            return Optional.empty();
        }
        BlockPos top = level.getHeightmapPos(Heightmap.Types.MOTION_BLOCKING, somewhere(level.random, centre, radius)).below();
        return Math.abs(top.getY() - centre.y) < radius && level.getBlockState(top).is(TAG) ? Optional.of(top) : Optional.empty();
    }

    /** Still water turns to ice, that melts later. */
    static void freeze(ServerLevel level, Vec3 centre, float radius) {
        if (!allowed(level)) {
            return;
        }
        int reach = Mth.ceil(radius);
        BlockPos middle = BlockPos.containing(centre);
        for (BlockPos pos : BlockPos.betweenClosed(middle.offset(-reach, -LEVELS, -reach), middle.offset(reach, 1, reach))) {
            if (level.getBlockState(pos).is(Blocks.WATER) && level.getFluidState(pos).is(Fluids.WATER) && level.isEmptyBlock(pos.above())
                    && pos.distToCenterSqr(centre.x, pos.getY() + 0.5, centre.z) < radius * radius) {
                level.setBlockAndUpdate(pos.immutable(), Blocks.FROSTED_ICE.defaultBlockState());
                level.scheduleTick(pos.immutable(), Blocks.FROSTED_ICE, Mth.nextInt(level.random, 100, 200));
            }
        }
    }

    /** Plants grow at a few places of this circle, as with bone meal; bare grass stays bare. */
    static void grow(ServerLevel level, Vec3 centre, float radius, int places) {
        if (BossWorld.is(level)) {
            return;                                                             // such a place stays as it is
        }
        for (int i = 0; i < places; i++) {
            BlockPos column = somewhere(level.random, centre, radius);
            for (int dy = LEVELS; dy >= -LEVELS; dy--) {
                BlockPos pos = column.above(dy);
                BlockState state = level.getBlockState(pos);
                if (state.getBlock() instanceof BonemealableBlock plant && !state.is(Blocks.GRASS_BLOCK) && plant.isValidBonemealTarget(level, pos, state)) {
                    if (plant.isBonemealSuccess(level, level.random, pos, state)) {
                        plant.performBonemeal(level, level.random, pos, state);
                    }
                    level.levelEvent(net.minecraft.world.level.block.LevelEvent.PARTICLES_AND_SOUND_PLANT_GROWTH, pos, 5);
                    break;
                }
            }
        }
    }

    private static BlockPos somewhere(RandomSource random, Vec3 centre, float radius) {
        double angle = random.nextDouble() * Mth.TWO_PI;
        double far = radius * Math.sqrt(random.nextDouble());
        return BlockPos.containing(centre.x + Math.cos(angle) * far, centre.y, centre.z + Math.sin(angle) * far);
    }
}
