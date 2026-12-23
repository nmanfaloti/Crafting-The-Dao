package net.ctd.ctdmod.formation.teleportation;

import java.util.Arrays;

import it.unimi.dsi.fastutil.ints.Int2ObjectMap;
import it.unimi.dsi.fastutil.ints.Int2ObjectOpenHashMap;
import it.unimi.dsi.fastutil.ints.IntSet;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.state.BlockState;

/**
 * What changed in a {@link RiftView}, by {@link RiftView#index}.
 *
 * @param blocks    the new blocks
 * @param blockData the new data of blocks that have some
 * @param litPlaces the places whose light changed
 * @param light     their new light, in the same order
 */
public record RiftBlockChanges(Int2ObjectMap<BlockState> blocks, Int2ObjectMap<CompoundTag> blockData,
        int[] litPlaces, byte[] light) {
    public static final StreamCodec<RegistryFriendlyByteBuf, RiftBlockChanges> STREAM_CODEC =
            StreamCodec.of((buffer, changes) -> changes.write(buffer), RiftBlockChanges::read);

    /** What must change in a view to get another one. */
    static RiftBlockChanges between(RiftView old, RiftView latest) {
        Int2ObjectMap<BlockState> blocks = new Int2ObjectOpenHashMap<>();
        int[] places = new int[RiftView.SIZE];
        int count = 0;
        for (int i = 0; i < RiftView.SIZE; i++) {
            if (old.blocks()[i] != latest.blocks()[i]) {
                blocks.put(i, latest.blocks()[i]);
            }
            if (old.light()[i] != latest.light()[i]) {
                places[count++] = i;
            }
        }
        Int2ObjectMap<CompoundTag> data = new Int2ObjectOpenHashMap<>(latest.blockData());
        data.int2ObjectEntrySet().removeIf(entry -> entry.getValue().equals(old.blockData().get(entry.getIntKey())));
        int[] lit = Arrays.copyOf(places, count);
        byte[] light = new byte[count];
        for (int i = 0; i < count; i++) {
            light[i] = latest.light()[lit[i]];
        }
        return new RiftBlockChanges(blocks, data, lit, light);
    }

    RiftBlockChanges(Int2ObjectMap<BlockState> blocks, Int2ObjectMap<CompoundTag> blockData) {
        this(blocks, blockData, new int[0], new byte[0]);
    }

    /** Forgets the blocks of some places. */
    RiftBlockChanges without(IntSet places) {
        blocks.keySet().removeAll(places);
        blockData.keySet().removeAll(places);
        return this;
    }

    boolean isEmpty() {
        return blocks.isEmpty() && blockData.isEmpty() && litPlaces.length == 0;
    }

    /** The view once changed. */
    public RiftView applyTo(RiftView view) {
        BlockState[] newBlocks = view.blocks();
        Int2ObjectMap<CompoundTag> newData = view.blockData();
        if (!blocks.isEmpty() || !blockData.isEmpty()) {
            newBlocks = newBlocks.clone();
            newData = new Int2ObjectOpenHashMap<>(newData);
            for (Int2ObjectMap.Entry<BlockState> entry : blocks.int2ObjectEntrySet()) {
                newBlocks[entry.getIntKey()] = entry.getValue();
                newData.remove(entry.getIntKey());
            }
            newData.putAll(blockData);
        }
        byte[] newLight = view.light();
        if (litPlaces.length > 0) {
            newLight = newLight.clone();
            for (int i = 0; i < litPlaces.length; i++) {
                newLight[litPlaces[i]] = light[i];
            }
        }
        return new RiftView(view.center(), view.level(), view.dimension(), newBlocks, newLight, view.biomes(),
                newData);
    }

    // NETWORK

    private void write(RegistryFriendlyByteBuf buffer) {
        buffer.writeVarInt(blocks.size());
        blocks.int2ObjectEntrySet().forEach(entry -> {
            buffer.writeVarInt(entry.getIntKey());
            buffer.writeVarInt(Block.getId(entry.getValue()));
        });
        writeData(buffer, blockData);
        buffer.writeVarInt(litPlaces.length);
        int previous = 0;
        for (int place : litPlaces) {
            buffer.writeVarInt(place - previous); // Small numbers take less room
            previous = place;
        }
        buffer.writeBytes(light);
    }

    private static RiftBlockChanges read(RegistryFriendlyByteBuf buffer) {
        Int2ObjectMap<BlockState> blocks = new Int2ObjectOpenHashMap<>();
        for (int left = buffer.readVarInt(); left > 0; left--) {
            blocks.put(buffer.readVarInt(), Block.stateById(buffer.readVarInt()));
        }
        Int2ObjectMap<CompoundTag> data = readData(buffer);
        int[] places = new int[Math.min(buffer.readVarInt(), RiftView.SIZE)];
        int previous = 0;
        for (int i = 0; i < places.length; i++) {
            previous += buffer.readVarInt();
            places[i] = previous;
        }
        byte[] light = new byte[places.length];
        buffer.readBytes(light);
        return new RiftBlockChanges(blocks, data, places, light);
    }

    static void writeData(RegistryFriendlyByteBuf buffer, Int2ObjectMap<CompoundTag> data) {
        buffer.writeVarInt(data.size());
        data.int2ObjectEntrySet().forEach(entry -> {
            buffer.writeVarInt(entry.getIntKey());
            buffer.writeNbt(entry.getValue());
        });
    }

    static Int2ObjectMap<CompoundTag> readData(RegistryFriendlyByteBuf buffer) {
        Int2ObjectMap<CompoundTag> data = new Int2ObjectOpenHashMap<>();
        for (int left = buffer.readVarInt(); left > 0; left--) {
            data.put(buffer.readVarInt(), buffer.readNbt());
        }
        return data;
    }
}
