package net.ctd.ctdmod.items.formation;

import java.util.List;
import java.util.Optional;

import net.ctd.ctdmod.core.definition.CTDDataComponents;
import net.ctd.ctdmod.formation.FormationCenter;
import net.ctd.ctdmod.formation.FormationRunner;
import net.ctd.ctdmod.formation.GuestPass;
import net.ctd.ctdmod.items.CTDBaseItem;
import net.minecraft.ChatFormatting;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.item.context.UseOnContext;

/**
 * Makes who carries it a friend of the formations of a player. The owner of a formation engraves it on the centre,
 * as the {@code ctdmod:guest_pass} component.
 */
public class GuestJadeItem extends CTDBaseItem {
    public GuestJadeItem(Properties properties) {
        super(properties);
    }

    @Override
    public InteractionResult useOn(UseOnContext context) {
        Optional<FormationRunner> center = FormationCenter.runnerAt(context.getLevel(), context.getClickedPos());
        if (center.isEmpty()) {
            return InteractionResult.PASS;
        }
        if (context.getPlayer() instanceof ServerPlayer player) {
            engrave(context.getItemInHand(), center.get(), player);
        }
        return InteractionResult.sidedSuccess(context.getLevel().isClientSide());
    }

    private static void engrave(ItemStack jade, FormationRunner center, ServerPlayer player) {
        if (jade.has(CTDDataComponents.GUEST_PASS.get())) {
            FormationRunner.tell(player, Component.translatable("message.ctdmod.guest_jade.already_engraved"));
        } else if (center.checkOwner(player)) {
            jade.set(CTDDataComponents.GUEST_PASS.get(),
                    new GuestPass(player.getUUID(), player.getGameProfile().getName()));
            player.level().playSound(null, player.blockPosition(), SoundEvents.AMETHYST_BLOCK_CHIME,
                    SoundSource.PLAYERS, 1f, 1f);
            FormationRunner.tell(player, Component.translatable("message.ctdmod.guest_jade.engraved"));
        }
    }

    @Override
    public boolean isFoil(ItemStack stack) {
        return stack.has(CTDDataComponents.GUEST_PASS.get()) || super.isFoil(stack);
    }

    @Override
    public void appendHoverText(ItemStack stack, TooltipContext context, List<Component> lines, TooltipFlag flag) {
        GuestPass pass = stack.get(CTDDataComponents.GUEST_PASS.get());
        lines.add((pass == null ? Component.translatable(getDescriptionId() + ".blank")
                : Component.translatable(getDescriptionId() + ".engraved", pass.ownerName()))
                .withStyle(ChatFormatting.GRAY));
        super.appendHoverText(stack, context, lines, flag);
    }
}
