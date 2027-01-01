package net.ctd.ctdmod.village.murim.event;

import java.util.ArrayList;
import java.util.List;

import net.ctd.ctdmod.village.murim.folk.House;
import net.ctd.ctdmod.village.murim.folk.Village;
import net.ctd.ctdmod.village.murim.furniture.StorageEntity;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.ChunkPos;
import net.minecraft.world.level.block.entity.RandomizableContainerBlockEntity;
import net.minecraft.world.level.chunk.LevelChunk;
import net.minecraft.world.level.levelgen.structure.BoundingBox;

/** What a village keeps in its houses, and nobody has opened yet: what players put or opened no longer has its loot table. */
public final class Stores {
    private Stores() {
    }

    public static boolean isUntouched(RandomizableContainerBlockEntity chest) {
        return !chest.isRemoved() && chest.getLootTable() != null;
    }

    /** Whether each player finds their own things there: then nobody can take them. */
    public static boolean isForEach(RandomizableContainerBlockEntity chest) {
        return chest instanceof StorageEntity storage && storage.isForEach();
    }

    /** Where the world is loaded. */
    public static List<RandomizableContainerBlockEntity> untouched(ServerLevel level, Village village) {
        List<RandomizableContainerBlockEntity> found = new ArrayList<>();
        village.bounds().ifPresent(all -> ChunkPos.rangeClosed(new ChunkPos(all.minX() >> 4, all.minZ() >> 4), new ChunkPos(all.maxX() >> 4, all.maxZ() >> 4)).forEach(at -> {
            LevelChunk chunk = level.getChunkSource().getChunkNow(at.x, at.z);
            if (chunk != null) {
                chunk.getBlockEntities().values().stream().filter(RandomizableContainerBlockEntity.class::isInstance).map(RandomizableContainerBlockEntity.class::cast)
                        .filter(chest -> isUntouched(chest) && village.houses().stream().map(House::box).anyMatch(box -> isIn(box, chest))).forEach(found::add);
            }
        }));
        return found;
    }

    private static boolean isIn(BoundingBox box, RandomizableContainerBlockEntity chest) {
        return box.isInside(chest.getBlockPos());
    }

    /** @return what was there; nothing changes where each player finds their own things */
    public static List<ItemStack> empty(RandomizableContainerBlockEntity chest) {
        List<ItemStack> all = new ArrayList<>();
        if (isForEach(chest)) {
            return all;
        }
        chest.unpackLootTable(null);
        for (int slot = 0; slot < chest.getContainerSize(); slot++) {
            ItemStack stack = chest.removeItemNoUpdate(slot);
            if (!stack.isEmpty()) {
                all.add(stack);
            }
        }
        chest.setChanged();
        return all;
    }
}
