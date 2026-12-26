package net.ctd.ctdmod.formation.phantom;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;

import net.ctd.ctdmod.CTDMod;
import net.ctd.ctdmod.formation.ActiveFormation;
import net.ctd.ctdmod.formation.FormationGuard;
import net.ctd.ctdmod.formation.FormationRunner;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.SectionPos;
import net.minecraft.core.registries.Registries;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundSource;
import net.minecraft.tags.TagKey;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.CrossCollisionBlock;
import net.minecraft.world.level.block.RenderShape;
import net.minecraft.world.level.block.SoundType;
import net.minecraft.world.level.block.WallBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;
import net.minecraft.world.level.chunk.LevelChunk;

/** Lets the owner of a Phantom Wall put and remove its blocks. Nothing is taken from them, nor given. */
public final class PhantomPlacing {
    private static final TagKey<Block> REFUSED = TagKey.create(Registries.BLOCK,
            ResourceLocation.fromNamespaceAndPath(CTDMod.MODID, "never_phantom"));
    private static final String MESSAGE = "message.ctdmod.formation.phantom.";
    /** How much farther than usual a player may place a block, as they may have moved since. */
    private static final double REACH_MARGIN = 1;

    private PhantomPlacing() {
    }

    // WHO PLACES

    /** Starts or stops placing blocks. Returns why they cannot, if so. */
    static Optional<Component> toggle(ActiveFormation formation, PhantomWallEffect effect, ServerPlayer owner) {
        PhantomBlocks data = PhantomBlocks.of(formation);
        if (data.placer().isPresent()) {
            data.placedBy(Optional.empty()).saveTo(formation);
            return Optional.empty();
        }
        if (!isNear(formation, effect, owner)) {
            return Optional.of(Component.translatable(MESSAGE + "too_far", effect.placingRange()));
        }
        // Both would answer the same clicks
        FormationGuard.in(owner.level()).stream()
                .filter(other -> PhantomWalls.effectOf(other).isPresent()
                        && PhantomBlocks.of(other).isPlacedBy(owner)).toList()
                .forEach(other -> PhantomBlocks.of(other).placedBy(Optional.empty()).saveTo(other));
        data.placedBy(Optional.of(owner.getUUID())).saveTo(formation);
        return Optional.empty();
    }

    /** Stops the one who placed blocks if they left. */
    static void check(ActiveFormation formation, PhantomWallEffect effect) {
        PhantomBlocks data = PhantomBlocks.of(formation);
        if (data.placer().isEmpty()) {
            return;
        }
        ServerPlayer player = ((ServerLevel) formation.level()).getServer().getPlayerList()
                .getPlayer(data.placer().get());
        if (player == null || !isNear(formation, effect, player)) {
            data.placedBy(Optional.empty()).saveTo(formation);
            if (player != null) {
                FormationRunner.tell(player, Component.translatable(MESSAGE + "stopped"));
            }
        }
    }

    private static boolean isNear(ActiveFormation formation, PhantomWallEffect effect, ServerPlayer player) {
        return player.level() == formation.level()
                && formation.shape().isNear(player.getBoundingBox(), effect.placingRange());
    }

    // WHAT THEY PLACE

    /** Whether a block can be a phantom: it is alone, and holds neither things nor water. */
    public static boolean isAllowed(BlockState state) {
        return state.getRenderShape() == RenderShape.MODEL && !state.hasBlockEntity()
                && state.getFluidState().isEmpty() && !state.hasProperty(BlockStateProperties.DOUBLE_BLOCK_HALF)
                && !state.hasProperty(BlockStateProperties.BED_PART) && !state.is(REFUSED);
    }

    /**
     * Puts a phantom block, or removes it.
     *
     * @param state as the player chose it, or air. It has to be the block they hold
     */
    public static void set(ActiveFormation formation, ServerPlayer player, BlockPos pos, BlockState state) {
        Optional<PhantomWallEffect> effect = PhantomWalls.effectOf(formation);
        if (effect.isEmpty() || formation.level() != player.level() || !formation.canBeUsedBy(player)
                || !PhantomBlocks.of(formation).isPlacedBy(player)
                || !player.canInteractWithBlock(pos, REACH_MARGIN)) {
            return;
        }
        BlockState before = PhantomBlocks.of(formation).blocks().getOrDefault(pos, Blocks.AIR.defaultBlockState());
        if (state.isAir()) {
            if (!before.isAir()) {
                change(formation, pos, state);
                SoundType sound = before.getSoundType(player.level(), pos, player);
                play(player, sound, sound.getBreakSound());
            }
            return;
        }
        Optional<String> refusal = refusalOf(formation, effect.get(), player, pos, state);
        if (refusal.isPresent()) {
            FormationRunner.tell(player,
                    Component.translatable(MESSAGE + refusal.get(), effect.get().mostOf(formation)));
            return;
        }
        change(formation, pos, state);
        SoundType sound = state.getSoundType(player.level(), pos, player);
        play(player, sound, sound.getPlaceSound());
    }

    private static Optional<String> refusalOf(ActiveFormation formation, PhantomWallEffect effect,
            ServerPlayer player, BlockPos pos, BlockState state) {
        if (!isAllowed(state) || !player.isHolding(state.getBlock().asItem())) {
            return Optional.of("refused");
        }
        if (!formation.shape().contains(pos.getCenter()) || !PhantomWalls.hasRoom(player.level().getBlockState(pos))
                || PhantomWalls.at(player.level(), pos).isPresent()
                || PhantomBlocks.of(formation).blocks().containsKey(pos)) {
            return Optional.of("no_room");
        }
        return PhantomBlocks.of(formation).blocks().size() >= effect.mostOf(formation) ? Optional.of("full")
                : Optional.empty();
    }

    /** Changes a block, and the fences next to it that hold on to it. */
    private static void change(ActiveFormation formation, BlockPos pos, BlockState state) {
        PhantomBlocks data = PhantomBlocks.of(formation);
        Map<BlockPos, BlockState> changes = new HashMap<>(Map.of(pos, state));
        for (Direction way : Direction.values()) {
            BlockPos next = pos.relative(way);
            BlockState neighbor = data.blocks().get(next);
            if (neighbor != null && (neighbor.getBlock() instanceof CrossCollisionBlock
                    || neighbor.getBlock() instanceof WallBlock)) {
                changes.put(next, neighbor.updateShape(way.getOpposite(), state, formation.level(), next, pos));
            }
        }
        data.with(changes).saveTo(formation);
    }

    /** Only the one who places blocks hears it: others must not know. */
    private static void play(ServerPlayer player, SoundType type, SoundEvent sound) {
        player.playNotifySound(sound, SoundSource.BLOCKS, (type.getVolume() + 1) / 2, type.getPitch() * 0.8f);
    }

    /** Removes all the blocks, if it is asked twice. */
    static void clear(ActiveFormation formation) {
        PhantomBlocks data = PhantomBlocks.of(formation);
        if (data.clearing()) {
            data.without(List.copyOf(data.blocks().keySet())).clearing(false).saveTo(formation);
        } else {
            data.clearing(true).saveTo(formation);
        }
    }

    /** Forgets the blocks whose place was taken by something real. */
    static void forgetCovered(ActiveFormation formation) {
        PhantomBlocks data = PhantomBlocks.of(formation);
        List<BlockPos> covered = new ArrayList<>();
        // The blocks of a wall are mostly in the same chunk, which is then only looked for once
        LevelChunk chunk = null;
        for (BlockPos pos : data.blocks().keySet()) {
            int x = SectionPos.blockToSectionCoord(pos.getX());
            int z = SectionPos.blockToSectionCoord(pos.getZ());
            if (chunk == null || chunk.getPos().x != x || chunk.getPos().z != z) {
                chunk = formation.level().getChunkSource().getChunkNow(x, z);
            }
            if (chunk != null && !PhantomWalls.hasRoom(chunk.getBlockState(pos))) {
                covered.add(pos);
            }
        }
        if (!covered.isEmpty()) {
            data.without(covered).saveTo(formation);
        }
    }
}
