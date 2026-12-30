package net.ctd.ctdmod.formation;

import java.util.Optional;
import java.util.function.Function;

import javax.annotation.Nullable;

import net.ctd.ctdmod.block.formation.FormationRuneBlock;
import net.ctd.ctdmod.blockentity.formation.AnimatedRune;
import net.ctd.ctdmod.blockentity.formation.ElementalRuneEntity;
import net.ctd.ctdmod.blockentity.formation.FormationCenterRuneEntity;
import net.ctd.ctdmod.core.definition.CTDBlocks;
import net.ctd.ctdmod.core.definition.CTDRegistries;
import net.ctd.ctdmod.formation.rune.FormationRune;
import net.ctd.ctdmod.items.formation.FormationPlanItem;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceKey;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.context.BlockPlaceContext;
import net.minecraft.world.item.context.UseOnContext;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;

/** Draws the runes of a formation on the ground, whatever they are drawn with. */
public final class RuneDrawing {
    private RuneDrawing() {
    }

    /** Fills in the block entity of a rune just placed. */
    private interface Finish {
        void accept(@Nullable BlockEntity rune, ServerPlayer player);
    }

    /**
     * Draws the rune the player asks for, or tells them why it cannot be. A refusal costs nothing.
     *
     * @param plan the plan to draw a central rune, or an empty stack to draw a corner
     */
    public static InteractionResult draw(UseOnContext context, ItemStack plan, RuneCost cost) {
        if (plan.isEmpty()) {
            return draw(context, CTDBlocks.FORMATION_RUNE.get(), (rune, player) -> {}, cost);
        }
        ResourceKey<Formation> formation = FormationPlanItem.formationOf(plan);
        if (!isKnown(context.getLevel(), formation)) {
            return answer(context, player -> Optional.of(
                    Component.translatable("message.ctdmod.formation.unknown_plan")));
        }
        if (context.getPlayer() != null && !FormationKnowledge.canUse(context.getPlayer(), formation)) {
            return answer(context, player -> Optional.of(Component.translatable(FormationKnowledge.UNKNOWN)));
        }
        return draw(context, CTDBlocks.FORMATION_CENTER_RUNE.get(),
                (rune, player) -> ((FormationCenterRuneEntity) rune).setDrawn(formation, player), cost);
    }

    /** Draws a rune that can be added to a formation, in the same way. */
    public static InteractionResult drawElement(UseOnContext context, ResourceKey<FormationRune> element,
            RuneCost cost) {
        return draw(context, CTDBlocks.ELEMENTAL_RUNE.get(),
                (rune, player) -> ((ElementalRuneEntity) rune).setRune(element), cost);
    }

    private static InteractionResult draw(UseOnContext context, FormationRuneBlock rune, Finish finish,
            RuneCost cost) {
        return answer(context, player -> tryDraw(new BlockPlaceContext(context), player, rune, finish, cost));
    }

    /** Tries something on the server, and tells the player the problem if there is one. */
    private static InteractionResult answer(UseOnContext context, Function<ServerPlayer, Optional<Component>> attempt) {
        if (context.getLevel().isClientSide()) {
            return InteractionResult.SUCCESS;
        }
        if (!(context.getPlayer() instanceof ServerPlayer player)) {
            return InteractionResult.PASS;
        }
        Optional<Component> problem = attempt.apply(player);
        problem.ifPresent(message -> FormationRunner.tell(player, message));
        return problem.isPresent() ? InteractionResult.FAIL : InteractionResult.CONSUME;
    }

    private static Optional<Component> tryDraw(BlockPlaceContext place, ServerPlayer player, FormationRuneBlock block,
            Finish finish, RuneCost cost) {
        Level level = place.getLevel();
        Optional<Component> problem = cost.problem(player);
        if (problem.isPresent()) {
            return problem;
        }
        BlockPos pos = place.getClickedPos();
        BlockState rune = block.defaultBlockState();
        if (place.getClickedFace() != Direction.UP || !place.canPlace() || !rune.canSurvive(level, pos)
                || !level.getFluidState(pos).isEmpty()
                || !player.mayUseItemAt(pos, place.getClickedFace(), place.getItemInHand())
                || !level.setBlockAndUpdate(pos, rune)) {
            return Optional.of(Component.translatable("message.ctdmod.formation.rune_no_floor"));
        }
        finish.accept(level.getBlockEntity(pos), player);
        cost.pay(player);
        showDrawn(level, pos);
        return Optional.empty();
    }

    /** Plays the animation and the sound of a rune that was just drawn. */
    public static void showDrawn(Level level, BlockPos pos) {
        level.blockEvent(pos, level.getBlockState(pos).getBlock(), AnimatedRune.EVENT_DRAWN, 0);
        level.playSound(null, pos, SoundEvents.BRUSH_GENERIC, SoundSource.BLOCKS, 1f, 1f);
    }

    private static boolean isKnown(Level level, @Nullable ResourceKey<Formation> formation) {
        return formation != null
                && level.registryAccess().registryOrThrow(CTDRegistries.FORMATION).containsKey(formation);
    }
}
