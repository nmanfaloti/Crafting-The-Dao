package net.ctd.ctdmod.combat.foe.boss.world;

import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.util.RandomSource;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.LanternBlock;
import net.minecraft.world.level.block.LeavesBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.Vec3;

/** The Taoists: an altar of dark stone in the middle of the stars, a sphere of rings that turns nothing any more, and islands that drift. */
final class StarTerrace implements Places.Place {
    static final String KEY = "star_terrace";
    private static final int QUIET = Block.UPDATE_CLIENTS | Block.UPDATE_KNOWN_SHAPE | Block.UPDATE_SUPPRESS_DROPS;
    /** All of them are the same terrace. */
    private static final long SEED = 7577;
    /** Where one can stand, and how far the stone goes, in blocks. */
    private static final int ARENA = 25;
    private static final int EDGE = 33;
    private static final int CEILING = 18;
    private static final int DEEP = 24;
    /** The steps beyond the wall that nobody sees: each a block higher, two wide. */
    private static final double STEPS = 27.4;
    private static final int RISES = 2;
    /** The eight signs, as bars of three lines: how far the first is, how wide they are and the room between them. */
    private static final double SIGNS = 16.6;
    private static final double BAR = 3.3;
    private static final double LINE = 1.8;
    private static final double BROKEN = 0.7;
    private static final int[] TRIGRAMS = {0b111, 0b110, 0b101, 0b100, 0b000, 0b001, 0b010, 0b011};
    /** The Dipper in the middle: its stars and how large it is. */
    private static final double[][] DIPPER = {{-1.0, 0.62}, {-0.60, 0.34}, {-0.20, 0.18}, {0.20, 0.0}, {0.30, -0.52}, {0.92, -0.50}, {0.90, 0.06}};
    private static final double SIZE = 9;
    private static final double RIM = 12.4;
    private static final int POSTS = 16;
    /** The sphere of rings, behind: its middle and its radius. */
    private static final int SPHERE_FAR = 47;
    private static final int SPHERE_HIGH = 17;
    private static final double SPHERE = 14;
    private static final double[][] ISLANDS = {{38, 47, 4, 6}, {75, 56, -6, 8}, {112, 48, 9, 5}, {148, 58, -2, 7}, {205, 52, 7, 6}, {240, 60, -8, 9}, {276, 47, 3, 5}, {318, 57, 10, 7}};

    private static final BlockState STONE = Blocks.DEEPSLATE_TILES.defaultBlockState();
    private static final BlockState SMOOTH = Blocks.POLISHED_DEEPSLATE.defaultBlockState();
    private static final BlockState NIGHT = Blocks.POLISHED_BLACKSTONE.defaultBlockState();
    private static final BlockState LAPIS = Blocks.LAPIS_BLOCK.defaultBlockState();
    private static final BlockState GOLD = Blocks.GOLD_BLOCK.defaultBlockState();
    private static final BlockState PALE = Blocks.CALCITE.defaultBlockState();
    private static final BlockState STAR = Blocks.SEA_LANTERN.defaultBlockState();
    private static final BlockState BRONZE = Blocks.WAXED_CUT_COPPER.defaultBlockState();
    /** What is drawn on the ground: duller than gold, for the lightning to be brighter. */
    private static final BlockState INLAY = Blocks.RAW_GOLD_BLOCK.defaultBlockState();
    private static final BlockState CARVED = Blocks.CHISELED_DEEPSLATE.defaultBlockState();
    private static final BlockState ROCK = Blocks.DEEPSLATE.defaultBlockState();
    private static final BlockState TRUNK = Blocks.SPRUCE_WOOD.defaultBlockState();
    private static final BlockState NEEDLES = Blocks.SPRUCE_LEAVES.defaultBlockState().setValue(LeavesBlock.PERSISTENT, true);

    @Override
    public void build(ServerLevel level, BlockPos middle) {
        for (int x = -96; x <= 96; x += 16) {
            for (int z = -96; z <= 96; z += 16) {
                level.getChunkAt(middle.offset(x, 0, z));
            }
        }
        RandomSource random = RandomSource.create(SEED);
        ground(level, middle, random);
        posts(level, middle);
        sphere(level, middle.offset(0, SPHERE_HIGH, -SPHERE_FAR));
        island(level, middle.offset(0, -7, -SPHERE_FAR), 9, random, false);
        stand(level, middle.offset(0, -6, -SPHERE_FAR));
        for (double[] one : ISLANDS) {
            island(level, on(middle, one[0], one[1]).above((int) one[2]), one[3], random, true);
        }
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

    private static BlockPos on(BlockPos middle, double degrees, double far) {
        double angle = Math.toRadians(degrees);
        return middle.offset((int) Math.round(Math.sin(angle) * far), 0, (int) Math.round(-Math.cos(angle) * far));
    }

    // ------------------------------------------------------------------ the terrace

    /** Only its skin: nobody goes inside. */
    private static void ground(ServerLevel level, BlockPos middle, RandomSource random) {
        for (int x = -EDGE; x <= EDGE; x++) {
            for (int z = -EDGE; z <= EDGE; z++) {
                double far = Math.sqrt(x * x + z * z);
                if (far > EDGE) {
                    continue;
                }
                int high = far < STEPS ? 0 : Math.min(RISES, 1 + (int) ((far - STEPS) / 2));
                put(level, middle.offset(x, -1, z), high == 0 ? floor(x, z, far, random) : STONE);
                for (int y = 0; y < high; y++) {
                    boolean top = y == high - 1;
                    double on = (far - STEPS) / 2;
                    put(level, middle.offset(x, y, z), top && on < RISES && on - Math.floor(on) < 0.45 ? CARVED : SMOOTH);
                }
                int bottom = (int) (3 + DEEP * Math.pow(1 - far / EDGE, 0.7) + random.nextInt(3));
                for (int deep = 2; deep <= bottom; deep++) {
                    if (deep <= 3 || deep > bottom - 4) {
                        put(level, middle.offset(x, -deep, z), deep == 2 ? SMOOTH : random.nextInt(40) == 0 ? STAR : random.nextInt(5) == 0 ? Blocks.TUFF.defaultBlockState() : ROCK);
                    }
                }
            }
        }
    }

    private static BlockState floor(int x, int z, double far, RandomSource random) {
        if (far <= RIM - 0.55) {
            return heart(x, z, random);
        }
        if (Math.abs(far - RIM) < 0.55 || Math.abs(far - 23.4) < 0.6) {
            return INLAY;
        }
        if (Math.abs(far - RIM - 1.6) < 0.7 || far > 24.4) {
            return SMOOTH;
        }
        return isSign(x, z) ? PALE : random.nextInt(6) == 0 ? Blocks.CRACKED_DEEPSLATE_TILES.defaultBlockState() : STONE;
    }

    /** The night sky, and the Dipper in it. */
    private static BlockState heart(int x, int z, RandomSource random) {
        double nearest = Double.MAX_VALUE;
        for (int i = 0; i < DIPPER.length; i++) {
            if (Math.hypot(x - DIPPER[i][0] * SIZE, z - DIPPER[i][1] * SIZE) < 0.75) {
                return STAR;
            }
            double[] next = DIPPER[i + 1 < DIPPER.length ? i + 1 : 3];
            nearest = Math.min(nearest, away(x, z, DIPPER[i], next));
        }
        return nearest < 0.55 ? INLAY : random.nextInt(12) == 0 ? LAPIS : random.nextInt(3) == 0 ? Blocks.BLACKSTONE.defaultBlockState() : NIGHT;
    }

    private static double away(double x, double z, double[] from, double[] to) {
        double dx = (to[0] - from[0]) * SIZE;
        double dz = (to[1] - from[1]) * SIZE;
        double ox = x - from[0] * SIZE;
        double oz = z - from[1] * SIZE;
        double along = Math.clamp((ox * dx + oz * dz) / (dx * dx + dz * dz), 0, 1);
        return Math.hypot(ox - along * dx, oz - along * dz);
    }

    /** One of three lines of one of the eight signs: a line that is broken has a gap in its middle. */
    private static boolean isSign(int x, int z) {
        double turn = Math.toDegrees(Math.atan2(x, -z)) / 45;
        int which = Math.floorMod((int) Math.round(turn), TRIGRAMS.length);
        double angle = Math.toRadians(which * 45);
        double ahead = x * Math.sin(angle) - z * Math.cos(angle) - SIGNS;
        double aside = Math.abs(x * Math.cos(angle) + z * Math.sin(angle));
        int line = (int) Math.round(ahead / LINE);
        boolean lies = line >= 0 && line < 3 && Math.abs(ahead - line * LINE) <= 0.5 && aside <= BAR;
        return lies && ((TRIGRAMS[which] >> line & 1) == 1 || aside > BROKEN);
    }

    /** Pillars on the last step, a cold lantern on each. */
    private static void posts(ServerLevel level, BlockPos middle) {
        for (int i = 0; i < POSTS; i++) {
            BlockPos foot = on(middle, 360.0 * (i + 0.5) / POSTS, 30.6).above(RISES);
            boolean great = i % 2 == 0;
            int high = great ? 7 : 3;
            for (int y = 0; y < high; y++) {
                put(level, foot.above(y), great ? y == 0 || y == high - 1 ? GOLD : Blocks.POLISHED_BASALT.defaultBlockState() : Blocks.POLISHED_BLACKSTONE_WALL.defaultBlockState());
            }
            put(level, foot.above(high), great ? STAR : Blocks.SOUL_LANTERN.defaultBlockState().setValue(LanternBlock.HANGING, false));
            if (great) {
                put(level, foot.above(high + 1), BRONZE);
            }
        }
    }

    // ------------------------------------------------------------------ around it

    /** Three great rings around a star, and a thin one that leans. */
    private static void sphere(ServerLevel level, BlockPos middle) {
        Vec3[] poles = {new Vec3(0, 1, 0), new Vec3(1, 0, 0), new Vec3(0.45, 0.35, 0.82).normalize(), new Vec3(-0.62, 0.70, 0.35).normalize()};
        int reach = (int) SPHERE + 2;
        for (BlockPos pos : BlockPos.betweenClosed(middle.offset(-reach, -reach, -reach), middle.offset(reach, reach, reach))) {
            Vec3 off = Vec3.atLowerCornerOf(pos.subtract(middle));
            double far = off.length();
            if (far < 2.6) {
                put(level, pos.immutable(), far < 1.6 ? STAR : Blocks.OCHRE_FROGLIGHT.defaultBlockState());
                continue;
            }
            for (int i = 0; i < poles.length; i++) {
                double radius = SPHERE - 1.7 * i;
                if (Math.abs(far - radius) < 0.75 && Math.abs(off.dot(poles[i])) < (i == 3 ? 0.55 : 0.95)) {
                    put(level, pos.immutable(), i % 2 == 0 ? BRONZE : GOLD);
                    break;
                }
            }
        }
    }

    /** What the sphere stands on. */
    private static void stand(ServerLevel level, BlockPos foot) {
        int high = SPHERE_HIGH + 6 - (int) SPHERE;
        for (int y = 0; y < high; y++) {
            int wide = y < 2 ? 3 : y > high - 3 ? 2 : 1;
            for (BlockPos pos : BlockPos.betweenClosed(foot.offset(-wide, y, -wide), foot.offset(wide, y, wide))) {
                put(level, pos.immutable(), y == 1 || y == high - 1 ? BRONZE : SMOOTH);
            }
        }
    }

    /** A rock that floats, its top flat, with a pine on it. */
    private static void island(ServerLevel level, BlockPos top, double wide, RandomSource random, boolean pine) {
        int reach = (int) wide + 1;
        for (int x = -reach; x <= reach; x++) {
            for (int z = -reach; z <= reach; z++) {
                double angle = Math.atan2(z, x);
                double far = Math.sqrt(x * x + z * z) / (wide * (1 + 0.14 * Math.sin(angle * 3 + wide) + 0.08 * Math.sin(angle * 7)));
                if (far > 1) {
                    continue;
                }
                int bottom = (int) (1 + 1.5 * wide * Math.pow(1 - far, 0.8)) + random.nextInt(2);
                for (int deep = 0; deep <= bottom; deep++) {
                    put(level, top.offset(x, -deep, z), deep == 0 && pine ? Blocks.MOSS_BLOCK.defaultBlockState() : random.nextInt(30) == 0 ? LAPIS : random.nextInt(4) == 0 ? Blocks.TUFF.defaultBlockState() : ROCK);
                }
            }
        }
        if (pine) {
            pine(level, top.above(), (int) (wide * 1.3), random);
        }
    }

    /** Its trunk leans, and carries flat clouds of needles. */
    private static void pine(ServerLevel level, BlockPos foot, int high, RandomSource random) {
        double turn = random.nextDouble() * 2 * Math.PI;
        for (int y = 0; y <= high; y++) {
            double lean = 0.05 * y * y;
            BlockPos at = foot.offset((int) Math.round(Math.cos(turn) * Math.min(lean, 3)), y, (int) Math.round(Math.sin(turn) * Math.min(lean, 3)));
            put(level, at, TRUNK);
            if (y == high || y >= high / 2 && (high - y) % 3 == 0) {
                double side = turn + (y == high ? 0 : y * 2.4);
                int out = y == high ? 0 : 2;
                cloud(level, at.offset((int) Math.round(Math.cos(side) * out), 0, (int) Math.round(Math.sin(side) * out)), y == high ? 2.9 : 2.3);
            }
        }
    }

    private static void cloud(ServerLevel level, BlockPos middle, double wide) {
        int reach = (int) wide + 1;
        for (BlockPos pos : BlockPos.betweenClosed(middle.offset(-reach, 0, -reach), middle.offset(reach, 1, reach))) {
            double far = Math.hypot(pos.getX() - middle.getX(), pos.getZ() - middle.getZ());
            if (far <= wide - 1.1 * (pos.getY() - middle.getY()) && level.getBlockState(pos).isAir()) {
                put(level, pos.immutable(), NEEDLES);
            }
        }
    }
}
