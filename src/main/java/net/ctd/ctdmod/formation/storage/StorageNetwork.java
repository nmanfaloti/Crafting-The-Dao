package net.ctd.ctdmod.formation.storage;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.HashSet;
import java.util.List;
import java.util.Optional;
import java.util.Set;

import net.ctd.ctdmod.CTDMod;
import net.ctd.ctdmod.formation.FormationShape;
import net.ctd.ctdmod.mixin.BaseContainerAccessor;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.SectionPos;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.tags.TagKey;
import net.minecraft.world.LockCode;
import net.minecraft.world.RandomizableContainer;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.ChestBlock;
import net.minecraft.world.level.block.entity.BaseContainerBlockEntity;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.properties.ChestType;
import net.minecraft.world.level.chunk.LevelChunk;
import net.neoforged.neoforge.capabilities.Capabilities;
import net.neoforged.neoforge.items.IItemHandler;

/** Finds the chests of a formation: the blocks of the {@link #CONTAINERS} tag in its zone. */
public final class StorageNetwork {
    public static final TagKey<Block> CONTAINERS = TagKey.create(Registries.BLOCK,
            ResourceLocation.fromNamespaceAndPath(CTDMod.MODID, "storage_containers"));

    /** Chests are used as a hopper over them would, so that each one keeps its rules on what it accepts. */
    private static final Direction ACCESS_SIDE = Direction.UP;

    private StorageNetwork() {
    }

    /** The chests of the zone, nearest to the centre first. Only valid until a block changes. */
    public static List<IItemHandler> find(ServerLevel level, FormationShape shape) {
        Set<BlockPos> linked = new HashSet<>();
        List<IItemHandler> chests = new ArrayList<>();
        for (BlockEntity chest : containersIn(level, shape)) {
            Optional<BlockPos> otherHalf = otherHalf(level, chest);
            if (linked.contains(chest.getBlockPos()) || !isUsable(level, chest, otherHalf)) {
                continue;
            }
            IItemHandler items = level.getCapability(Capabilities.ItemHandler.BLOCK, chest.getBlockPos(),
                    chest.getBlockState(), chest, ACCESS_SIDE);
            if (items != null) {
                chests.add(items);
                linked.add(chest.getBlockPos());
                otherHalf.ifPresent(linked::add);
            }
        }
        return chests;
    }

    private static List<BlockEntity> containersIn(ServerLevel level, FormationShape shape) {
        BlockPos core = shape.core();
        int radius = shape.blockReach();
        List<BlockEntity> found = new ArrayList<>();
        for (int x = SectionPos.blockToSectionCoord(core.getX() - radius);
                x <= SectionPos.blockToSectionCoord(core.getX() + radius); x++) {
            for (int z = SectionPos.blockToSectionCoord(core.getZ() - radius);
                    z <= SectionPos.blockToSectionCoord(core.getZ() + radius); z++) {
                LevelChunk chunk = level.getChunkSource().getChunkNow(x, z);
                if (chunk != null) {
                    chunk.getBlockEntities().values().stream()
                            .filter(entity -> entity.getBlockState().is(CONTAINERS)
                                    && shape.contains(entity.getBlockPos().getCenter()))
                            .forEach(found::add);
                }
            }
        }
        found.sort(Comparator.<BlockEntity>comparingDouble(entity -> entity.getBlockPos().distSqr(core))
                .thenComparing(BlockEntity::getBlockPos));
        return found;
    }

    /** Whether the whole chest is loaded and can be opened. */
    private static boolean isUsable(ServerLevel level, BlockEntity chest, Optional<BlockPos> otherHalf) {
        return isOpen(chest) && (otherHalf.isEmpty()
                || level.isLoaded(otherHalf.get()) && isOpen(level.getBlockEntity(otherHalf.get())));
    }

    /** Not for a chest with a lock, nor for one whose loot does not exist yet. */
    private static boolean isOpen(BlockEntity chest) {
        boolean locked = chest instanceof BaseContainerBlockEntity
                && !((BaseContainerAccessor) chest).ctdmod$getLockKey().equals(LockCode.NO_LOCK);
        boolean hasLoot = chest instanceof RandomizableContainer container && container.getLootTable() != null;
        return !locked && !hasLoot;
    }

    /** Where the other half of a double chest is. When it is not loaded, it is supposed to be there. */
    private static Optional<BlockPos> otherHalf(ServerLevel level, BlockEntity chest) {
        BlockState state = chest.getBlockState();
        if (!(state.getBlock() instanceof ChestBlock) || state.getValue(ChestBlock.TYPE) == ChestType.SINGLE) {
            return Optional.empty();
        }
        BlockPos other = chest.getBlockPos().relative(ChestBlock.getConnectedDirection(state));
        return Optional.of(other).filter(pos -> !level.isLoaded(pos) || isPair(state, level.getBlockState(pos)));
    }

    private static boolean isPair(BlockState half, BlockState other) {
        return other.is(half.getBlock())
                && other.getValue(ChestBlock.FACING) == half.getValue(ChestBlock.FACING)
                && other.getValue(ChestBlock.TYPE) == half.getValue(ChestBlock.TYPE).getOpposite();
    }
}
