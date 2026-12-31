package net.ctd.ctdmod.combat.foe.boss.world;

import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.util.RandomSource;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;

/** The Namgung: a court of white stone over a sea of clouds, before a round hall with three roofs of azure. */
final class AzurePalace implements Places.Place {
    static final String KEY = "azure_palace";
    private static final int QUIET = Block.UPDATE_CLIENTS | Block.UPDATE_KNOWN_SHAPE | Block.UPDATE_SUPPRESS_DROPS;
    /** All of them are the same court. */
    private static final long SEED = 9091;
    /** Where one can stand, and how far the stone goes, in blocks. */
    private static final int ARENA = 25;
    private static final int EDGE = 34;
    private static final int CEILING = 18;
    private static final int DEEP = 22;
    private static final double STEPS = 27.4;
    private static final int RISES = 2;
    private static final int POSTS = 20;
    /** The sword on the ground: how long it is, from its point to the end of its grip, and where its guard is. */
    private static final int POINT = -17;
    private static final int GUARD = 7;
    private static final int GRIP = 14;
    /** The hall: how far behind its middle is, the steps under it, and its walls. */
    private static final int HALL_FAR = 56;
    private static final int[] TERRACES = {25, 21, 17};
    private static final int TIER = 2;
    private static final double WALL = 11.5;
    private static final int WALL_HIGH = 9;
    private static final int COLUMNS = 16;
    /** Its three roofs: radius at the eaves, and how high each is. */
    private static final double[][] ROOFS = {{17.5, 6}, {13.5, 6}, {10, 9}};
    private static final int BETWEEN = 3;
    /** Rocks where the great swords stand: see AzureSky. */
    private static final int ROCKS = 10;

    private static final BlockState WHITE = Blocks.CALCITE.defaultBlockState();
    private static final BlockState SMOOTH = Blocks.SMOOTH_QUARTZ.defaultBlockState();
    private static final BlockState BRICKS = Blocks.QUARTZ_BRICKS.defaultBlockState();
    private static final BlockState PILLAR = Blocks.QUARTZ_PILLAR.defaultBlockState();
    /** The court is darker than all the rest: the light of what falls on it has to be seen. */
    private static final BlockState COURT = Blocks.POLISHED_ANDESITE.defaultBlockState();
    private static final BlockState WORN = Blocks.STONE_BRICKS.defaultBlockState();
    private static final BlockState JOINT = Blocks.DEEPSLATE_TILES.defaultBlockState();
    private static final BlockState AZURE = Blocks.LAPIS_BLOCK.defaultBlockState();
    private static final BlockState TILES = Blocks.BLUE_CONCRETE.defaultBlockState();
    private static final BlockState LIGHT_TILES = Blocks.BLUE_TERRACOTTA.defaultBlockState();
    private static final BlockState SKY = Blocks.LIGHT_BLUE_CONCRETE.defaultBlockState();
    private static final BlockState GOLD = Blocks.GOLD_BLOCK.defaultBlockState();
    private static final BlockState LAMP = Blocks.SEA_LANTERN.defaultBlockState();

    @Override
    public void build(ServerLevel level, BlockPos middle) {
        for (int x = -96; x <= 96; x += 16) {
            for (int z = -96; z <= 96; z += 16) {
                level.getChunkAt(middle.offset(x, 0, z));
            }
        }
        RandomSource random = RandomSource.create(SEED);
        court(level, middle, random);
        posts(level, middle);
        BlockPos hall = middle.offset(0, 0, -HALL_FAR);
        rock(level, hall.below(), 27, random);
        bridge(level, middle);
        hall(level, hall);
        for (int i = 0; i < ROCKS; i++) {
            rock(level, swordRock(middle, i), 5 + i % 3, random);
        }
        Enclosure.raise(level, middle, ARENA, CEILING, there -> false);
    }

    /** Nothing of its own is over the ground where one can stand. */
    @Override
    public void tidy(ServerLevel level, BlockPos middle) {
        for (BlockPos pos : BlockPos.betweenClosed(middle.offset(-ARENA, 0, -ARENA), middle.offset(ARENA, CEILING - 1, ARENA))) {
            if (Math.hypot(pos.getX() - middle.getX(), pos.getZ() - middle.getZ()) <= ARENA && !level.getBlockState(pos).isAir()) {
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

    /** On both sides and in front, away from the hall. */
    private static BlockPos swordRock(BlockPos middle, int which) {
        Places.Stand stand = Places.AZURE_SWORDS.get(which);
        return on(middle, stand.degrees(), stand.far()).above(stand.high());
    }

    // ------------------------------------------------------------------ the court

    /** Only its skin: nobody goes inside. */
    private static void court(ServerLevel level, BlockPos middle, RandomSource random) {
        for (int x = -EDGE; x <= EDGE; x++) {
            for (int z = -EDGE; z <= EDGE; z++) {
                double far = Math.sqrt(x * x + z * z);
                if (far > EDGE) {
                    continue;
                }
                int high = far < STEPS ? 0 : Math.min(RISES, 1 + (int) ((far - STEPS) / 2));
                put(level, middle.offset(x, -1, z), high == 0 ? floor(x, z, far, random) : SMOOTH);
                for (int y = 0; y < high; y++) {
                    double lip = (far - STEPS) / 2 - y;
                    put(level, middle.offset(x, y, z), y == high - 1 && lip >= 0 && lip < 0.45 ? AZURE : SMOOTH);
                }
                int bottom = (int) (3 + DEEP * Math.pow(1 - far / EDGE, 0.7) + random.nextInt(3));
                for (int deep = 2; deep <= bottom; deep++) {
                    if (deep <= 3 || deep > bottom - 4) {
                        put(level, middle.offset(x, -deep, z), deep == 2 ? BRICKS : stone(random));
                    }
                }
            }
        }
    }

    private static BlockState stone(RandomSource random) {
        return random.nextInt(4) == 0 ? Blocks.DIORITE.defaultBlockState() : random.nextInt(9) == 0 ? Blocks.LIGHT_BLUE_TERRACOTTA.defaultBlockState() : WHITE;
    }

    private static BlockState floor(int x, int z, double far, RandomSource random) {
        BlockState sword = sword(Math.abs(x), z);
        if (sword != null) {
            return sword;
        }
        if (Math.abs(far - 19.4) < 0.55 || Math.abs(far - 24.2) < 0.55) {
            return AZURE;
        }
        if (far > 19.4 && far < 24.2) {                             // a ring of clouds, as waves
            double turn = Math.atan2(z, x) * 12;
            return Math.abs(far - 21.8 - 1.2 * Math.sin(turn)) < 0.6 ? SKY : SMOOTH;
        }
        if (far > 24.2) {
            return BRICKS;
        }
        // great slabs, a thin joint between them
        return Math.floorMod(x, 6) == 3 || Math.floorMod(z, 6) == 3 ? JOINT : random.nextInt(14) == 0 ? WORN : COURT;
    }

    /** A sword inlaid in the ground, its point towards the hall. */
    private static BlockState sword(int aside, int z) {
        if (z < POINT || z > GRIP + 1) {
            return null;
        }
        if (z < GUARD) {
            int wide = Math.min(2, (z - POINT) / 2);
            return aside > wide ? null : aside == wide ? AZURE : aside == 0 && z > POINT + 4 ? LAMP : SKY;
        }
        if (z <= GUARD + 1) {
            return aside <= 6 - 2 * (z - GUARD) ? GOLD : null;
        }
        return aside > 1 ? null : z > GRIP - 1 ? GOLD : aside == 0 ? AZURE : TILES;
    }

    /** White pillars on the last step, a blue cap and a lamp on each. */
    private static void posts(ServerLevel level, BlockPos middle) {
        for (int i = 0; i < POSTS; i++) {
            double turn = 360.0 * (i + 0.5) / POSTS;
            BlockPos foot = on(middle, turn, 31).above(RISES);
            boolean great = i % 2 == 0;
            int high = great ? 6 : 2;
            for (int y = 0; y < high; y++) {
                put(level, foot.above(y), y == 0 ? GOLD : great ? PILLAR : SMOOTH);
            }
            put(level, foot.above(high), great ? LAMP : AZURE);
            if (great) {
                for (int x = -1; x <= 1; x++) {
                    for (int z = -1; z <= 1; z++) {
                        put(level, foot.offset(x, high + 1, z), TILES);
                    }
                }
                put(level, foot.above(high + 2), GOLD);
            }
        }
    }

    // ------------------------------------------------------------------ the hall

    private static void bridge(ServerLevel level, BlockPos middle) {
        for (int z = -EDGE; z >= -HALL_FAR + TERRACES[0]; z--) {
            for (int x = -4; x <= 4; x++) {
                put(level, middle.offset(x, -1, z), Math.abs(x) == 4 ? AZURE : SMOOTH);
                put(level, middle.offset(x, -2, z), BRICKS);
            }
        }
    }

    private static void hall(ServerLevel level, BlockPos foot) {
        for (int i = 0; i < TERRACES.length; i++) {
            disc(level, foot.above(i * TIER), TERRACES[i], TIER, SMOOTH, AZURE);
        }
        BlockPos ground = foot.above(TERRACES.length * TIER);
        // a stair in front, as wide as the bridge
        for (int step = 0; step < TERRACES.length * TIER; step++) {
            for (int x = -4; x <= 4; x++) {
                for (int z = 0; z < TERRACES[step / TIER] + 3 - step % TIER; z++) {
                    put(level, foot.offset(x, step, z), Math.abs(x) == 4 ? AZURE : BRICKS);
                }
            }
        }
        int top = WALL_HIGH;
        walls(level, ground, WALL, top, true);
        for (int i = 0; i < ROOFS.length; i++) {
            roof(level, ground.above(top), ROOFS[i][0], (int) ROOFS[i][1], i == ROOFS.length - 1 ? 0 : ROOFS[i + 1][0] - 4);
            top += (int) ROOFS[i][1];
            if (i < ROOFS.length - 1) {
                walls(level, ground.above(top - 2), ROOFS[i + 1][0] - 4, BETWEEN + 2, false);
                top += BETWEEN;
            }
        }
        for (int y = 0; y < 5; y++) {
            put(level, ground.above(top + y), GOLD);
        }
        for (BlockPos pos : BlockPos.betweenClosed(ground.offset(-1, top + 1, -1), ground.offset(1, top + 2, 1))) {
            put(level, pos.immutable(), GOLD);
        }
    }

    private static void disc(ServerLevel level, BlockPos foot, int radius, int high, BlockState body, BlockState lip) {
        for (int x = -radius; x <= radius; x++) {
            for (int z = -radius; z <= radius; z++) {
                double far = Math.sqrt(x * x + z * z);
                if (far > radius || far < radius - 6) {
                    continue;
                }
                for (int y = 0; y < high; y++) {
                    put(level, foot.offset(x, y, z), y == high - 1 && far > radius - 1 ? lip : body);
                }
            }
        }
    }

    /** Round, with blue lattices between its columns. @param open whether there is a door in front */
    private static void walls(ServerLevel level, BlockPos foot, double radius, int high, boolean open) {
        int reach = (int) radius + 2;
        for (int x = -reach; x <= reach; x++) {
            for (int z = -reach; z <= reach; z++) {
                double far = Math.sqrt(x * x + z * z);
                if (Math.abs(far - radius) > 0.6 || open && z > 0 && Math.abs(x) <= 2) {
                    continue;
                }
                double turn = Math.atan2(z, x) / (2 * Math.PI) * COLUMNS;
                boolean column = Math.abs(turn - Math.round(turn)) * 2 * Math.PI * radius / COLUMNS < 0.75;
                for (int y = 0; y < high; y++) {
                    put(level, foot.offset(x, y, z), y == high - 1 ? GOLD : y == high - 2 ? AZURE : column ? PILLAR : y == 0 ? SMOOTH : (x + y + z) % 2 == 0 ? SKY : TILES);
                }
            }
        }
        if (open) {
            for (int y = 0; y < 6; y++) {
                for (int x = -2; x <= 2; x++) {
                    put(level, foot.offset(x, y, (int) radius - 2), LAMP);
                }
            }
        }
    }

    /** A cone that hollows: flat at its eaves, steep at its top. @param inner where the next wall stands on it */
    private static void roof(ServerLevel level, BlockPos foot, double radius, int high, double inner) {
        int reach = (int) radius + 1;
        for (int x = -reach; x <= reach; x++) {
            for (int z = -reach; z <= reach; z++) {
                double far = Math.sqrt(x * x + z * z);
                if (far > radius || far < inner - 1.5) {
                    continue;
                }
                double in = 1 - (far - inner) / (radius - inner);
                int y = (int) Math.round(high * Math.pow(Math.min(1, in), 1.6));
                boolean eaves = far > radius - 1;
                double ridge = Math.atan2(z, x) / (2 * Math.PI) * 32;
                BlockState tile = eaves ? GOLD : Math.abs(ridge - Math.round(ridge)) * 2 * Math.PI * far / 32 < 0.5 ? LIGHT_TILES : TILES;
                put(level, foot.offset(x, y, z), tile);
                if (y > 0) {
                    put(level, foot.offset(x, y - 1, z), tile);
                }
            }
        }
    }

    /** A rock that floats, flat on top. */
    private static void rock(ServerLevel level, BlockPos top, double wide, RandomSource random) {
        int reach = (int) (wide * 1.25) + 1;
        for (int x = -reach; x <= reach; x++) {
            for (int z = -reach; z <= reach; z++) {
                double angle = Math.atan2(z, x);
                double far = Math.sqrt(x * x + z * z) / (wide * (1 + 0.12 * Math.sin(angle * 3 + wide) + 0.07 * Math.sin(angle * 7)));
                if (far > 1) {
                    continue;
                }
                int bottom = (int) (1 + 1.1 * wide * Math.pow(1 - far, 0.8)) + random.nextInt(2);
                for (int deep = 0; deep <= bottom; deep++) {
                    if (deep < 2 || deep > bottom - 4) {
                        put(level, top.offset(x, -deep, z), deep == 0 && random.nextInt(3) > 0 ? Blocks.MOSS_BLOCK.defaultBlockState() : stone(random));
                    }
                }
            }
        }
    }
}
