package net.ctd.ctdmod.multiblock;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.function.BiPredicate;

import com.mojang.serialization.Codec;
import com.mojang.serialization.DataResult;
import com.mojang.serialization.codecs.RecordCodecBuilder;

import net.minecraft.core.BlockPos;
import net.minecraft.core.HolderSet;
import net.minecraft.core.RegistryCodecs;
import net.minecraft.core.registries.Registries;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;

/**
 * The shape of a multiblock structure, read from datapack JSON
 * ({@code data/<namespace>/ctdmod/multiblock/<name>.json}):
 *
 * <pre>
 * {
 *   "layers": [ ["L.L", "...", "L.L"], ["...", ".C.", "..."] ],
 *   "key": { "L": "ctdmod:bronze_cauldron_leg" }
 * }
 * </pre>
 *
 * Layers go from bottom to top; in a layer, rows go from north to south and characters from west
 * to east. {@value #CONTROLLER} is the controller (the block that owns the structure) and
 * {@value #ANY} accepts any block. Every other character is looked up in {@code key}: a block, a
 * list of blocks or a {@code #tag}. Patterns are not rotated, so keep them symmetric.
 *
 * @param assembleAutomatically whether the structure forms as soon as it is complete; when
 *                              {@code false} it only forms when something calls
 *                              {@link MultiblockState#tryAssemble} (e.g. a forge hammer, later)
 */
public record MultiblockPattern(List<List<String>> layers, Map<String, HolderSet<Block>> key,
        boolean assembleAutomatically) {
    public static final char CONTROLLER = 'C';
    public static final char ANY = '.';

    public static final Codec<MultiblockPattern> CODEC = RecordCodecBuilder.<MultiblockPattern>create(instance -> instance.group(
            Codec.STRING.listOf().listOf().fieldOf("layers").forGetter(MultiblockPattern::layers),
            Codec.unboundedMap(Codec.STRING, RegistryCodecs.homogeneousList(Registries.BLOCK)).fieldOf("key")
                    .forGetter(MultiblockPattern::key),
            Codec.BOOL.optionalFieldOf("assemble_automatically", true)
                    .forGetter(MultiblockPattern::assembleAutomatically)
    ).apply(instance, MultiblockPattern::new)).validate(MultiblockPattern::validate);

    /** One block of the structure, relative to the controller. */
    public record Part(BlockPos offset, HolderSet<Block> blocks) {
    }

    /** A part that is not in place, at its position in the world. */
    public record Missing(BlockPos pos, BlockPos offset, HolderSet<Block> blocks) {
    }

    private static DataResult<MultiblockPattern> validate(MultiblockPattern pattern) {
        int controllers = 0;
        for (List<String> layer : pattern.layers) {
            for (String row : layer) {
                for (char c : row.toCharArray()) {
                    if (c == CONTROLLER) {
                        controllers++;
                    } else if (c != ANY && !pattern.key.containsKey(String.valueOf(c))) {
                        return DataResult.error(() -> "Multiblock pattern uses '" + c + "', which is not in its key");
                    }
                }
            }
        }
        int found = controllers;
        return found == 1 ? DataResult.success(pattern)
                : DataResult.error(() -> "Multiblock pattern needs exactly one '" + CONTROLLER + "', found " + found);
    }

    /** Every part of the structure (the controller excluded), relative to the controller. */
    public List<Part> parts() {
        BlockPos controller = controllerPosition();
        List<Part> parts = new ArrayList<>();
        forEachCell((pos, c) -> {
            if (c != CONTROLLER && c != ANY) {
                parts.add(new Part(pos.subtract(controller), key.get(String.valueOf(c))));
            }
        });
        return parts;
    }

    /**
     * The parts that are not in place around a controller.
     *
     * @param available whether the block at a position may be used by this structure (e.g. it is
     *                  not already part of another one)
     */
    public List<Missing> missing(Level level, BlockPos controller, BiPredicate<BlockPos, Part> available) {
        List<Missing> missing = new ArrayList<>();
        for (Part part : parts()) {
            BlockPos pos = controller.offset(part.offset());
            if (!level.getBlockState(pos).is(part.blocks()) || !available.test(pos, part)) {
                missing.add(new Missing(pos, part.offset(), part.blocks()));
            }
        }
        return missing;
    }

    /** Position of the controller in the pattern grid (x east, y up, z south). */
    private BlockPos controllerPosition() {
        BlockPos[] found = new BlockPos[1];
        forEachCell((pos, c) -> {
            if (c == CONTROLLER) {
                found[0] = pos;
            }
        });
        return found[0];
    }

    private interface CellVisitor {
        void visit(BlockPos pos, char c);
    }

    private void forEachCell(CellVisitor visitor) {
        for (int y = 0; y < layers.size(); y++) {
            List<String> layer = layers.get(y);
            for (int z = 0; z < layer.size(); z++) {
                String row = layer.get(z);
                for (int x = 0; x < row.length(); x++) {
                    visitor.visit(new BlockPos(x, y, z), row.charAt(x));
                }
            }
        }
    }
}
