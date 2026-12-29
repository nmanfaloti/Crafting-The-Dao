package net.ctd.ctdmod.client.season;

import net.ctd.ctdmod.season.Season;
import net.minecraft.client.renderer.BiomeColors;
import net.minecraft.core.BlockPos;
import net.minecraft.util.FastColor;
import net.minecraft.util.Mth;
import net.minecraft.world.level.BlockAndTintGetter;
import net.minecraft.world.level.ColorResolver;
import net.minecraft.world.level.FoliageColor;
import net.minecraft.world.level.GrassColor;
import net.minecraft.world.level.biome.Biome;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.DoublePlantBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.properties.DoubleBlockHalf;
import net.neoforged.neoforge.client.event.RegisterColorHandlersEvent;

/** The colours of grass and leaves in each season. Hot lands do not change. Read by the threads that build the chunks. */
public final class SeasonColors {
    private static final int GRASS_SPRING = 0x9CF25E;
    private static final int GRASS_AUTUMN = 0xE8B650;
    private static final int GRASS_WINTER = 0xF6FBFF;
    private static final int LEAVES_SPRING = 0xB4F77A;
    private static final int LEAVES_WINTER = 0xEAF3F8;
    /** From one tree to another. */
    private static final int[] LEAVES_AUTUMN = {0xFFD03E, 0xFF9A2C, 0xF2501E, 0xFFB62E};
    private static final int BIRCH_AUTUMN = 0xFFDC40;
    private static final int FROST = 0xF4FAFF;
    /** Of the lands where nothing changes, and of those where all does. */
    private static final float HOT = 0.95f;
    private static final float MILD = 0.85f;
    /** Width of a patch of one colour, in blocks. */
    private static final float PATCH = 11;

    /** Says, as a shade of grey, how much a place feels the seasons: the game blends it between two lands. */
    private static final ColorResolver FELT = (biome, x, z) -> {
        int grey = Math.round(255 * Mth.clamp((HOT - biome.getBaseTemperature()) / (HOT - MILD), 0, 1));
        return grey << 16 | grey << 8 | grey;
    };

    /** What is shown now. */
    record Look(Season season, float turning, boolean isFelt) {
        static final Look NONE = new Look(Season.SUMMER, 0, false);
    }

    private static volatile Look look = Look.NONE;

    private SeasonColors() {
    }

    static Look look() {
        return look;
    }

    static void show(Look now) {
        look = now;
    }

    static boolean isMild(Biome biome) {
        return biome.getBaseTemperature() <= MILD;
    }

    private interface Tint {
        int in(Season season, int usual);
    }

    /** The colour of now, between those of two seasons. */
    private static int now(BlockAndTintGetter level, BlockPos pos, int usual, Tint tint) {
        Look now = look;
        float felt = now.isFelt ? (level.getBlockTint(pos, FELT) & 0xFF) / 255f : 0;
        if (felt == 0) {
            return usual;
        }
        int color = tint.in(now.season, usual);
        if (now.turning > 0) {
            color = mix(color, tint.in(now.season.next(), usual), now.turning);
        }
        return mix(usual, color, felt);
    }

    private static int mix(int from, int to, float part) {
        return FastColor.ARGB32.lerp(part, FastColor.ARGB32.opaque(from), FastColor.ARGB32.opaque(to));
    }

    static int grass(BlockAndTintGetter level, BlockPos pos) {
        return now(level, pos, BiomeColors.getAverageGrassColor(level, pos), (season, usual) -> switch (season) {
            case SPRING -> mix(usual, GRASS_SPRING, 0.6f);
            case SUMMER -> usual;
            case AUTUMN -> mix(usual, GRASS_AUTUMN, 0.7f);
            case WINTER -> mix(usual, GRASS_WINTER, 0.92f);
        });
    }

    static int leaves(BlockAndTintGetter level, BlockPos pos) {
        return now(level, pos, BiomeColors.getAverageFoliageColor(level, pos), (season, usual) -> switch (season) {
            case SPRING -> mix(usual, LEAVES_SPRING, 0.6f);
            case SUMMER -> usual;
            case AUTUMN -> mix(usual, autumn(pos), 0.9f);
            case WINTER -> mix(usual, LEAVES_WINTER, 0.82f);
        });
    }

    static int birch(BlockAndTintGetter level, BlockPos pos) {
        return now(level, pos, FoliageColor.getBirchColor(), (season, usual) -> switch (season) {
            case SPRING -> mix(usual, LEAVES_SPRING, 0.6f);
            case SUMMER -> usual;
            case AUTUMN -> mix(usual, BIRCH_AUTUMN, 0.95f);
            case WINTER -> mix(usual, LEAVES_WINTER, 0.82f);
        });
    }

    /** Always green, only white with frost. */
    private static int spruce(BlockAndTintGetter level, BlockPos pos) {
        return now(level, pos, FoliageColor.getEvergreenColor(), (season, usual) -> season == Season.WINTER ? mix(usual, FROST, 0.5f) : usual);
    }

    /** Each tree turns in its own way: broad patches of gold, orange and red, one going into the next. */
    private static int autumn(BlockPos pos) {
        float x = pos.getX() / PATCH;
        float z = pos.getZ() / PATCH;
        int cellX = Mth.floor(x);
        int cellZ = Mth.floor(z);
        float partX = (float) Mth.smoothstep(x - cellX);
        float partZ = (float) Mth.smoothstep(z - cellZ);
        return mix(mix(patch(cellX, cellZ), patch(cellX + 1, cellZ), partX), mix(patch(cellX, cellZ + 1), patch(cellX + 1, cellZ + 1), partX), partZ);
    }

    private static int patch(int x, int z) {
        return LEAVES_AUTUMN[(int) (Mth.getSeed(x, 0, z) >>> 20 & 3)];
    }

    public static void registerResolvers(RegisterColorHandlersEvent.ColorResolvers event) {
        event.register(FELT);
    }

    public static void register(RegisterColorHandlersEvent.Block event) {
        event.register((state, level, pos, layer) -> level == null || pos == null ? GrassColor.getDefaultColor() : grass(level, pos),
                Blocks.GRASS_BLOCK, Blocks.SHORT_GRASS, Blocks.FERN, Blocks.POTTED_FERN);
        event.register((state, level, pos, layer) -> level == null || pos == null ? GrassColor.getDefaultColor() : grass(level, foot(state, pos)),
                Blocks.TALL_GRASS, Blocks.LARGE_FERN);
        event.register((state, level, pos, layer) -> layer == 0 ? -1 : level == null || pos == null ? GrassColor.getDefaultColor() : grass(level, pos), Blocks.PINK_PETALS);
        event.register((state, level, pos, layer) -> level == null || pos == null ? FoliageColor.getDefaultColor() : leaves(level, pos),
                Blocks.OAK_LEAVES, Blocks.DARK_OAK_LEAVES, Blocks.VINE);
        event.register((state, level, pos, layer) -> level == null || pos == null ? FoliageColor.getBirchColor() : birch(level, pos), Blocks.BIRCH_LEAVES);
        event.register((state, level, pos, layer) -> level == null || pos == null ? FoliageColor.getEvergreenColor() : spruce(level, pos), Blocks.SPRUCE_LEAVES);
    }

    private static BlockPos foot(BlockState state, BlockPos pos) {
        return state.getValue(DoublePlantBlock.HALF) == DoubleBlockHalf.UPPER ? pos.below() : pos;
    }
}
