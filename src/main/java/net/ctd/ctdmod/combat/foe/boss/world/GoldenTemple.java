package net.ctd.ctdmod.combat.foe.boss.world;

import java.util.Set;

import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.util.Mth;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.LanternBlock;
import net.minecraft.world.level.block.state.BlockState;

/** Shaolin: the round court of a golden temple over the clouds, with a gallery of red pillars around it and towers behind. */
final class GoldenTemple implements Places.Place {
    static final String KEY = "golden_temple";
    private static final int QUIET = Block.UPDATE_CLIENTS | Block.UPDATE_KNOWN_SHAPE | Block.UPDATE_SUPPRESS_DROPS;

    /** Where one can stand, and how far the ground goes, in blocks. */
    private static final int ARENA = 25;
    private static final int EDGE = 34;
    private static final int CEILING = 18;
    /** How deep what carries it goes: the clouds hide the rest. */
    private static final int DEEP = 44;
    private static final int THICK = 3;
    private static final int STEP = 9;
    /** The wheel in its middle. */
    private static final double WHEEL = 9.5;
    private static final double HUB = 2.3;
    /** The gallery. */
    private static final double PILLARS = 28.6;
    private static final int MANY = 16;
    private static final int HIGH = 7;
    /** The great tower, and the smaller ones that stand by themselves in the clouds: how far, and where, in degrees. */
    private static final int TOWER = 47;
    private static final int LESSER = 62;
    private static final int[] AROUND = {-150, -30, 40, 140};

    private static final BlockState GOLD = Blocks.GOLD_BLOCK.defaultBlockState();
    private static final BlockState RED = Blocks.STRIPPED_MANGROVE_WOOD.defaultBlockState();
    private static final BlockState WALL = Blocks.RED_TERRACOTTA.defaultBlockState();
    private static final BlockState TILE = Blocks.ORANGE_TERRACOTTA.defaultBlockState();
    private static final BlockState STONE = Blocks.SMOOTH_SANDSTONE.defaultBlockState();
    private static final BlockState PALE = Blocks.SMOOTH_QUARTZ.defaultBlockState();
    private static final BlockState LIGHT = Blocks.OCHRE_FROGLIGHT.defaultBlockState();
    /** All that belongs over the ground. */
    private static final Set<Block> OWN = Set.of(Blocks.BARRIER, Blocks.GOLD_BLOCK, Blocks.STRIPPED_MANGROVE_WOOD, Blocks.RED_TERRACOTTA, Blocks.ORANGE_TERRACOTTA, Blocks.LANTERN);

    @Override
    public void build(ServerLevel level, BlockPos middle) {
        for (int x = -96; x <= 96; x += 16) {
            for (int z = -96; z <= 96; z += 16) {
                level.getChunkAt(middle.offset(x, 0, z));
            }
        }
        base(level, middle);
        gallery(level, middle);
        tower(level, middle.offset(0, 0, -TOWER), 10, 4, 6);
        for (int degrees : AROUND) {
            double angle = Math.toRadians(degrees);
            tower(level, middle.offset(Mth.floor(Math.sin(angle) * LESSER), -8, Mth.floor(-Math.cos(angle) * LESSER)), 6, 3, 5);
        }
        Enclosure.raise(level, middle, ARENA, CEILING, there -> false);
    }

    /** Someone may have left something there. */
    @Override
    public void tidy(ServerLevel level, BlockPos middle) {
        for (BlockPos pos : BlockPos.betweenClosed(middle.offset(-ARENA, 0, -ARENA), middle.offset(ARENA, CEILING - 1, ARENA))) {
            BlockState there = level.getBlockState(pos);
            if (!there.isAir() && !OWN.contains(there.getBlock())) {
                put(level, pos.immutable(), Blocks.AIR.defaultBlockState());
            }
        }
    }

    private static void put(ServerLevel level, BlockPos pos, BlockState state) {
        level.setBlock(pos, state, QUIET);
    }

    // ------------------------------------------------------------------ the court

    /** Round terraces, each narrower than the one over it. Only their skin: nobody goes inside. */
    private static void base(ServerLevel level, BlockPos middle) {
        for (int x = -EDGE - 1; x <= EDGE + 1; x++) {
            for (int z = -EDGE - 1; z <= EDGE + 1; z++) {
                double far = Math.sqrt(x * x + z * z);
                if (far <= EDGE) {
                    put(level, middle.offset(x, -1, z), floor(x, z, far));
                }
                for (int deep = 2; deep <= DEEP; deep++) {
                    int terrace = deep / STEP;
                    int in = deep % STEP;
                    double edge = EDGE - 3.2 * terrace - (in == 0 ? 0 : in == 1 ? 0.6 : 1.6);
                    if (far <= edge && (deep <= THICK || in <= 1 || far > edge - THICK)) {
                        put(level, middle.offset(x, -deep, z), in == 0 ? GOLD : in == 1 ? PALE : in == 5 ? WALL : STONE);
                    }
                }
            }
        }
    }

    /** Pale stone in rings, and the wheel of the law in gold on red. */
    private static BlockState floor(int x, int z, double far) {
        if (far <= WHEEL) {
            double spoke = Math.abs(Math.sin(Math.atan2(z, x) * 4)) / 4 * far;
            boolean gold = far > WHEEL - 1.1 || far < HUB && far > HUB - 1.1 || far >= HUB && spoke < 0.5;
            return gold ? GOLD : WALL;
        }
        if (Math.abs(far - ARENA) < 0.6 || Math.abs(far - WHEEL - 1) < 0.6) {
            return Blocks.CUT_RED_SANDSTONE.defaultBlockState();
        }
        // eight long stones go on from the wheel to the gallery
        double ray = Math.abs(Math.sin(Math.atan2(z, x) * 4)) / 4 * far;
        if (ray < 0.6) {
            return Blocks.CUT_SANDSTONE.defaultBlockState();
        }
        return (int) (far / 3) % 2 == 0 ? STONE : PALE;
    }

    /** Pillars that carry a round roof, open on both sides: the clouds are seen between them. */
    private static void gallery(ServerLevel level, BlockPos middle) {
        for (int i = 0; i < MANY; i++) {
            double angle = Mth.TWO_PI * (i + 0.5) / MANY;
            BlockPos foot = middle.offset((int) Math.round(Math.cos(angle) * PILLARS), 0, (int) Math.round(Math.sin(angle) * PILLARS));
            for (int x = 0; x <= 1; x++) {
                for (int z = 0; z <= 1; z++) {
                    for (int y = 0; y < HIGH; y++) {
                        put(level, foot.offset(x, y, z), y == 0 || y == HIGH - 1 ? GOLD : RED);
                    }
                }
            }
        }
        for (int x = -EDGE - 1; x <= EDGE + 1; x++) {
            for (int z = -EDGE - 1; z <= EDGE + 1; z++) {
                double off = Math.sqrt(x * x + z * z) - PILLARS - 0.4;
                double out = Math.abs(off);
                // steep in the middle, and its two edges go up again
                int high = HIGH + (out < 1 ? 3 : out < 2 ? 2 : out < 3.4 ? 1 : 0);
                if (out <= 4.6) {
                    put(level, middle.offset(x, high, z), out < 1 || out > 3.8 ? GOLD : TILE);
                    if (out < 3) {
                        put(level, middle.offset(x, high - 1, z), out < 1.2 ? RED : TILE);
                    }
                }
            }
        }
        for (int i = 0; i < MANY; i++) {
            double angle = Mth.TWO_PI * i / MANY;
            BlockPos under = middle.offset((int) Math.round(Math.cos(angle) * PILLARS), HIGH - 1, (int) Math.round(Math.sin(angle) * PILLARS));
            for (int y = 0; y < 3 && level.getBlockState(under.above()).isAir(); y++) {
                under = under.above();
            }
            put(level, under, Blocks.LANTERN.defaultBlockState().setValue(LanternBlock.HANGING, true));
        }
    }

    // ------------------------------------------------------------------ the towers

    /** Square floors under golden roofs whose corners go up. @param half of the first one @param high of each floor */
    private static void tower(ServerLevel level, BlockPos foot, int half, int floors, int high) {
        for (int deep = 1; deep <= DEEP; deep++) {
            int wide = half + 2 - deep / STEP;
            square(level, foot.below(deep), wide, wide - THICK, deep % STEP == 1 ? GOLD : STONE);
        }
        square(level, foot.below(), half + 2, 0, PALE);
        BlockPos at = foot;
        int wide = half;
        for (int floor = 0; floor < floors; floor++) {
            for (int y = 0; y < high; y++) {
                storey(level, at.above(y), wide, y, high);
            }
            at = roof(level, at.above(high), wide + 3, Math.max(1, wide - 2));
            wide = Math.max(2, wide - 2);
        }
        for (int y = 0; y < 5; y++) {
            put(level, at.above(y), GOLD);
        }
        square(level, at, 1, 0, GOLD);
    }

    /** Red walls between pillars, with windows that shine. */
    private static void storey(ServerLevel level, BlockPos middle, int wide, int y, int high) {
        for (int x = -wide; x <= wide; x++) {
            for (int z = -wide; z <= wide; z++) {
                int edge = Math.max(Math.abs(x), Math.abs(z));
                if (edge != wide) {
                    continue;
                }
                int along = Math.abs(x) == wide ? Math.abs(z) : Math.abs(x);
                boolean pillar = along == wide || along % 4 == 2;
                boolean window = !pillar && y > 0 && y < high - 2;
                put(level, middle.offset(x, 0, z), y == high - 1 ? GOLD : pillar ? RED : window ? LIGHT : WALL);
            }
        }
    }

    /** From its eaves to where the next floor stands. @return the foot of that one */
    private static BlockPos roof(ServerLevel level, BlockPos middle, int eaves, int top) {
        int y = 0;
        for (int wide = eaves; wide >= top; wide--) {
            // it is flatter at its foot
            BlockPos at = middle.above(y);
            for (int x = -wide; x <= wide; x++) {
                for (int z = -wide; z <= wide; z++) {
                    int edge = Math.max(Math.abs(x), Math.abs(z));
                    if (edge < wide - 1) {
                        continue;
                    }
                    boolean ridge = Math.abs(Math.abs(x) - Math.abs(z)) == 0;
                    put(level, at.offset(x, 0, z), ridge || wide == eaves && edge == wide ? GOLD : TILE);
                }
            }
            if ((eaves - wide) % 2 == 1) {
                y++;
            }
        }
        for (int x = -1; x <= 1; x += 2) {
            for (int z = -1; z <= 1; z += 2) {
                put(level, middle.offset(x * eaves, 1, z * eaves), GOLD);
                put(level, middle.offset(x * (eaves + 1), 1, z * (eaves + 1)), GOLD);
                put(level, middle.offset(x * (eaves + 1), 2, z * (eaves + 1)), GOLD);
                put(level, middle.offset(x * eaves, -1, z * eaves), Blocks.LANTERN.defaultBlockState().setValue(LanternBlock.HANGING, true));
            }
        }
        square(level, middle.above(y), top, 0, TILE);
        return middle.above(y + 1);
    }

    private static void square(ServerLevel level, BlockPos middle, int half, int from, BlockState state) {
        for (int x = -half; x <= half; x++) {
            for (int z = -half; z <= half; z++) {
                if (Math.max(Math.abs(x), Math.abs(z)) >= from) {
                    put(level, middle.offset(x, 0, z), state);
                }
            }
        }
    }
}
