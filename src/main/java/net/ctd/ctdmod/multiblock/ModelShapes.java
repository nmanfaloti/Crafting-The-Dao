package net.ctd.ctdmod.multiblock;

import java.io.IOException;
import java.io.InputStream;
import java.io.InputStreamReader;
import java.nio.charset.StandardCharsets;
import java.util.List;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;

import com.google.gson.JsonParseException;
import com.google.gson.JsonParser;
import com.mojang.serialization.Codec;
import com.mojang.serialization.JsonOps;

import net.ctd.ctdmod.CTDMod;
import net.minecraft.core.BlockPos;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.shapes.VoxelShape;

/**
 * Shapes of single blocks that follow their model, read from {@code data/<namespace>/block_shape/<block>.json} in the
 * mod's jar: a list of boxes in pixels, written by {@code tools/models3d/pixel_pots.py} along with the model. They
 * are part of the mod rather than of a datapack: both sides must agree on them before any world is loaded.
 */
public final class ModelShapes {
    private static final Codec<List<AABB>> CODEC = MultiblockShapes.PIXEL_BOX_CODEC.listOf();
    private static final Map<Block, VoxelShape> SHAPES = new ConcurrentHashMap<>();

    private ModelShapes() {
    }

    /** The shape of the block's model, or {@code fallback} if it has no file. */
    public static VoxelShape of(Block block, VoxelShape fallback) {
        return SHAPES.computeIfAbsent(block, key -> load(BuiltInRegistries.BLOCK.getKey(key), fallback));
    }

    private static VoxelShape load(ResourceLocation id, VoxelShape fallback) {
        String file = "/data/" + id.getNamespace() + "/block_shape/" + id.getPath() + ".json";
        try (InputStream in = CTDMod.class.getResourceAsStream(file)) {
            if (in == null) {
                return fallback;
            }
            List<AABB> boxes = CODEC.parse(JsonOps.INSTANCE,
                    JsonParser.parseReader(new InputStreamReader(in, StandardCharsets.UTF_8))).getOrThrow();
            return MultiblockShapes.cut(boxes, BlockPos.ZERO).optimize();
        } catch (IOException | JsonParseException | IllegalStateException e) {
            CTDMod.LOGGER.error("Could not read the block shape {}", file, e);
            return fallback;
        }
    }
}
