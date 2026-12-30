package net.ctd.ctdmod.items.formation;

import java.util.List;
import java.util.Optional;

import net.ctd.ctdmod.core.definition.CTDDataComponents;
import net.ctd.ctdmod.core.definition.CTDItems;
import net.ctd.ctdmod.core.definition.CTDRegistries;
import net.ctd.ctdmod.formation.Formation;
import net.ctd.ctdmod.formation.FormationKnowledge;
import net.ctd.ctdmod.items.ItemGrade;
import net.ctd.ctdmod.items.OrnateItem;
import net.minecraft.ChatFormatting;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceKey;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResultHolder;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.item.UseAnim;
import net.minecraft.world.level.Level;

/**
 * Read to its end, it teaches the formation of its {@code ctdmod:formation} component and falls to dust.
 */
public class FormationManuscriptItem extends OrnateItem {
    private static final int READING_TICKS = 60;
    /** Ticks between two pages. */
    private static final int PAGE_TICKS = 14;
    private static final int PARTICLES = 40;

    public FormationManuscriptItem(Properties properties) {
        super(properties.stacksTo(1), ItemGrade.EARTHLY);
    }

    public static ItemStack of(ResourceKey<Formation> formation) {
        ItemStack manuscript = CTDItems.FORMATION_MANUSCRIPT.stack(1);
        manuscript.set(CTDDataComponents.FORMATION.get(), formation);
        return manuscript;
    }

    /** Why someone cannot learn from it, or empty when they can. */
    public static Optional<Component> refusal(Player reader, ItemStack stack) {
        ResourceKey<Formation> formation = FormationPlanItem.formationOf(stack);
        if (formation == null
                || !reader.registryAccess().registryOrThrow(CTDRegistries.FORMATION).containsKey(formation)) {
            return Optional.of(Component.translatable("message.ctdmod.formation.manuscript.faded"));
        }
        if (FormationKnowledge.knows(reader, formation)) {
            return Optional.of(Component.translatable("message.ctdmod.formation.manuscript.known",
                    Formation.displayName(formation)));
        }
        return Optional.empty();
    }

    @Override
    public InteractionResultHolder<ItemStack> use(Level level, Player player, InteractionHand hand) {
        ItemStack stack = player.getItemInHand(hand);
        Optional<Component> refusal = refusal(player, stack);
        if (refusal.isPresent()) {
            if (!level.isClientSide()) {
                player.displayClientMessage(refusal.get(), true);
            }
            return InteractionResultHolder.fail(stack);
        }
        player.startUsingItem(hand);
        return InteractionResultHolder.consume(stack);
    }

    @Override
    public void onUseTick(Level level, LivingEntity reader, ItemStack stack, int left) {
        if (!level.isClientSide() && left % PAGE_TICKS == 0 && left > 0) {
            level.playSound(null, reader.blockPosition(), SoundEvents.BOOK_PAGE_TURN, SoundSource.PLAYERS, 0.8f, 1);
        }
    }

    @Override
    public ItemStack finishUsingItem(ItemStack stack, Level level, LivingEntity entity) {
        if (entity instanceof ServerPlayer reader && refusal(reader, stack).isEmpty()) {
            FormationKnowledge.learn(reader, FormationPlanItem.formationOf(stack));
            stack.consume(1, reader);
            reader.serverLevel().sendParticles(ParticleTypes.ENCHANT, reader.getX(), reader.getEyeY(), reader.getZ(),
                    PARTICLES, 0.5, 0.5, 0.5, 0.5);
        }
        return stack;
    }

    @Override
    public int getUseDuration(ItemStack stack, LivingEntity reader) {
        return READING_TICKS;
    }

    /** Held up before the eyes. */
    @Override
    public UseAnim getUseAnimation(ItemStack stack) {
        return UseAnim.BLOCK;
    }

    @Override
    public Component getName(ItemStack stack) {
        ResourceKey<Formation> formation = FormationPlanItem.formationOf(stack);
        return formation == null ? super.getName(stack)
                : Component.translatable(getDescriptionId() + ".of", Formation.displayName(formation));
    }

    @Override
    public void appendHoverText(ItemStack stack, TooltipContext context, List<Component> tooltip, TooltipFlag flag) {
        ResourceKey<Formation> key = FormationPlanItem.formationOf(stack);
        if (key == null || context.registries() == null) {
            return;
        }
        context.registries().lookup(CTDRegistries.FORMATION).flatMap(formations -> formations.get(key))
                .ifPresent(formation -> tooltip.add(Component.translatable("guide.ctdmod.min_level",
                        formation.value().minLevel().displayName()).withStyle(ChatFormatting.GRAY)));
        tooltip.add(Component.translatable("tooltip.ctdmod.formation_manuscript.hint")
                .withStyle(ChatFormatting.DARK_GRAY));
    }
}
