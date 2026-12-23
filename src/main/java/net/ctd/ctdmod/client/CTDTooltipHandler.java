package net.ctd.ctdmod.client;

import net.ctd.ctdmod.CTDMod;
import net.ctd.ctdmod.items.GradedItemStack;
import net.ctd.ctdmod.items.ItemGrade;
import net.minecraft.ChatFormatting;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.network.chat.Component;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.event.entity.player.ItemTooltipEvent;

@EventBusSubscriber(modid = CTDMod.MODID, value = Dist.CLIENT)
public class CTDTooltipHandler {

    @SubscribeEvent
    public static void onItemTooltip(ItemTooltipEvent event) {
        int grade = GradedItemStack.getGradeFromStack(event.getItemStack());
        if (grade <= 0) {
            return;
        }

        if (Screen.hasShiftDown()) {
            event.getToolTip().add(Component.translatable("tooltip.ctdmod.grade",
                    ItemGrade.fromLevel(grade).displayName()).withStyle(ChatFormatting.GRAY));
        } else {
            event.getToolTip().add(Component.translatable("tooltip.ctdmod.grade.hint")
                    .withStyle(ChatFormatting.DARK_GRAY));
        }
    }
}
