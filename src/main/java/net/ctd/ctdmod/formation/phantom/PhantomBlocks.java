package net.ctd.ctdmod.formation.phantom;

import java.util.ArrayList;
import java.util.Collections;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.UUID;

import com.google.common.collect.MapMaker;

import net.ctd.ctdmod.formation.ActiveFormation;
import net.minecraft.core.BlockPos;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.ListTag;
import net.minecraft.nbt.NbtUtils;
import net.minecraft.nbt.Tag;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.block.state.BlockState;

/**
 * What a Phantom Wall saves with its formation, also known on the client.
 *
 * @param blocks   its phantom blocks, the oldest first
 * @param distance how close a player comes before a block vanishes, in blocks. 0 if the owner never chose it
 * @param placer   the owner who places blocks now, if any
 * @param clearing whether they asked once to remove all the blocks
 */
public record PhantomBlocks(Map<BlockPos, BlockState> blocks, int distance, Optional<UUID> placer,
        boolean clearing) {
    private static final String TAG = "PhantomBlocks";
    private static final String TAG_STATES = "States";
    private static final String TAG_PLACES = "Places";
    private static final String TAG_STATE_OF_PLACES = "StateOfPlaces";
    private static final String TAG_DISTANCE = "Distance";
    private static final String TAG_PLACER = "Placer";
    private static final String TAG_CLEARING = "Clearing";

    /** What was read, for as long as the data it comes from is there. It is never changed, only replaced. */
    private static final Map<CompoundTag, PhantomBlocks> KNOWN = new MapMaker().weakKeys().makeMap();

    public static PhantomBlocks of(ActiveFormation formation) {
        return KNOWN.computeIfAbsent(formation.effectData(), data -> read(data.getCompound(TAG)));
    }

    void saveTo(ActiveFormation formation) {
        CompoundTag data = formation.effectData().copy();
        data.put(TAG, write());
        formation.setEffectData(data);
    }

    // SAVING

    /** The blocks of a mod that is gone are forgotten. */
    private static PhantomBlocks read(CompoundTag tag) {
        List<BlockState> states = tag.getList(TAG_STATES, Tag.TAG_COMPOUND).stream()
                .map(state -> NbtUtils.readBlockState(BuiltInRegistries.BLOCK.asLookup(), (CompoundTag) state))
                .toList();
        long[] places = tag.getLongArray(TAG_PLACES);
        int[] stateOfPlaces = tag.getIntArray(TAG_STATE_OF_PLACES);
        Map<BlockPos, BlockState> blocks = new LinkedHashMap<>();
        for (int i = 0; i < places.length; i++) {
            BlockState state = states.get(stateOfPlaces[i]);
            if (!state.isAir()) {
                blocks.put(BlockPos.of(places[i]), state);
            }
        }
        return new PhantomBlocks(Collections.unmodifiableMap(blocks), tag.getInt(TAG_DISTANCE),
                tag.hasUUID(TAG_PLACER) ? Optional.of(tag.getUUID(TAG_PLACER)) : Optional.empty(),
                tag.getBoolean(TAG_CLEARING));
    }

    /** Each kind of block is only written once: a wall is made of a few of them. */
    private CompoundTag write() {
        List<BlockState> states = blocks.values().stream().distinct().toList();
        ListTag stateTags = new ListTag();
        states.forEach(state -> stateTags.add(NbtUtils.writeBlockState(state)));
        CompoundTag tag = new CompoundTag();
        tag.put(TAG_STATES, stateTags);
        tag.putLongArray(TAG_PLACES, blocks.keySet().stream().map(BlockPos::asLong).toList());
        tag.putIntArray(TAG_STATE_OF_PLACES, blocks.values().stream().map(states::indexOf).toList());
        tag.putInt(TAG_DISTANCE, distance);
        placer.ifPresent(player -> tag.putUUID(TAG_PLACER, player));
        tag.putBoolean(TAG_CLEARING, clearing);
        return tag;
    }

    // CHANGES

    public boolean isPlacedBy(Player player) {
        return placer.filter(player.getUUID()::equals).isPresent();
    }

    /** With some blocks put, or removed where the state is air. */
    PhantomBlocks with(Map<BlockPos, BlockState> changes) {
        Map<BlockPos, BlockState> changed = new LinkedHashMap<>(blocks);
        changes.forEach((pos, state) -> {
            if (state.isAir()) {
                changed.remove(pos);
            } else {
                changed.put(pos.immutable(), state);
            }
        });
        return new PhantomBlocks(Collections.unmodifiableMap(changed), distance, placer, false);
    }

    PhantomBlocks without(List<BlockPos> places) {
        Map<BlockPos, BlockState> changed = new LinkedHashMap<>(blocks);
        new ArrayList<>(places).forEach(changed::remove);
        return new PhantomBlocks(Collections.unmodifiableMap(changed), distance, placer, clearing);
    }

    PhantomBlocks withDistance(int chosen) {
        return new PhantomBlocks(blocks, chosen, placer, clearing);
    }

    PhantomBlocks placedBy(Optional<UUID> player) {
        return new PhantomBlocks(blocks, distance, player, false);
    }

    PhantomBlocks clearing(boolean asked) {
        return new PhantomBlocks(blocks, distance, placer, asked);
    }
}
