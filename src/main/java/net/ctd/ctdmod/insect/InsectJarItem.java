package net.ctd.ctdmod.insect;

import java.util.List;
import net.ctd.ctdmod.core.definition.CTDDataComponents;
import net.ctd.ctdmod.herb.HerbStage;
import net.minecraft.ChatFormatting;
import net.minecraft.network.chat.Component;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.BlockItem;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.level.block.Block;
import net.neoforged.neoforge.items.ItemHandlerHelper;

/** Insect Jar: empty, it catches an insect; it keeps it when it is broken and placed again. */
public class InsectJarItem extends BlockItem {
    private static final String KEY = "tooltip.ctdmod.insect_jar.";

    public InsectJarItem(Block block, Properties properties) {
        super(block, properties.stacksTo(16));
    }

    @Override
    public InteractionResult interactLivingEntity(ItemStack stack, Player player, LivingEntity target, InteractionHand hand) {
        if (!(target instanceof VenomousInsect insect) || !insect.isAlive() || stack.has(CTDDataComponents.JARRED_INSECT.get())) {
            return InteractionResult.PASS;
        }
        if (!player.level().isClientSide()) {
            JarredInsect caught = JarredInsect.caught(insect.kind(), insect.stage());
            insect.discard();
            ItemStack held = player.getItemInHand(hand);
            if (held.getCount() == 1 && !player.hasInfiniteMaterials()) {
                // The game clears the hand once its stack is used up, even if something else is there by then
                held.set(CTDDataComponents.JARRED_INSECT.get(), caught);
            } else {
                held.consume(1, player);
                ItemStack full = new ItemStack(this);
                full.set(CTDDataComponents.JARRED_INSECT.get(), caught);
                ItemHandlerHelper.giveItemToPlayer(player, full);
            }
            player.level().playSound(null, target.blockPosition(), SoundEvents.BOTTLE_FILL, SoundSource.PLAYERS, 0.8f, 0.8f);
        }
        return InteractionResult.sidedSuccess(player.level().isClientSide());
    }

    @Override
    public void appendHoverText(ItemStack stack, TooltipContext context, List<Component> lines, TooltipFlag flag) {
        JarredInsect insect = stack.get(CTDDataComponents.JARRED_INSECT.get());
        if (insect == null) {
            lines.add(Component.translatable(KEY + "empty").withStyle(ChatFormatting.GRAY));
            return;
        }
        lines.add(insect.kind().displayName().copy().withColor(insect.kind().color()));
        lines.add(insect.stage().displayName().copy().withStyle(insect.stage() == HerbStage.ANCESTRAL ? ChatFormatting.GOLD : ChatFormatting.GREEN));
    }
}
