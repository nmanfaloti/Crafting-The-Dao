package net.ctd.ctdmod.combat.foe.boss.world;

import java.util.List;

import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.util.Mth;
import net.minecraft.util.RandomSource;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.LanternBlock;
import net.minecraft.world.level.block.LeavesBlock;
import net.minecraft.world.level.block.RotatedPillarBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.core.Direction;
import net.minecraft.world.phys.Vec3;

/** The Tang: a walled garden at night, over the mist, where flowers as high as towers lean over whoever comes in. */
final class PoisonGarden implements Places.Place {
    static final String KEY = "poison_garden";
    private static final int QUIET = Block.UPDATE_CLIENTS | Block.UPDATE_KNOWN_SHAPE | Block.UPDATE_SUPPRESS_DROPS;
    /** All of them are the same garden. */
    private static final long SEED = 7919;

    /** Where one can stand, and how far the ground goes, in blocks. */
    private static final int ARENA = 25;
    private static final int EDGE = 47;
    private static final int CEILING = 18;
    /** How deep what carries it goes in its middle. */
    private static final int DEEP = 26;
    /** The flower of stone in its middle: how long its petals are, and how many. */
    private static final double PETAL = 9;
    private static final int PETALS = 6;
    private static final double PATH = 1.3;
    /** The wall of the garden, its height, and its gates, round as the moon. */
    private static final double WALL = 30;
    private static final int HIGH = 5;
    private static final int GATES = 4;
    private static final double GATE = 2.7;
    private static final double[] GIANTS = {12, 47, 80, 118, 152, 190, 226, 261, 297, 334};
    private static final double[] TREES = {30, 100, 172, 208, 280, 318};
    private static final int POSTS = 12;

    private static final BlockState MOSS = Blocks.MOSS_BLOCK.defaultBlockState();
    private static final BlockState SLAB = Blocks.DEEPSLATE_TILES.defaultBlockState();
    private static final BlockState PALE = Blocks.POLISHED_ANDESITE.defaultBlockState();
    private static final BlockState VIOLET = Blocks.PURPLE_TERRACOTTA.defaultBlockState();
    private static final BlockState PLASTER = Blocks.CALCITE.defaultBlockState();
    private static final BlockState TILE = Blocks.DEEPSLATE_TILES.defaultBlockState();
    private static final BlockState WOOD = Blocks.DARK_OAK_WOOD.defaultBlockState();
    private static final BlockState LEAVES = Blocks.DARK_OAK_LEAVES.defaultBlockState().setValue(LeavesBlock.PERSISTENT, true);
    private static final BlockState GLOW = Blocks.VERDANT_FROGLIGHT.defaultBlockState();
    private static final BlockState WEB = Blocks.COBWEB.defaultBlockState();
    /** What hangs from the trees. */
    private static final List<BlockState> CLUSTERS = List.of(Blocks.PURPLE_WOOL.defaultBlockState(), Blocks.MAGENTA_WOOL.defaultBlockState(), Blocks.PURPLE_CONCRETE_POWDER.defaultBlockState());
    /** What grows at the foot of the wall. */
    private static final List<BlockState> HERBS = List.of(Blocks.ALLIUM.defaultBlockState(), Blocks.ALLIUM.defaultBlockState(), Blocks.WARPED_ROOTS.defaultBlockState(), Blocks.FERN.defaultBlockState(), Blocks.BLUE_ORCHID.defaultBlockState(), Blocks.CRIMSON_ROOTS.defaultBlockState());

    @Override
    public void build(ServerLevel level, BlockPos middle) {
        for (int x = -96; x <= 96; x += 16) {
            for (int z = -96; z <= 96; z += 16) {
                level.getChunkAt(middle.offset(x, 0, z));
            }
        }
        RandomSource random = RandomSource.create(SEED);
        ground(level, middle, random);
        wall(level, middle);
        herbs(level, middle, random);
        posts(level, middle);
        for (double degrees : TREES) {
            tree(level, on(middle, degrees, 35 + random.nextInt(3)), random);
        }
        for (int i = 0; i < GIANTS.length; i++) {
            giant(level, on(middle, GIANTS[i], 37 + i % 3 * 2), middle, 13 + i * 5 % 9, i % 3 == 1);
        }
        webs(level, middle);
        Enclosure.raise(level, middle, ARENA, CEILING, there -> false);
    }

    /** Someone may have left something there. Nothing of its own is over the ground where one can stand. */
    @Override
    public void tidy(ServerLevel level, BlockPos middle) {
        for (BlockPos pos : BlockPos.betweenClosed(middle.offset(-ARENA, 0, -ARENA), middle.offset(ARENA, CEILING - 1, ARENA))) {
            double x = pos.getX() - middle.getX();
            double z = pos.getZ() - middle.getZ();
            if (Math.sqrt(x * x + z * z) <= ARENA && !level.getBlockState(pos).isAir()) {
                put(level, pos.immutable(), Blocks.AIR.defaultBlockState());
            }
        }
    }

    private static void put(ServerLevel level, BlockPos pos, BlockState state) {
        level.setBlock(pos, state, QUIET);
    }

    private static void fill(ServerLevel level, BlockPos pos, BlockState state) {
        if (level.getBlockState(pos).isAir()) {
            put(level, pos, state);
        }
    }

    private static BlockPos on(BlockPos middle, double degrees, double far) {
        double angle = Math.toRadians(degrees);
        return middle.offset((int) Math.round(Math.sin(angle) * far), 0, (int) Math.round(-Math.cos(angle) * far));
    }

    // ------------------------------------------------------------------ the ground

    /** An island in the mist. Only its skin: nobody goes inside. */
    private static void ground(ServerLevel level, BlockPos middle, RandomSource random) {
        for (int x = -EDGE; x <= EDGE; x++) {
            for (int z = -EDGE; z <= EDGE; z++) {
                double angle = Math.atan2(z, x);
                double edge = EDGE - 3 + 1.6 * Math.sin(angle * 5) + 1.2 * Math.sin(angle * 11 + 1);
                double far = Math.sqrt(x * x + z * z);
                if (far > edge) {
                    continue;
                }
                put(level, middle.offset(x, -1, z), floor(x, z, far, random));
                int bottom = (int) (3 + DEEP * Math.pow(1 - far / edge, 0.6) + random.nextInt(3));
                for (int deep = 2; deep <= bottom; deep++) {
                    if (deep <= 3 || deep > bottom - 4) {
                        put(level, middle.offset(x, -deep, z), deep <= 3 ? Blocks.ROOTED_DIRT.defaultBlockState() : random.nextInt(9) == 0 ? Blocks.TUFF.defaultBlockState() : Blocks.DEEPSLATE.defaultBlockState());
                    }
                }
            }
        }
    }

    private static BlockState floor(int x, int z, double far, RandomSource random) {
        double angle = Math.atan2(z, x);
        // a flower of stone, whose petals are rounded
        double petal = PETAL * Math.pow(Math.abs(Math.cos(angle * PETALS / 2)), 0.55);
        if (far < 1.6) {
            return Blocks.OXIDIZED_COPPER.defaultBlockState();
        }
        if (far <= petal) {
            return far > petal - 1.3 ? PALE : VIOLET;
        }
        if (Math.abs(far - PETAL - 2.2) < 0.7 || Math.abs(far - ARENA) < 0.7) {
            return SLAB;
        }
        // four paths go to the gates
        double path = Math.abs(Math.sin(angle * GATES / 2)) / (GATES / 2.0) * far;
        if (far > PETAL + 2 && far < WALL + 3 && path < PATH) {
            return random.nextInt(4) == 0 ? MOSS : random.nextInt(3) == 0 ? Blocks.COBBLED_DEEPSLATE.defaultBlockState() : SLAB;
        }
        double patch = Math.sin(x * 0.31 + 1.7) + Math.sin(z * 0.27 + x * 0.12) + Math.sin((x - z) * 0.17);
        return patch > 1.25 ? Blocks.WARPED_NYLIUM.defaultBlockState() : MOSS;
    }

    // ------------------------------------------------------------------ the garden

    /** Pale plaster under dark tiles, with a round gate at the end of each path. */
    private static void wall(ServerLevel level, BlockPos middle) {
        for (int x = -EDGE; x <= EDGE; x++) {
            for (int z = -EDGE; z <= EDGE; z++) {
                double far = Math.sqrt(x * x + z * z);
                double off = Math.abs(far - WALL);
                double aside = Math.abs(Math.sin(Math.atan2(z, x) * GATES / 2)) / (GATES / 2.0) * far;
                for (int y = 0; y < HIGH && off <= 0.72; y++) {
                    double hole = Math.hypot(aside, y - 1.8);
                    if (hole > GATE) {
                        put(level, middle.offset(x, y, z), hole < GATE + 1 || y == 0 ? SLAB : PLASTER);
                    }
                }
                if (off <= 2.3) {
                    put(level, middle.offset(x, HIGH + (off < 0.8 ? 1 : 0), z), TILE);
                    if (off < 0.8) {
                        put(level, middle.offset(x, HIGH, z), WOOD);
                    }
                }
            }
        }
    }

    private static void herbs(ServerLevel level, BlockPos middle, RandomSource random) {
        for (int x = -EDGE; x <= EDGE; x++) {
            for (int z = -EDGE; z <= EDGE; z++) {
                double far = Math.sqrt(x * x + z * z);
                boolean bed = far > ARENA + 1.9 && far < WALL - 0.7;
                BlockPos at = middle.offset(x, 0, z);
                if ((bed ? random.nextInt(5) < 3 : far > WALL && random.nextInt(6) == 0) && level.getBlockState(at.below()).is(MOSS.getBlock())) {
                    fill(level, at, HERBS.get(random.nextInt(HERBS.size())));
                }
            }
        }
    }

    /** Their light is cold: a warm one belongs to the lanterns that protect. */
    private static void posts(ServerLevel level, BlockPos middle) {
        for (int i = 0; i < POSTS; i++) {
            BlockPos foot = on(middle, 360.0 * (i + 0.5) / POSTS, 27.7);
            for (int y = 0; y < 4; y++) {
                put(level, foot.above(y), Blocks.DARK_OAK_FENCE.defaultBlockState());
            }
            Direction in = Direction.getNearest(middle.getX() - foot.getX(), 0, middle.getZ() - foot.getZ());
            put(level, foot.above(4), WOOD);
            put(level, foot.above(4).relative(in.getClockWise()), Blocks.DARK_OAK_WOOD.defaultBlockState().setValue(RotatedPillarBlock.AXIS, in.getClockWise().getAxis()));
            put(level, foot.above(3).relative(in.getClockWise()), Blocks.SOUL_LANTERN.defaultBlockState().setValue(LanternBlock.HANGING, true));
        }
    }

    /** An old wisteria: a bent trunk, a wide crown, and all that hangs from it. */
    private static void tree(ServerLevel level, BlockPos foot, RandomSource random) {
        int high = 9 + random.nextInt(4);
        double lean = random.nextDouble() * Mth.TWO_PI;
        BlockPos top = foot;
        for (int y = 0; y <= high; y++) {
            double bend = 2.2 * Math.sin(y * 0.45);
            top = foot.offset((int) Math.round(Math.cos(lean) * bend), y, (int) Math.round(Math.sin(lean) * bend));
            put(level, top, WOOD);
            if (y < high / 2) {
                put(level, top.east(), WOOD);
                put(level, top.south(), WOOD);
            }
        }
        int wide = 6;
        for (int x = -wide; x <= wide; x++) {
            for (int z = -wide; z <= wide; z++) {
                double far = Math.sqrt(x * x + z * z) + random.nextDouble() * 0.8;
                if (far > wide) {
                    continue;
                }
                int dome = (int) Math.round(3 * Math.sqrt(1 - Math.min(1, far * far / (wide * wide))));
                for (int y = -1; y <= dome; y++) {
                    if (y >= dome - 1) {
                        fill(level, top.offset(x, y, z), LEAVES);
                    }
                }
                if (random.nextInt(3) == 0) {
                    int hangs = 2 + random.nextInt(5);
                    BlockState cluster = CLUSTERS.get(random.nextInt(CLUSTERS.size()));
                    for (int y = 0; y < hangs; y++) {
                        fill(level, top.offset(x, dome - 2 - y, z), y == 0 ? LEAVES : cluster);
                    }
                }
            }
        }
    }

    /** A flower as high as a tower, that looks down to the middle of the garden. */
    private static void giant(ServerLevel level, BlockPos foot, BlockPos middle, int high, boolean green) {
        Vec3 in = new Vec3(middle.getX() - foot.getX(), 0, middle.getZ() - foot.getZ()).normalize();
        Vec3 head = Vec3.ZERO;
        for (double along = 0; along <= 1; along += 0.4 / high) {
            // it goes straight up, then bows
            head = Vec3.atCenterOf(foot).add(in.scale(5.5 * along * along * along)).add(0, high * (along - 0.12 * Math.pow(along, 6)), 0);
            put(level, BlockPos.containing(head), Blocks.WARPED_HYPHAE.defaultBlockState());
            if (along < 0.35) {
                put(level, BlockPos.containing(head).east(), Blocks.WARPED_HYPHAE.defaultBlockState());
                put(level, BlockPos.containing(head).south(), Blocks.WARPED_HYPHAE.defaultBlockState());
            }
        }
        Vec3 axis = in.add(0, -0.45, 0).normalize();
        Vec3 side = axis.cross(new Vec3(0, 1, 0)).normalize();
        Vec3 up = side.cross(axis);
        BlockState deep = (green ? Blocks.CYAN_TERRACOTTA : Blocks.PURPLE_CONCRETE).defaultBlockState();
        BlockState pale = (green ? Blocks.WARPED_WART_BLOCK : Blocks.MAGENTA_CONCRETE).defaultBlockState();
        double size = 6.5;
        for (int petal = 0; petal < PETALS; petal++) {
            double angle = Mth.TWO_PI * petal / PETALS + 0.26;
            Vec3 out = side.scale(Math.cos(angle)).add(up.scale(Math.sin(angle)));
            Vec3 across = axis.cross(out);
            for (double along = 0; along <= 1; along += 0.06) {
                // it opens forwards, then curls back
                Vec3 at = head.add(out.scale(size * along)).add(axis.scale(2.6 * Math.sin(along * 3.6)));
                double half = 1.9 * Math.sin(Math.PI * (0.12 + 0.86 * along));
                for (double off = -half; off <= half; off += 0.4) {
                    put(level, BlockPos.containing(at.add(across.scale(off))), Math.abs(off) > half - 0.55 || along > 0.88 ? pale : deep);
                }
            }
        }
        for (int i = 0; i < 9; i++) {
            Vec3 at = head.add(axis.scale(1 + i % 3)).add(side.scale(0.9 * Math.cos(i * 2.4))).add(up.scale(0.9 * Math.sin(i * 2.4)));
            put(level, BlockPos.containing(at), GLOW);
        }
    }

    /** Some are tense from one flower to the next: someone else lives here. */
    private static void webs(ServerLevel level, BlockPos middle) {
        for (int i = 0; i < GIANTS.length; i += 2) {
            Vec3 from = Vec3.atCenterOf(on(middle, GIANTS[i], 37 + i % 3 * 2)).add(0, 9, 0);
            Vec3 to = Vec3.atCenterOf(on(middle, GIANTS[i + 1], 37 + (i + 1) % 3 * 2)).add(0, 8, 0);
            for (int line = 0; line < 4; line++) {
                for (double along = 0; along <= 1; along += 0.03) {
                    Vec3 at = from.add(0, -1.6 * line, 0).lerp(to.add(0, -1.4 * line, 0), along).add(0, -2.2 * Math.sin(Math.PI * along) * (1 - 0.2 * line), 0);
                    fill(level, BlockPos.containing(at), WEB);
                }
            }
        }
    }
}
