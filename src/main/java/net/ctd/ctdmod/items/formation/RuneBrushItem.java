package net.ctd.ctdmod.items.formation;

import java.util.Optional;

import net.ctd.ctdmod.formation.RuneCost;
import net.ctd.ctdmod.formation.RuneDrawing;
import net.ctd.ctdmod.items.CTDBaseItem;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.context.UseOnContext;

/** Draws runes, wearing out. With a plan in the other hand it draws the central rune, otherwise a corner. */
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
        ItemStack plan = FormationPlanItem.isPlan(other) ? other : ItemStack.EMPTY;
        return RuneDrawing.draw(context, plan, new Wear(context.getItemInHand(), hand));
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
