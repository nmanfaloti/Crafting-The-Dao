package net.ctd.ctdmod.multiblock;

import java.util.ArrayDeque;
import java.util.LinkedHashMap;
import java.util.Map;
import java.util.Optional;
import java.util.Queue;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Holder;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.MutableComponent;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.item.BlockItem;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.SoundType;
import net.minecraft.world.level.block.state.BlockState;

/**
 * Builds the missing parts of a structure for a player, one by one, with the blocks of their
 * inventory (nothing is used in creative). The more parts the structure has, the faster each one
 * is placed, so that building never takes long: one part every {@value #TARGET_TICKS} / parts
 * ticks, at least one tick.
 * <p>
 * Never replaces a block: an occupied spot is skipped. Stops when the player walks away, leaves
 * or the controller is gone, and tells the player what is still missing.
 */
public class MultiblockBuilder {
    /** Ticks the whole structure would take, whatever its size (bounded by one part per tick). */
    static final int TARGET_TICKS = 20;
    /** Players farther than this (squared distance) from the controller stop building. */
    private static final double MAX_DISTANCE_SQR = 8 * 8;
    private static final String KEY = "multiblock.ctdmod.build.";

    private final ServerPlayer player;
    private final ServerLevel level;
    private final BlockPos controller;
    private final Queue<MultiblockPattern.Missing> queue = new ArrayDeque<>();
    private final int interval;
    private final Map<Block, Integer> missingItems = new LinkedHashMap<>();
    private int occupied;
    private int placed;
    private int cooldown;
    private boolean finished;

    MultiblockBuilder(ServerPlayer player, ServerLevel level, BlockPos controller, MultiblockPattern pattern,
            MultiblockState structure) {
        this.player = player;
        this.level = level;
        this.controller = controller;
        this.interval = intervalFor(pattern.parts().size());
        queue.addAll(structure.missing(level, controller));
    }

    /** Ticks between two parts for a structure of the given number of parts. */
    public static int intervalFor(int parts) {
        return Math.max(1, Math.round((float) TARGET_TICKS / Math.max(1, parts)));
    }

    public ServerPlayer player() {
        return player;
    }

    public boolean isFinished() {
        return finished;
    }

    /** Server side, every tick. */
    void tick() {
        if (finished) {
            return;
        }
        if (!canContinue()) {
            finish(Component.translatable(KEY + "stopped"));
            return;
        }
        if (--cooldown > 0) {
            return;
        }
        cooldown = interval;
        if (queue.isEmpty()) {
            finish(Component.translatable(KEY + "done"));
            return;
        }
        placeNext(queue.poll());
        if (queue.isEmpty()) {
            finish(Component.translatable(KEY + "done"));
        }
    }

    /** Stops at once (the player clicked again). */
    void cancel() {
        finish(Component.translatable(KEY + "cancelled"));
    }

    private boolean canContinue() {
        return !player.isRemoved()
                && player.level() == level
                && player.distanceToSqr(controller.getCenter()) <= MAX_DISTANCE_SQR
                && level.getBlockEntity(controller) instanceof MultiblockController;
    }

    private void placeNext(MultiblockPattern.Missing part) {
        BlockState current = level.getBlockState(part.pos());
        if (current.is(part.blocks())) {
            return; // Placed meanwhile (or claimed by another structure: nothing to do here)
        }
        if (!current.canBeReplaced()) {
            occupied++;
            return;
        }
        Optional<Block> block = takeFromInventory(part);
        if (block.isEmpty()) {
            missingItems.merge(firstBlock(part), 1, Integer::sum);
            return;
        }
        BlockState state = block.get().defaultBlockState();
        level.setBlock(part.pos(), state, Block.UPDATE_ALL);
        SoundType sound = state.getSoundType(level, part.pos(), player);
        level.playSound(null, part.pos(), sound.getPlaceSound(), SoundSource.BLOCKS, sound.getVolume(), sound.getPitch());
        level.sendParticles(ParticleTypes.END_ROD, part.pos().getX() + 0.5, part.pos().getY() + 0.5,
                part.pos().getZ() + 0.5, 4, 0.3, 0.3, 0.3, 0.01);
        placed++;
    }

    /** Finds a block of the part in the player's inventory and takes one (except in creative). */
    private Optional<Block> takeFromInventory(MultiblockPattern.Missing part) {
        if (player.hasInfiniteMaterials()) {
            return Optional.of(firstBlock(part));
        }
        Inventory inventory = player.getInventory();
        for (int slot = 0; slot < inventory.getContainerSize(); slot++) {
            ItemStack stack = inventory.getItem(slot);
            if (stack.getItem() instanceof BlockItem item && part.blocks().contains(item.getBlock().builtInRegistryHolder())) {
                stack.shrink(1);
                return Optional.of(item.getBlock());
            }
        }
        return Optional.empty();
    }

    private static Block firstBlock(MultiblockPattern.Missing part) {
        return part.blocks().stream().map(Holder::value).findFirst().orElseThrow();
    }

    private void finish(Component reason) {
        finished = true;
        // Whatever was not reached yet counts as missing too
        for (MultiblockPattern.Missing part : queue) {
            if (!level.getBlockState(part.pos()).is(part.blocks())) {
                missingItems.merge(firstBlock(part), 1, Integer::sum);
            }
        }
        queue.clear();
        if (level.getBlockEntity(controller) instanceof MultiblockController owner && owner.structure() != null) {
            owner.structure().pattern(level).filter(MultiblockPattern::assembleAutomatically)
                    .ifPresent(pattern -> owner.structure().tryAssemble(level, controller));
        }
        player.displayClientMessage(summary(reason), false);
    }

    /** "Built: 4 parts. Missing: 2 × Bronze Cauldron Leg; 1 spot occupied". */
    private Component summary(Component reason) {
        MutableComponent message = Component.empty().append(reason)
                .append(" ").append(Component.translatable(KEY + "placed", placed));
        if (!missingItems.isEmpty()) {
            MutableComponent list = Component.empty();
            boolean first = true;
            for (Map.Entry<Block, Integer> entry : missingItems.entrySet()) {
                if (!first) {
                    list.append(", ");
                }
                list.append(Component.translatable(KEY + "count", entry.getValue(), entry.getKey().getName()));
                first = false;
            }
            message.append(" ").append(Component.translatable(KEY + "missing", list));
        }
        if (occupied > 0) {
            message.append(" ").append(Component.translatable(KEY + "occupied", occupied));
        }
        return message;
    }
}
