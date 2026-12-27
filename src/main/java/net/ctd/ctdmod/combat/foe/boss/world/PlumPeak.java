package net.ctd.ctdmod.combat.foe.boss.world;

import java.util.Set;

import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.util.Mth;
import net.minecraft.util.RandomSource;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.LeavesBlock;
import net.minecraft.world.level.block.PinkPetalsBlock;
import net.minecraft.world.level.block.RotatedPillarBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.levelgen.synth.SimplexNoise;
import net.minecraft.world.phys.Vec3;

/** Mount Hua: the flat top of a mountain over the clouds, with an old cherry tree on its edge whose branches hang over it. */
final class PlumPeak implements Places.Place {
    static final String KEY = "plum_peak";
    private static final int QUIET = Block.UPDATE_CLIENTS | Block.UPDATE_KNOWN_SHAPE | Block.UPDATE_SUPPRESS_DROPS;
    private static final long SEED = 24;

    /** Where one can stand, and how far the ground goes, in blocks. */
    private static final int ARENA = 25;
    private static final int TOP = 31;
    private static final int WALL = 26;
    /** How deep the mountain goes: the clouds hide the rest. */
    private static final int DEEP = 52;
    private static final int THICK = 4;
    /** The terrace of the duels, in its middle, and the flower on it. */
    private static final int TERRACE = 11;
    private static final double FLOWER = 7.5;
    /** The tree stands outside of what one can reach. */
    private static final double TREE = 30;
    private static final int TRUNK = 24;
    private static final int CEILING = TRUNK - 6;
    /** All that belongs over the ground. */
    private static final Set<Block> OWN = Set.of(Blocks.BARRIER, Blocks.PINK_PETALS, Blocks.CHERRY_WOOD, Blocks.CHERRY_LEAVES, Blocks.CALCITE, Blocks.DIORITE, Blocks.STONE, Blocks.ANDESITE);

    @Override
    public void build(ServerLevel level, BlockPos middle) {
        SimplexNoise noise = new SimplexNoise(RandomSource.create(SEED));
        RandomSource random = RandomSource.create(SEED);
        for (int x = -96; x <= 96; x += 16) {
            for (int z = -96; z <= 96; z += 16) {
                level.getChunkAt(middle.offset(x, 0, z));
            }
        }
        mountain(level, middle, noise);
        ground(level, middle, noise, random);
        tree(level, middle, random);
        for (int i = 0; i < 6; i++) {
            double angle = Mth.TWO_PI * (i + 0.95) / 6;
            rock(level, middle.offset(Mth.floor(Math.cos(angle) * 28), 0, Mth.floor(Math.sin(angle) * 28)), 2 + i % 3, noise);
        }
        wall(level, middle);
    }

    /** Plants may have grown over the ground. */
    @Override
    public void tidy(ServerLevel level, BlockPos middle) {
        for (BlockPos pos : BlockPos.betweenClosed(middle.offset(-TOP, 0, -TOP), middle.offset(TOP, CEILING - 1, TOP))) {
            BlockState there = level.getBlockState(pos);
            if (!there.isAir() && !OWN.contains(there.getBlock())) {
                put(level, pos.immutable(), Blocks.AIR.defaultBlockState());
            }
        }
    }

    private static void put(ServerLevel level, BlockPos pos, BlockState state) {
        level.setBlock(pos, state, QUIET);
    }

    /** How far the ground goes that deep, one way. */
    private static double reach(SimplexNoise noise, double angle, int deep) {
        double ridges = noise.getValue(Math.cos(angle) * 2.2, Math.sin(angle) * 2.2) * (1.5 + deep * 0.16);
        double ledges = 1.6 * noise.getValue(angle * 1.3, deep * 0.16);
        return TOP + deep * 0.42 + ridges + ledges;
    }

    /** Only its skin: nobody goes inside. */
    private static void mountain(ServerLevel level, BlockPos middle, SimplexNoise noise) {
        int widest = TOP + DEEP;
        for (int x = -widest; x <= widest; x++) {
            for (int z = -widest; z <= widest; z++) {
                double far = Math.sqrt(x * x + z * z);
                double angle = Math.atan2(z, x);
                for (int deep = 1; deep <= DEEP; deep++) {
                    double edge = reach(noise, angle, deep);
                    if (far <= edge && (deep <= THICK || far > edge - THICK)) {
                        put(level, middle.offset(x, -deep, z), stone(noise, x, deep, z));
                    }
                }
            }
        }
    }

    private static BlockState stone(SimplexNoise noise, int x, int deep, int z) {
        double kind = noise.getValue(x * 0.07, deep * 0.22) + 0.6 * noise.getValue(z * 0.07 + 40, deep * 0.22);
        return (kind > 0.55 ? Blocks.CALCITE : kind > 0.1 ? Blocks.DIORITE : kind > -0.5 ? Blocks.STONE : Blocks.ANDESITE).defaultBlockState();
    }

    private static void ground(ServerLevel level, BlockPos middle, SimplexNoise noise, RandomSource random) {
        for (int x = -TOP - 4; x <= TOP + 4; x++) {
            for (int z = -TOP - 4; z <= TOP + 4; z++) {
                double far = Math.sqrt(x * x + z * z);
                double angle = Math.atan2(z, x);
                if (far > reach(noise, angle, 1)) {
                    continue;
                }
                BlockPos pos = middle.offset(x, -1, z);
                if (far <= TERRACE) {
                    put(level, pos, terrace(far, angle));
                } else {
                    double kind = noise.getValue(x * 0.09, z * 0.09);
                    put(level, pos, (kind > 0.45 ? Blocks.STONE : kind < -0.55 ? Blocks.MOSS_BLOCK : Blocks.GRASS_BLOCK).defaultBlockState());
                    // thicker near the tree
                    double petals = 0.10 + 0.45 * Math.max(0, 1 - Math.hypot(x, z + TREE) / 24);
                    if (kind <= 0.45 && random.nextFloat() < petals) {
                        put(level, pos.above(), Blocks.PINK_PETALS.defaultBlockState().setValue(PinkPetalsBlock.AMOUNT, 1 + random.nextInt(4)));
                    }
                }
            }
        }
    }

    /** Stone, with the flower of the sect in it. */
    private static BlockState terrace(double far, double angle) {
        double petal = FLOWER * (0.62 + 0.38 * Math.abs(Math.cos(2.5 * angle)));
        if (far > TERRACE - 1.2) {
            return Blocks.POLISHED_ANDESITE.defaultBlockState();
        }
        if (far < 1.6) {
            return Blocks.POLISHED_DIORITE.defaultBlockState();
        }
        return (far < petal - 1 ? Blocks.CHERRY_PLANKS : far < petal ? Blocks.STRIPPED_CHERRY_WOOD : Blocks.SMOOTH_STONE).defaultBlockState();
    }

    private static void rock(ServerLevel level, BlockPos foot, int size, SimplexNoise noise) {
        for (BlockPos pos : BlockPos.betweenClosed(foot.offset(-size, -1, -size), foot.offset(size, 2 * size, size))) {
            double off = Math.sqrt(foot.distSqr(new BlockPos(pos.getX(), foot.getY() + (pos.getY() - foot.getY()) / 2, pos.getZ())));
            if (off < size * (0.8 + 0.25 * noise.getValue(pos.getX() * 0.4, pos.getZ() * 0.4 + pos.getY() * 0.3))) {
                put(level, pos.immutable(), stone(noise, pos.getX(), pos.getY(), pos.getZ()));
            }
        }
    }

    // ------------------------------------------------------------------ the tree

    private static void tree(ServerLevel level, BlockPos middle, RandomSource random) {
        Vec3 foot = Vec3.atBottomCenterOf(middle).add(0, -3, -TREE);
        Vec3 bend = foot.add(3, TRUNK * 0.55, 2);
        Vec3 crown = foot.add(-1, TRUNK, 8);
        limb(level, foot, bend, 4.6, 3.3);
        limb(level, bend, crown, 3.3, 2.2);
        for (int i = 0; i < 7; i++) {                                                    // its roots hold the edge
            double angle = Mth.TWO_PI * i / 7;
            limb(level, foot.add(0, 5, 0), foot.add(Math.cos(angle) * 8.5, 1.2, Math.sin(angle) * 8.5), 2.2, 0.8);
        }
        // branches: most of them go to the middle of the place, high enough not to be in the way
        double[][] ends = {{-14, 5, 9}, {13, 6, 10}, {-5, 9, 17}, {7, 8, 20}, {-18, 2, -3}, {17, 3, -4}, {2, 11, 3}, {-9, 7, -10}, {9, 7, -11}, {-15, 4, 19}, {17, 5, 21}};
        for (double[] end : ends) {
            Vec3 tip = crown.add(end[0], end[1], end[2]);
            Vec3 elbow = crown.lerp(tip, 0.5).add(0, 2.5, 0);
            limb(level, crown, elbow, 1.5, 1.0);
            limb(level, elbow, tip, 1.0, 0.6);
            leaves(level, tip, 6.5, 3.4, random);
            leaves(level, elbow.add(0, 1, 0), 5, 3, random);
        }
        leaves(level, crown.add(0, 5, 0), 9, 4.5, random);
    }

    private static void limb(ServerLevel level, Vec3 from, Vec3 to, double thick, double thin) {
        Vec3 way = to.subtract(from);
        BlockState wood = Blocks.CHERRY_WOOD.defaultBlockState().setValue(RotatedPillarBlock.AXIS,
                net.minecraft.core.Direction.getNearest(way.x, way.y, way.z).getAxis());
        int steps = Mth.ceil(way.length() * 2);
        for (int i = 0; i <= steps; i++) {
            double k = (double) i / steps;
            Vec3 at = from.add(way.scale(k));
            double wide = Mth.lerp(k, thick, thin);
            for (BlockPos pos : BlockPos.betweenClosed(BlockPos.containing(at.subtract(wide, wide, wide)), BlockPos.containing(at.add(wide, wide, wide)))) {
                if (pos.getCenter().distanceTo(at) <= wide) {
                    put(level, pos.immutable(), wood);
                }
            }
        }
    }

    private static void leaves(ServerLevel level, Vec3 at, double wide, double high, RandomSource random) {
        BlockState leaves = Blocks.CHERRY_LEAVES.defaultBlockState().setValue(LeavesBlock.PERSISTENT, true).setValue(LeavesBlock.DISTANCE, 1);
        for (BlockPos pos : BlockPos.betweenClosed(BlockPos.containing(at.subtract(wide, high, wide)), BlockPos.containing(at.add(wide, high, wide)))) {
            Vec3 off = pos.getCenter().subtract(at);
            double out = Math.sqrt((off.x * off.x + off.z * off.z) / (wide * wide) + off.y * off.y / (high * high));
            // rounded above, ragged below
            if (out < 0.8 + 0.2 * random.nextDouble() && (off.y > -0.35 * high || random.nextInt(3) == 0) && level.getBlockState(pos).isAir()) {
                put(level, pos.immutable(), leaves);
            }
        }
    }

    // ------------------------------------------------------------------ what keeps everyone in

    private static void wall(ServerLevel level, BlockPos middle) {
        BlockState barrier = Blocks.BARRIER.defaultBlockState();
        int high = CEILING;
        for (int x = -WALL - 1; x <= WALL + 1; x++) {
            for (int z = -WALL - 1; z <= WALL + 1; z++) {
                double far = Math.sqrt(x * x + z * z);
                if (far <= ARENA || far > WALL + 0.8) {
                    if (far <= ARENA) {
                        putIn(level, middle.offset(x, high, z), barrier);
                    }
                    continue;
                }
                for (int y = 0; y <= high; y++) {
                    putIn(level, middle.offset(x, y, z), barrier);
                }
            }
        }
    }

    private static void putIn(ServerLevel level, BlockPos pos, BlockState barrier) {
        BlockState there = level.getBlockState(pos);
        if (there.isAir() || there.is(Blocks.PINK_PETALS)) {
            put(level, pos, barrier);
        }
    }
}
