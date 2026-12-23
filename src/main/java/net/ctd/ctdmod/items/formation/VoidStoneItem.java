package net.ctd.ctdmod.items.formation;

import java.util.List;

import net.ctd.ctdmod.core.definition.CTDDataComponents;
import net.ctd.ctdmod.formation.FormationCenter;
import net.ctd.ctdmod.formation.FormationRunner;
import net.ctd.ctdmod.formation.teleportation.TeleportationInsight;
import net.ctd.ctdmod.formation.teleportation.VoidMark;
import net.ctd.ctdmod.items.CTDBaseItem;
import net.minecraft.ChatFormatting;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.item.context.UseOnContext;

/**
 * Links two Teleportation formations. The first one is engraved on the stone, as the {@code ctdmod:void_mark}
 * component. {@code SpatialLinker} does the work when the stone is used on a centre.
 */
public class VoidStoneItem extends CTDBaseItem {
    public VoidStoneItem(Properties properties) {
        super(properties);
    }

    /** Only called on a centre that did not use the stone: it is off, or runs another kind of formation. */
    @Override
    public InteractionResult useOn(UseOnContext context) {
        if (FormationCenter.runnerAt(context.getLevel(), context.getClickedPos()).isEmpty()) {
            return InteractionResult.PASS;
        }
        if (context.getPlayer() instanceof ServerPlayer player) {
            FormationRunner.tell(player, Component.translatable("message.ctdmod.teleportation.not_running"));
        }
        return InteractionResult.sidedSuccess(context.getLevel().isClientSide());
    }

    @Override
    public boolean isFoil(ItemStack stack) {
        return stack.has(CTDDataComponents.VOID_MARK.get()) || super.isFoil(stack);
    }

    @Override
    public void appendHoverText(ItemStack stack, TooltipContext context, List<Component> lines, TooltipFlag flag) {
        VoidMark mark = stack.get(CTDDataComponents.VOID_MARK.get());
        lines.add((mark == null ? Component.translatable(getDescriptionId() + ".blank")
                : Component.translatable(getDescriptionId() + ".engraved",
                        TeleportationInsight.placeName(mark.center()))).withStyle(ChatFormatting.GRAY));
        super.appendHoverText(stack, context, lines, flag);
    }
}
