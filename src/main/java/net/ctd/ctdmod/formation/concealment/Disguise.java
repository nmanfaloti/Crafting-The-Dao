package net.ctd.ctdmod.formation.concealment;

import org.jetbrains.annotations.Nullable;

import com.mojang.logging.LogUtils;

import it.unimi.dsi.fastutil.longs.Long2ObjectMap;
import it.unimi.dsi.fastutil.longs.Long2ObjectOpenHashMap;
import net.minecraft.core.BlockPos;
import net.minecraft.core.HolderGetter;
import net.minecraft.core.registries.Registries;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.ListTag;
import net.minecraft.nbt.NbtUtils;
import net.minecraft.nbt.Tag;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.state.BlockState;

/**
 * What strangers see in place of a secret passage that is a part of a structure. The natural terrain of the seed does
 * not know the structures, so it would show a hole in a built mountain; the structure therefore comes with a template
 * of the blocks that close the passage. All that is not in the template is seen as it is.
 * <p>
 * Saved with the data of the effect: {@code Disguise: {Template: "namespace:path", X: 0, Y: 0, Z: 0}}, the numbers
 * being the place of the first corner of the template from the core. The structure must not be rotated.
 */
final class Disguise {
    private static final String TAG_DISGUISE = "Disguise";
    private static final String TAG_TEMPLATE = "Template";

    private final Long2ObjectMap<BlockState> blocks = new Long2ObjectOpenHashMap<>();

    private Disguise(HolderGetter<Block> known, CompoundTag template, BlockPos corner) {
        ListTag palette = template.getList("palette", Tag.TAG_COMPOUND);
        BlockState[] states = new BlockState[palette.size()];
        for (int i = 0; i < states.length; i++) {
            states[i] = NbtUtils.readBlockState(known, palette.getCompound(i));
        }
        ListTag saved = template.getList("blocks", Tag.TAG_COMPOUND);
        for (int i = 0; i < saved.size(); i++) {
            CompoundTag block = saved.getCompound(i);
            ListTag pos = block.getList("pos", Tag.TAG_INT);
            blocks.put(corner.offset(pos.getInt(0), pos.getInt(1), pos.getInt(2)).asLong(),
                    states[block.getInt("state")]);
        }
    }

    /** The disguise saved with a concealment, or {@code null} if it has none or its template is missing. */
    @Nullable
    static Disguise of(ServerLevel level, BlockPos core, CompoundTag effectData) {
        CompoundTag saved = effectData.getCompound(TAG_DISGUISE);
        ResourceLocation id = ResourceLocation.tryParse(saved.getString(TAG_TEMPLATE));
        if (!saved.contains(TAG_TEMPLATE) || id == null) {
            return null;
        }
        BlockPos corner = core.offset(saved.getInt("X"), saved.getInt("Y"), saved.getInt("Z"));
        return level.getStructureManager().get(id)
                .map(template -> new Disguise(level.registryAccess().lookupOrThrow(Registries.BLOCK),
                        template.save(new CompoundTag()), corner))
                .orElseGet(() -> {
                    LogUtils.getLogger().warn("The concealment at {} has no template {}", core, id);
                    return null;
                });
    }

    /** The block shown at a place, or {@code null} if the real one is seen. */
    @Nullable
    BlockState at(BlockPos pos) {
        return blocks.get(pos.asLong());
    }

    boolean covers(BlockPos pos) {
        return blocks.containsKey(pos.asLong());
    }
}
