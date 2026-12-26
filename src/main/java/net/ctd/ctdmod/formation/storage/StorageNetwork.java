package net.ctd.ctdmod.formation.storage;

import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Optional;
import java.util.Set;
import java.util.function.Predicate;
import java.util.stream.Collectors;

import net.ctd.ctdmod.CTDMod;
import net.ctd.ctdmod.formation.ActiveFormation;
import net.ctd.ctdmod.formation.FormationShape;
import net.ctd.ctdmod.formation.ZoneBlocks;
import net.ctd.ctdmod.formation.rune.RuneValues;
import net.ctd.ctdmod.mixin.BaseContainerAccessor;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.tags.TagKey;
import net.minecraft.world.CompoundContainer;
import net.minecraft.world.Container;
import net.minecraft.world.LockCode;
import net.minecraft.world.RandomizableContainer;
import net.minecraft.world.inventory.AbstractContainerMenu;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.ChestBlock;
import net.minecraft.world.level.block.entity.BaseContainerBlockEntity;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.properties.ChestType;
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

    /** Where the chests of a formation are linked: its zone, and higher with some runes. Works on both sides. */
    public static FormationShape zoneOf(ActiveFormation formation) {
        return formation.shape().higher(formation.runes().addWhole(RuneValues.CHEST_HEIGHT, 1));
    }

    /** Whether some chests of a formation are what a menu shows. */
    static boolean isShownBy(AbstractContainerMenu menu, ActiveFormation formation) {
        Set<Container> open = containersOf(menu);
        return containersIn((ServerLevel) formation.level(), zoneOf(formation)).stream()
                .anyMatch(chest -> isAmong(open, chest));
    }

    private static Set<Container> containersOf(AbstractContainerMenu menu) {
        return menu.slots.stream().map(slot -> slot.container).collect(Collectors.toSet());
    }

    /** Whether it is one of some containers, or a half of one. */
    private static boolean isAmong(Set<Container> containers, BlockEntity chest) {
        return containers.stream().anyMatch(container -> container == chest
                || container instanceof CompoundContainer pair && chest instanceof Container half
                        && pair.contains(half));
    }

    /** The chests of the zone, nearest to the centre first. Only valid until a block changes. */
    public static List<IItemHandler> find(ServerLevel level, FormationShape shape) {
        return find(level, shape, chest -> true);
    }

    /** The same, without the chests that a player has open. */
    public static List<IItemHandler> findClosed(ServerLevel level, FormationShape shape) {
        Set<Container> open = level.players().stream()
                .flatMap(player -> containersOf(player.containerMenu).stream()).collect(Collectors.toSet());
        return find(level, shape, chest -> !isAmong(open, chest));
    }

    /** Where the containers of an annex are, nearest to its entrance first. */
    static List<BlockPos> placesIn(StorageAnnex annex) {
        return ZoneBlocks.findIn(annex.level(), annex.zone(), annex.entrance(), StorageNetwork::isContainer).stream()
                .map(BlockEntity::getBlockPos).toList();
    }

    /** The items of the chest at a place, if it can be used now. A double chest is only found at one of its halves. */
    static Optional<IItemHandler> itemsAt(ServerLevel level, BlockPos pos) {
        BlockEntity chest = level.isLoaded(pos) ? level.getBlockEntity(pos) : null;
        if (chest == null || !isContainer(chest)) {
            return Optional.empty();
        }
        Optional<BlockPos> otherHalf = otherHalf(level, chest);
        boolean isSecondHalf = otherHalf.filter(other -> other.compareTo(pos) < 0).isPresent();
        return isSecondHalf || !isUsable(level, chest, otherHalf) ? Optional.empty() : itemsOf(level, chest);
    }

    private static Optional<IItemHandler> itemsOf(ServerLevel level, BlockEntity chest) {
        return Optional.ofNullable(level.getCapability(Capabilities.ItemHandler.BLOCK, chest.getBlockPos(),
                chest.getBlockState(), chest, ACCESS_SIDE));
    }

    private static List<IItemHandler> find(ServerLevel level, FormationShape shape, Predicate<BlockEntity> filter) {
        Set<BlockPos> linked = new HashSet<>();
        List<IItemHandler> chests = new ArrayList<>();
        for (BlockEntity chest : containersIn(level, shape)) {
            Optional<BlockPos> otherHalf = otherHalf(level, chest);
            if (linked.contains(chest.getBlockPos()) || !isUsable(level, chest, otherHalf) || !filter.test(chest)) {
                continue;
            }
            itemsOf(level, chest).ifPresent(items -> {
                chests.add(items);
                linked.add(chest.getBlockPos());
                otherHalf.ifPresent(linked::add);
            });
        }
        return chests;
    }

    private static List<BlockEntity> containersIn(ServerLevel level, FormationShape shape) {
        return ZoneBlocks.find(level, shape, StorageNetwork::isContainer);
    }

    private static boolean isContainer(BlockEntity entity) {
        return entity.getBlockState().is(CONTAINERS);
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
