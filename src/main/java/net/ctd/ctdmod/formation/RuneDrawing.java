package net.ctd.ctdmod.formation;

import java.util.Optional;

import javax.annotation.Nullable;

import net.ctd.ctdmod.blockentity.formation.AnimatedRune;
import net.ctd.ctdmod.blockentity.formation.FormationCenterRuneEntity;
import net.ctd.ctdmod.core.definition.CTDBlocks;
import net.ctd.ctdmod.core.definition.CTDRegistries;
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
import net.minecraft.world.level.block.state.BlockState;

/** Draws the runes of a formation on the ground, whatever they are drawn with. */
public final class RuneDrawing {
    private RuneDrawing() {
    }

    /**
     * Draws the rune the player asks for, or tells them why it cannot be. A refusal costs nothing.
     *
     * @param plan the plan to draw a central rune, or an empty stack to draw a corner
     */
    public static InteractionResult draw(UseOnContext context, ItemStack plan, RuneCost cost) {
        if (context.getLevel().isClientSide()) {
            return InteractionResult.SUCCESS;
        }
        if (!(context.getPlayer() instanceof ServerPlayer player)) {
            return InteractionResult.PASS;
        }
        Optional<Component> problem = tryDraw(new BlockPlaceContext(context), player, plan, cost);
        problem.ifPresent(message -> FormationRunner.tell(player, message));
        return problem.isPresent() ? InteractionResult.FAIL : InteractionResult.CONSUME;
    }

    private static Optional<Component> tryDraw(BlockPlaceContext place, ServerPlayer player, ItemStack plan,
            RuneCost cost) {
        Level level = place.getLevel();
        ResourceKey<Formation> formation = FormationPlanItem.formationOf(plan);
        if (!plan.isEmpty() && !isKnown(level, formation)) {
            return Optional.of(Component.translatable("message.ctdmod.formation.unknown_plan"));
        }
        Optional<Component> problem = cost.problem(player);
        if (problem.isPresent()) {
            return problem;
        }
        BlockPos pos = place.getClickedPos();
        BlockState rune = (plan.isEmpty() ? CTDBlocks.FORMATION_RUNE : CTDBlocks.FORMATION_CENTER_RUNE).get()
                .defaultBlockState();
        if (place.getClickedFace() != Direction.UP || !place.canPlace() || !rune.canSurvive(level, pos)
                || !level.getFluidState(pos).isEmpty()
                || !player.mayUseItemAt(pos, place.getClickedFace(), place.getItemInHand())
                || !level.setBlockAndUpdate(pos, rune)) {
            return Optional.of(Component.translatable("message.ctdmod.formation.rune_no_floor"));
        }
        if (level.getBlockEntity(pos) instanceof FormationCenterRuneEntity center) {
            center.setDrawn(formation, player);
        }
        cost.pay(player);
        level.blockEvent(pos, rune.getBlock(), AnimatedRune.EVENT_DRAWN, 0);
        level.playSound(null, pos, SoundEvents.BRUSH_GENERIC, SoundSource.BLOCKS, 1f, 1f);
        return Optional.empty();
    }

    private static boolean isKnown(Level level, @Nullable ResourceKey<Formation> formation) {
        return formation != null
                && level.registryAccess().registryOrThrow(CTDRegistries.FORMATION).containsKey(formation);
    }
}
