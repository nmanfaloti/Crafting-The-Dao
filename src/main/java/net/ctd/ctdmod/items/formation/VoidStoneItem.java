package net.ctd.ctdmod.items.formation;

import java.util.List;

import net.ctd.ctdmod.core.definition.CTDDataComponents;
import net.ctd.ctdmod.formation.FormationCenter;
import net.ctd.ctdmod.formation.FormationRunner;
import net.ctd.ctdmod.formation.teleportation.SpatialLinker;
import net.ctd.ctdmod.formation.teleportation.TeleportationInsight;
import net.ctd.ctdmod.formation.teleportation.VoidMark;
import net.ctd.ctdmod.items.AuraSource;
import net.ctd.ctdmod.items.CTDBaseItem;
import net.ctd.ctdmod.items.ItemGrade;
import net.minecraft.ChatFormatting;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.item.context.UseOnContext;

/**
 * Links two formations. The first one is engraved on the stone, as the {@code ctdmod:void_mark} component. The effect
 * of the second one does the rest: a Teleportation or a Great Protection.
 */
public class VoidStoneItem extends CTDBaseItem implements AuraSource {
    public VoidStoneItem(Properties properties) {
        super(properties);
    }

    /** Only called on a centre that did not use the stone: any formation with a plan can be engraved on it. */
    @Override
    public InteractionResult useOn(UseOnContext context) {
        FormationRunner runner = FormationCenter.runnerAt(context.getLevel(), context.getClickedPos()).orElse(null);
        if (runner == null) {
            return InteractionResult.PASS;
        }
        if (context.getPlayer() instanceof ServerPlayer player) {
            if (runner.effect() == null) {
                FormationRunner.tell(player, Component.translatable("message.ctdmod.formation.no_plan"));
            } else if (runner.checkOwner(player)) {
                SpatialLinker.engrave(runner, player, context.getItemInHand());
            }
        }
        return InteractionResult.sidedSuccess(context.getLevel().isClientSide());
    }

    /** It shines more once engraved. */
    @Override
    public int auraLevel(ItemStack stack) {
        return (stack.has(CTDDataComponents.VOID_MARK.get()) ? ItemGrade.HEAVENLY : ItemGrade.MORTAL).level();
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
