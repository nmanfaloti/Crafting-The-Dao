package net.ctd.ctdmod.items.formation;

import java.util.Optional;

import net.ctd.ctdmod.core.definition.CTDRegistries;
import net.ctd.ctdmod.formation.FormationLevel;
import net.ctd.ctdmod.formation.FormationProgress;
import net.ctd.ctdmod.formation.RuneCost;
import net.ctd.ctdmod.formation.RuneDrawing;
import net.ctd.ctdmod.formation.rune.FormationRune;
import net.ctd.ctdmod.items.CTDBaseItem;
import net.minecraft.core.Holder;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.context.UseOnContext;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.state.BlockBehaviour.Properties;

/**
 * Draws runes, wearing out. With a plan in the other hand it draws the central rune, with the
 * ingredient of a {@link FormationRune} it draws this one, otherwise a corner.
 */
public class RuneBrushItem extends CTDBaseItem {
    public RuneBrushItem(Properties properties) {
        super(properties);
    }

    @Override
    public InteractionResult useOn(UseOnContext context) {
        if (context.getPlayer() == null) {
            return InteractionResult.PASS;
        }
        InteractionHand hand = context.getHand();
        ItemStack other = context.getPlayer().getItemInHand(
                hand == InteractionHand.MAIN_HAND ? InteractionHand.OFF_HAND : InteractionHand.MAIN_HAND);
        RuneCost wear = new Wear(context.getItemInHand(), hand);
        if (FormationPlanItem.isPlan(other)) {
            return RuneDrawing.draw(context, other, wear);
        }
        return runeFrom(other, context.getLevel())
                .map(rune -> RuneDrawing.drawElement(context, rune.key(),
                        new WithIngredient(wear, other, rune.value().count(), rune.value().minLevel())))
                .orElseGet(() -> RuneDrawing.draw(context, ItemStack.EMPTY, wear));
    }

    /** The rune drawn with this ingredient, if any. */
    private static Optional<Holder.Reference<FormationRune>> runeFrom(ItemStack ingredient, Level level) {
        return level.registryAccess().registryOrThrow(CTDRegistries.FORMATION_RUNE).holders()
                .filter(rune -> ingredient.is(rune.value().ingredient())).findFirst();
    }

    /** A cost, some of an ingredient, and enough mastery of formations. */
    private record WithIngredient(RuneCost cost, ItemStack ingredient, int count, FormationLevel minLevel)
            implements RuneCost {
        @Override
        public Optional<Component> problem(ServerPlayer player) {
            if (FormationProgress.levelOf(player).compareTo(minLevel) < 0) {
                return Optional.of(Component.translatable("message.ctdmod.formation.rune_level",
                        minLevel.displayName()));
            }
            if (!player.hasInfiniteMaterials() && ingredient.getCount() < count) {
                return Optional.of(Component.translatable("message.ctdmod.formation.rune_ingredients", count,
                        ingredient.getHoverName()));
            }
            return cost.problem(player);
        }

        @Override
        public void pay(ServerPlayer player) {
            cost.pay(player);
            ingredient.consume(count, player);
        }
    }

    /** One use of the brush for each rune. */
    private record Wear(ItemStack brush, InteractionHand hand) implements RuneCost {
        @Override
        public Optional<Component> problem(ServerPlayer player) {
            return Optional.empty();
        }

        @Override
        public void pay(ServerPlayer player) {
            brush.hurtAndBreak(1, player, LivingEntity.getSlotForHand(hand));
        }
    }
}
