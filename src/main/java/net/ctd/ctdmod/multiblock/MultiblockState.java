package net.ctd.ctdmod.multiblock;

import java.util.List;
import java.util.Optional;

import net.ctd.ctdmod.core.definition.CTDBlocks;
import net.minecraft.world.level.block.Block;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Holder;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.resources.ResourceKey;
import net.minecraft.world.level.Level;

/**
 * Whether the multiblock structure of a controller is formed, and the operations to form and
 * undo it, including the invisible blocks that fill its empty places. A component of the controller's block entity, which saves it and calls {@link #tick}.
 * <p>
 * Unformed, the structure is checked every {@value #CHECK_INTERVAL} ticks and forms when complete
 * (if its pattern {@link MultiblockPattern#assembleAutomatically() assembles automatically};
 * otherwise only {@link #tryAssemble} forms it). Formed, removing a part undoes it at once, and a
 * slower check catches any other change.
 */
public class MultiblockState {
    private static final String FORMED_TAG = "Formed";
    /** Ticks between two checks of an unformed structure. */
    private static final int CHECK_INTERVAL = 20;
    /** Ticks between two checks of a formed structure (removals are reported at once). */
    private static final int FORMED_CHECK_INTERVAL = 100;

    private final ResourceKey<MultiblockPattern> patternKey;
    private final Runnable onChange;
    private boolean formed;

    /**
     * @param onChange called when the structure forms or is undone (to save and sync the controller)
     */
    public MultiblockState(ResourceKey<MultiblockPattern> patternKey, Runnable onChange) {
        this.patternKey = patternKey;
        this.onChange = onChange;
    }

    public boolean isFormed() {
        return formed;
    }

    public Optional<MultiblockPattern> pattern(Level level) {
        return level.registryAccess().registry(MultiblockPatterns.REGISTRY)
                .flatMap(registry -> registry.getHolder(patternKey))
                .map(Holder::value);
    }

    /** The parts that are not in place, empty when the structure is complete. */
    public List<MultiblockPattern.Missing> missing(Level level, BlockPos controller) {
        return pattern(level)
                .map(pattern -> pattern.missing(level, controller, (pos, part) -> isFreeFor(level, pos, controller)))
                .orElse(List.of());
    }

    /** Server side, every tick. */
    public void tick(Level level, BlockPos controller) {
        long time = level.getGameTime() + controller.asLong(); // Spread the checks of different controllers
        if (formed) {
            if (time % FORMED_CHECK_INTERVAL == 0) {
                if (missing(level, controller).isEmpty()) {
                    fill(level, controller); // A block that was in the way may be gone
                } else {
                    disassemble(level, controller);
                }
            }
        } else if (time % CHECK_INTERVAL == 0
                && pattern(level).map(MultiblockPattern::assembleAutomatically).orElse(false)) {
            tryAssemble(level, controller);
        }
    }

    /**
     * Forms the structure if it is complete: every part joins the controller and turns invisible.
     *
     * @return whether the structure is formed
     */
    public boolean tryAssemble(Level level, BlockPos controller) {
        if (formed) {
            return true;
        }
        Optional<MultiblockPattern> pattern = pattern(level);
        if (pattern.isEmpty() || !missing(level, controller).isEmpty()) {
            return false;
        }
        for (MultiblockPattern.Part part : pattern.get().parts()) {
            MultiblockPartBlock.setFormed(level, controller.offset(part.offset()), controller);
        }
        formed = true;
        fill(level, controller);
        onChange.run();
        return true;
    }

    /** Puts invisible fillers in the empty places the model goes through; anything already there is left alone. */
    private static void fill(Level level, BlockPos controller) {
        for (BlockPos pos : modelPositions(level, controller)) {
            if (level.getBlockState(pos).isAir()) {
                level.setBlock(pos, CTDBlocks.MULTIBLOCK_FILLER.get().defaultBlockState(), Block.UPDATE_CLIENTS);
                MultiblockPartBlock.setFormed(level, pos, controller);
            }
        }
    }

    private static List<BlockPos> modelPositions(Level level, BlockPos controller) {
        return level.getBlockEntity(controller) instanceof MultiblockController owner
                ? owner.formedCells().stream().map(controller::offset).toList() : List.of();
    }

    /** Undoes the structure: the parts that still belong to this controller show again. */
    public void disassemble(Level level, BlockPos controller) {
        if (!formed) {
            return;
        }
        formed = false;
        pattern(level).ifPresent(pattern -> {
            for (MultiblockPattern.Part part : pattern.parts()) {
                BlockPos pos = controller.offset(part.offset());
                if (level.getBlockEntity(pos) instanceof MultiblockPartEntity entity
                        && controller.equals(entity.controller())) {
                    MultiblockPartBlock.setFormed(level, pos, null);
                }
            }
        });
        for (BlockPos pos : modelPositions(level, controller)) {
            if (level.getBlockState(pos).getBlock() instanceof MultiblockFillerBlock
                    && level.getBlockEntity(pos) instanceof MultiblockPartEntity filler
                    && controller.equals(filler.controller())) {
                level.removeBlock(pos, false);
            }
        }
        onChange.run();
    }

    private static boolean isFreeFor(Level level, BlockPos pos, BlockPos controller) {
        return !(level.getBlockEntity(pos) instanceof MultiblockPartEntity part) || part.isFreeFor(controller);
    }

    // NBT

    public void save(CompoundTag tag) {
        tag.putBoolean(FORMED_TAG, formed);
    }

    public void load(CompoundTag tag) {
        formed = tag.getBoolean(FORMED_TAG);
    }
}
