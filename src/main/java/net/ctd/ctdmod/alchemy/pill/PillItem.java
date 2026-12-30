package net.ctd.ctdmod.alchemy.pill;

import java.util.List;

import net.ctd.ctdmod.core.definition.CTDDataComponents;
import net.ctd.ctdmod.items.AuraSource;
import net.ctd.ctdmod.toxicity.Toxicity;
import net.minecraft.ChatFormatting;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResultHolder;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.item.UseAnim;
import net.minecraft.world.level.Level;

/** A pill: swallowed like food, it does what its {@link Pill} definition says. */
public class PillItem extends Item implements AuraSource {
    /** Pills of the same kind and grade stack up to this. */
    public static final int STACK = 16;
    private static final int SWALLOW_TICKS = 16;

    public PillItem(Properties properties) {
        super(properties.stacksTo(STACK));
    }

    @Override
    public InteractionResultHolder<ItemStack> use(Level level, Player player, InteractionHand hand) {
        player.startUsingItem(hand);
        return InteractionResultHolder.consume(player.getItemInHand(hand));
    }

    @Override
    public int auraLevel(ItemStack stack) {
        return PillConsumption.gradeOf(stack).level();
    }

    @Override
    public UseAnim getUseAnimation(ItemStack stack) {
        return UseAnim.EAT;
    }

    @Override
    public int getUseDuration(ItemStack stack, LivingEntity entity) {
        return SWALLOW_TICKS;
    }

    @Override
    public ItemStack finishUsingItem(ItemStack stack, Level level, LivingEntity entity) {
        if (entity instanceof ServerPlayer player && PillConsumption.swallow(player, stack)) {
            stack.consume(1, player);
        }
        return stack;
    }

    @Override
    public void appendHoverText(ItemStack stack, TooltipContext context, List<Component> tooltip, TooltipFlag flag) {
        if (context.registries() == null) {
            return;
        }
        Pill.of(context.registries(), this).ifPresent(pill -> describe(pill, stack, tooltip));
    }

    /** What the pill does at its grade (for a player without toxicity), its toxicity and its realms. */
    public static void describe(Pill pill, ItemStack stack, List<Component> tooltip) {
        float potency = PillConsumption.potency(stack, Toxicity.NONE);
        for (PillEffect effect : pill.effects()) {
            tooltip.add(effect.describe(potency).copy().withStyle(ChatFormatting.BLUE));
        }
        if (stack.has(CTDDataComponents.SOILED.get())) {
            tooltip.add(Component.translatable("tooltip.ctdmod.pill.soiled").withStyle(ChatFormatting.RED));
        }
        float toxicity = PillConsumption.toxicity(pill, stack);
        if (toxicity > 0) {
            tooltip.add(Component.translatable("tooltip.ctdmod.pill.toxicity", Math.round(toxicity))
                    .withStyle(ChatFormatting.DARK_GREEN));
        }
        pill.realms().ifPresent(range -> tooltip.add(
                Component.translatable("tooltip.ctdmod.pill.realms", range.min(), range.max())
                        .withStyle(ChatFormatting.GRAY)));
    }
}
