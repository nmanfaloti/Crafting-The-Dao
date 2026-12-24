package net.ctd.ctdmod.alchemy.manual;

import java.util.List;

import net.ctd.ctdmod.alchemy.alchemist.Alchemist;
import net.ctd.ctdmod.alchemy.alchemist.Alchemists;
import net.ctd.ctdmod.core.definition.CTDDataComponents;
import net.ctd.ctdmod.items.ItemGrade;
import net.ctd.ctdmod.items.OrnateItem;
import net.minecraft.ChatFormatting;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResultHolder;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.level.Level;

/** The manual of one alchemy recipe (see {@link RecipeManual}): reading it teaches the recipe and uses it up. */
public class RecipeScrollItem extends OrnateItem {
    private static final int PARTICLES = 30;

    public RecipeScrollItem(Properties properties) {
        super(properties.stacksTo(1), ItemGrade.EARTHLY);
    }

    @Override
    public InteractionResultHolder<ItemStack> use(Level level, Player player, InteractionHand hand) {
        ItemStack stack = player.getItemInHand(hand);
        RecipeManual manual = stack.get(CTDDataComponents.RECIPE_MANUAL.get());
        if (manual == null) {
            return InteractionResultHolder.pass(stack);
        }
        if (player instanceof ServerPlayer reader) {
            read(reader, stack, manual);
        }
        return InteractionResultHolder.sidedSuccess(stack, level.isClientSide());
    }

    private static void read(ServerPlayer reader, ItemStack stack, RecipeManual manual) {
        Component pill = manual.pill().value().getDescription();
        if (reader.serverLevel().getRecipeManager().byKey(manual.recipe()).isEmpty()) {
            reader.displayClientMessage(Component.translatable("message.ctdmod.recipe_scroll.faded"), true);
        } else if (!Alchemists.learn(reader, manual.recipe())) {
            reader.displayClientMessage(Component.translatable("message.ctdmod.recipe_scroll.known", pill), true);
        } else {
            stack.consume(1, reader);
            reader.displayClientMessage(Component.translatable("alchemy.ctdmod.recipe_learned", pill), true);
            reader.serverLevel().sendParticles(ParticleTypes.ENCHANT, reader.getX(), reader.getEyeY(), reader.getZ(),
                    PARTICLES, 0.5, 0.5, 0.5, 0.5);
            reader.level().playSound(null, reader.blockPosition(), SoundEvents.BOOK_PAGE_TURN, SoundSource.PLAYERS, 1, 0.8f);
            reader.level().playSound(null, reader.blockPosition(), SoundEvents.ENCHANTMENT_TABLE_USE, SoundSource.PLAYERS, 0.6f, 1.4f);
        }
    }

    @Override
    public Component getName(ItemStack stack) {
        RecipeManual manual = stack.get(CTDDataComponents.RECIPE_MANUAL.get());
        return manual == null ? super.getName(stack)
                : Component.translatable("item.ctdmod.recipe_scroll.of", manual.pill().value().getDescription());
    }

    @Override
    public void appendHoverText(ItemStack stack, TooltipContext context, List<Component> tooltip, TooltipFlag flag) {
        RecipeManual manual = stack.get(CTDDataComponents.RECIPE_MANUAL.get());
        if (manual == null) {
            tooltip.add(Component.translatable("tooltip.ctdmod.recipe_scroll.blank").withStyle(ChatFormatting.GRAY));
            return;
        }
        tooltip.add(Component.translatable("tooltip.ctdmod.recipe_scroll.rank", manual.rank(),
                Alchemist.levelForRank(manual.rank())).withStyle(ChatFormatting.GRAY));
        tooltip.add(Component.translatable("tooltip.ctdmod.recipe_scroll.hint").withStyle(ChatFormatting.DARK_GRAY));
    }
}
