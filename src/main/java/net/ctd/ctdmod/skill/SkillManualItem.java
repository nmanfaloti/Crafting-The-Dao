package net.ctd.ctdmod.skill;

import java.util.List;
import java.util.Optional;

import org.jetbrains.annotations.Nullable;

import net.ctd.ctdmod.core.definition.CTDDataComponents;
import net.ctd.ctdmod.core.definition.CTDItems;
import net.ctd.ctdmod.core.definition.CTDRegistries;
import net.ctd.ctdmod.data.CTDAttachments;
import net.ctd.ctdmod.data.CultivationTier;
import net.ctd.ctdmod.items.ItemGrade;
import net.ctd.ctdmod.items.OrnateItem;
import net.minecraft.ChatFormatting;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceKey;
import net.minecraft.resources.ResourceLocation;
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

/** The manual of a {@link Skill}: read to its end, it teaches the skill and falls to dust. */
public class SkillManualItem extends OrnateItem {
    /** The key that opens the screen of the skills, whatever the player chose for it. */
    public static final String SCREEN_KEY = "key.ctdmod.skills";
    private static final int READING = 60;
    /** Ticks between two pages. */
    private static final int PAGE = 14;
    private static final int PARTICLES = 40;

    public SkillManualItem(Properties properties) {
        super(properties.stacksTo(1), ItemGrade.EARTHLY);
    }

    public static ItemStack of(ResourceLocation skill) {
        ItemStack manual = CTDItems.SKILL_MANUAL.stack(1);
        manual.set(CTDDataComponents.SKILL_MANUAL.get(), skill);
        return manual;
    }

    @Nullable
    public static ResourceLocation skill(ItemStack stack) {
        return stack.get(CTDDataComponents.SKILL_MANUAL.get());
    }

    /** Why someone cannot learn from it, or empty when they can. In creative their realm does not matter. */
    public static Optional<Component> refusal(Player reader, ItemStack stack) {
        ResourceLocation id = skill(stack);
        Skill skill = id == null ? null : Skills.get(reader.registryAccess(), id).orElse(null);
        if (skill == null) {
            return Optional.of(Component.translatable("message.ctdmod.style_manual.faded"));
        }
        if (SkillKnowledge.of(reader).knows(id)) {
            return Optional.of(Component.translatable("message.ctdmod.skill_manual.known", Skills.title(id)));
        }
        if (!reader.getAbilities().instabuild && CultivationTier.getTierIndexFromSublevel(reader.getData(CTDAttachments.CULTIVATION).level()) < skill.realm()) {
            return Optional.of(Component.translatable("message.ctdmod.style_manual.realm", skill.realmName()));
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
        if (!level.isClientSide() && left % PAGE == 0 && left > 0) {
            level.playSound(null, reader.blockPosition(), SoundEvents.BOOK_PAGE_TURN, SoundSource.PLAYERS, 0.8f, 1);
        }
    }

    @Override
    public ItemStack finishUsingItem(ItemStack stack, Level level, LivingEntity entity) {
        if (entity instanceof ServerPlayer reader && refusal(reader, stack).isEmpty()) {
            ResourceLocation skill = skill(stack);
            SkillKnowledge.set(reader, SkillKnowledge.of(reader).with(skill));
            stack.consume(1, reader);
            reader.displayClientMessage(Component.translatable("message.ctdmod.skill_manual.learned", Skills.title(skill), Component.keybind(SCREEN_KEY)), true);
            reader.serverLevel().sendParticles(ParticleTypes.ENCHANT, reader.getX(), reader.getEyeY(), reader.getZ(), PARTICLES, 0.5, 0.5, 0.5, 0.5);
            level.playSound(null, reader.blockPosition(), SoundEvents.ENCHANTMENT_TABLE_USE, SoundSource.PLAYERS, 0.7f, 1.2f);
        }
        return stack;
    }

    @Override
    public int getUseDuration(ItemStack stack, LivingEntity reader) {
        return READING;
    }

    /** Held up before the eyes. */
    @Override
    public UseAnim getUseAnimation(ItemStack stack) {
        return UseAnim.BLOCK;
    }

    @Override
    public Component getName(ItemStack stack) {
        ResourceLocation skill = skill(stack);
        return skill == null ? super.getName(stack) : Component.translatable("item.ctdmod.skill_manual.of", Skills.title(skill));
    }

    @Override
    public void appendHoverText(ItemStack stack, TooltipContext context, List<Component> tooltip, TooltipFlag flag) {
        ResourceLocation id = skill(stack);
        if (id == null || context.registries() == null) {
            return;
        }
        tooltip.add(Skills.description(id).copy().withStyle(ChatFormatting.GRAY));
        context.registries().lookup(CTDRegistries.SKILL).flatMap(skills -> skills.get(ResourceKey.create(CTDRegistries.SKILL, id)))
                .ifPresent(skill -> tooltip.add(Component.translatable("tooltip.ctdmod.style_manual.realm", skill.value().realmName()).withStyle(ChatFormatting.GRAY)));
        tooltip.add(Component.translatable("tooltip.ctdmod.style_manual.hint").withStyle(ChatFormatting.DARK_GRAY));
        tooltip.add(Component.translatable("tooltip.ctdmod.skill_manual.screen", Component.keybind(SCREEN_KEY)).withStyle(ChatFormatting.DARK_GRAY));
    }
}
