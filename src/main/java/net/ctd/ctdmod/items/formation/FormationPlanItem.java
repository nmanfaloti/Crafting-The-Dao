package net.ctd.ctdmod.items.formation;

import javax.annotation.Nullable;

import net.ctd.ctdmod.core.definition.CTDDataComponents;
import net.ctd.ctdmod.core.definition.CTDItems;
import net.ctd.ctdmod.formation.Formation;
import net.ctd.ctdmod.formation.QiRuneCost;
import net.ctd.ctdmod.formation.RuneDrawing;
import net.ctd.ctdmod.items.CTDBaseItem;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceKey;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.context.UseOnContext;

/**
 * Tells a formation core or a rune which formation to run. The formation is named by the {@code ctdmod:formation}
 * component.
 */
public class FormationPlanItem extends CTDBaseItem {
    public FormationPlanItem(Properties properties) {
        super(properties);
    }

    public static ItemStack planOf(ResourceKey<Formation> formation) {
        ItemStack stack = CTDItems.FORMATION_PLAN.stack();
        stack.set(CTDDataComponents.FORMATION.get(), formation);
        return stack;
    }

    /** The formation of a plan, or {@code null} for a blank plan or another item. */
    @Nullable
    public static ResourceKey<Formation> formationOf(ItemStack stack) {
        return stack.get(CTDDataComponents.FORMATION.get());
    }

    public static boolean isPlan(ItemStack stack) {
        return stack.getItem() instanceof FormationPlanItem;
    }

    /** Draws the central rune with the player's Qi, or a corner while sneaking. */
    @Override
    public InteractionResult useOn(UseOnContext context) {
        Player player = context.getPlayer();
        if (player == null || context.getHand() != InteractionHand.MAIN_HAND) {
            return InteractionResult.PASS;
        }
        return RuneDrawing.draw(context, player.isSecondaryUseActive() ? ItemStack.EMPTY : context.getItemInHand(),
                QiRuneCost.INSTANCE);
    }

    @Override
    public Component getName(ItemStack stack) {
        ResourceKey<Formation> formation = formationOf(stack);
        return formation == null ? super.getName(stack)
                : Component.translatable(getDescriptionId() + ".of", Formation.displayName(formation));
    }
}
