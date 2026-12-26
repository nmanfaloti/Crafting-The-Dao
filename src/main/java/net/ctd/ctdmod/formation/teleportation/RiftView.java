package net.ctd.ctdmod.formation.teleportation;

import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

import it.unimi.dsi.fastutil.ints.Int2ObjectMap;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Holder;
import net.minecraft.core.registries.Registries;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.resources.ResourceKey;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.util.Mth;
import net.minecraft.util.SimpleBitStorage;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.LightLayer;
import net.minecraft.world.level.biome.Biome;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.dimension.DimensionType;
import net.minecraft.world.level.levelgen.structure.BoundingBox;

/**
 * Copy of the blocks around a rift, to show them through the other one. Never changes once made, as it is read by
 * several threads.
 *
 * @param center    centre of the formation of the rift
 * @param level     its dimension
 * @param dimension type of its dimension
 * @param blocks    block of each place, in {@link #index} order
 * @param light     light of each place: sky in the high half of the byte, blocks in the low half
 * @param biomes    biome of each cell of {@link #CELL} blocks, in {@link #cellIndex} order
 * @param blockData what some blocks hold, like the text of a sign, by {@link #index}
 */
public record RiftView(BlockPos center, ResourceKey<Level> level, Holder<DimensionType> dimension,
        BlockState[] blocks, byte[] light, List<Holder<Biome>> biomes, Int2ObjectMap<CompoundTag> blockData) {
    /** The copy goes this far from the centre on each side... */
    public static final int RADIUS = 32;
    /** ...this far under it... */
    public static final int DEPTH = 12;
    public static final int WIDTH = RADIUS * 2 + 1;
    /** ...and is this high in all. */
    public static final int HEIGHT = 40;
    public static final int SIZE = WIDTH * WIDTH * HEIGHT;

    private static final int MAX_LIGHT = 15;
    static final int CELL = 4;
    private static final int CELLS_WIDE = Mth.positiveCeilDiv(WIDTH, CELL);
    static final int CELL_COUNT = CELLS_WIDE * CELLS_WIDE * Mth.positiveCeilDiv(HEIGHT, CELL);

    public static final StreamCodec<RegistryFriendlyByteBuf, RiftView> STREAM_CODEC =
            StreamCodec.of((buffer, view) -> view.write(buffer), RiftView::read);

    private static final StreamCodec<RegistryFriendlyByteBuf, Holder<DimensionType>> DIMENSION_CODEC =
            ByteBufCodecs.holderRegistry(Registries.DIMENSION_TYPE);
    private static final StreamCodec<RegistryFriendlyByteBuf, List<Holder<Biome>>> BIOMES_CODEC =
            ByteBufCodecs.holderRegistry(Registries.BIOME).apply(ByteBufCodecs.list(CELL_COUNT));

    /** Lowest corner of the copy around a centre. */
    public static BlockPos origin(BlockPos center) {
        return center.offset(-RADIUS, -DEPTH, -RADIUS);
    }

    public BlockPos origin() {
        return origin(center);
    }

    /** Index of a place given from the {@link #origin}. Outside of the copy, it is the closest place inside. */
    public static int index(int x, int y, int z) {
        return (Mth.clamp(y, 0, HEIGHT - 1) * WIDTH + Mth.clamp(z, 0, WIDTH - 1)) * WIDTH
                + Mth.clamp(x, 0, WIDTH - 1);
    }

    static int cellIndex(int x, int y, int z) {
        return (Mth.clamp(y, 0, HEIGHT - 1) / CELL * CELLS_WIDE + Mth.clamp(z, 0, WIDTH - 1) / CELL) * CELLS_WIDE
                + Mth.clamp(x, 0, WIDTH - 1) / CELL;
    }

    /** The biome of a place given from the {@link #origin}. */
    public Holder<Biome> biome(int x, int y, int z) {
        return biomes.get(cellIndex(x, y, z));
    }

    /** The space of the copy around a centre. */
    public static BoundingBox box(BlockPos center) {
        return BoundingBox.fromCorners(origin(center), origin(center).offset(WIDTH - 1, HEIGHT - 1, WIDTH - 1));
    }

    /** Whether the game has all of it. */
    public static boolean isLoaded(ServerLevel level, BlockPos center) {
        return RiftSide.isLoaded(level, center);
    }

    // BY POSITION IN THE DIMENSION

    public int indexOf(BlockPos pos) {
        BlockPos origin = origin();
        return index(pos.getX() - origin.getX(), pos.getY() - origin.getY(), pos.getZ() - origin.getZ());
    }

    public BlockPos positionOf(int index) {
        return origin().offset(index % WIDTH, index / (WIDTH * WIDTH), index / WIDTH % WIDTH);
    }

    /** The block there. Around the copy, stone hides the faces nobody can see. */
    public BlockState blockAt(BlockPos pos) {
        BlockPos origin = origin();
        int x = pos.getX() - origin.getX();
        int y = pos.getY() - origin.getY();
        int z = pos.getZ() - origin.getZ();
        if (x >= 0 && y >= 0 && z >= 0 && x < WIDTH && y < HEIGHT && z < WIDTH) {
            return blocks[index(x, y, z)];
        }
        return y >= HEIGHT ? Blocks.AIR.defaultBlockState()
                : Blocks.STONE.defaultBlockState();
    }

    public int brightness(LightLayer layer, BlockPos pos) {
        byte both = light[indexOf(pos)];
        return layer == LightLayer.SKY ? both >> 4 & MAX_LIGHT : both & MAX_LIGHT;
    }

    public Holder<Biome> biomeAt(BlockPos pos) {
        BlockPos origin = origin();
        return biome(pos.getX() - origin.getX(), pos.getY() - origin.getY(), pos.getZ() - origin.getZ());
    }

    // NETWORK: each kind of block is written once, then only its number in this list

    private void write(RegistryFriendlyByteBuf buffer) {
        buffer.writeBlockPos(center);
        buffer.writeResourceKey(level);
        DIMENSION_CODEC.encode(buffer, dimension);
        Map<BlockState, Integer> numbers = new LinkedHashMap<>();
        int[] kinds = new int[SIZE];
        for (int i = 0; i < SIZE; i++) {
            Integer number = numbers.putIfAbsent(blocks[i], numbers.size());
            kinds[i] = number == null ? numbers.size() - 1 : number;
        }
        buffer.writeCollection(numbers.keySet(), (buf, state) -> buf.writeVarInt(Block.getId(state)));
        buffer.writeLongArray(new SimpleBitStorage(bitsFor(numbers.size()), SIZE, kinds).getRaw());
        buffer.writeByteArray(light);
        BIOMES_CODEC.encode(buffer, biomes);
        RiftBlockChanges.writeData(buffer, blockData);
    }

    private static RiftView read(RegistryFriendlyByteBuf buffer) {
        BlockPos center = buffer.readBlockPos();
        ResourceKey<Level> level = buffer.readResourceKey(Registries.DIMENSION);
        Holder<DimensionType> dimension = DIMENSION_CODEC.decode(buffer);
        List<BlockState> kinds = buffer.readList(buf -> Block.stateById(buf.readVarInt()));
        SimpleBitStorage numbers = new SimpleBitStorage(bitsFor(kinds.size()), SIZE, buffer.readLongArray());
        BlockState[] blocks = new BlockState[SIZE];
        for (int i = 0; i < SIZE; i++) {
            blocks[i] = kinds.get(numbers.get(i));
        }
        return new RiftView(center, level, dimension, blocks, buffer.readByteArray(SIZE), BIOMES_CODEC.decode(buffer),
                RiftBlockChanges.readData(buffer));
    }

    private static int bitsFor(int count) {
        return Math.max(1, Mth.ceillog2(count));
    }
}
