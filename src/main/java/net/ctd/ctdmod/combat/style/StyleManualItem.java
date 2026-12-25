package net.ctd.ctdmod.combat.style;

import java.util.List;
import java.util.Optional;

import org.jetbrains.annotations.Nullable;

import net.ctd.ctdmod.core.definition.CTDDataComponents;
import net.ctd.ctdmod.core.definition.CTDItems;
import net.ctd.ctdmod.data.CTDAttachments;
import net.ctd.ctdmod.data.CultivationTier;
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
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.item.UseAnim;
import net.minecraft.world.level.Level;

/** The secret manual of a style of fight: read to its end, it teaches the style and falls to dust. */
public class StyleManualItem extends OrnateItem {
    private static final int READING = 60;
    /** Ticks between two pages. */
    private static final int PAGE = 14;
    private static final int PARTICLES = 40;

    public StyleManualItem(Properties properties) {
        super(properties.stacksTo(1), ItemGrade.EARTHLY);
    }

    public static ItemStack of(String style) {
        ItemStack manual = CTDItems.STYLE_MANUAL.stack(1);
        manual.set(CTDDataComponents.STYLE_MANUAL.get(), style);
        return manual;
    }

    @Nullable
    public static String style(ItemStack stack) {
        return stack.get(CTDDataComponents.STYLE_MANUAL.get());
    }

    /** Why someone cannot learn from it, or empty when they can. */
    public static Optional<Component> refusal(Player reader, ItemStack stack) {
        String style = style(stack);
        CombatStyle rules = style == null ? null : CombatStyles.get(reader.registryAccess(), style);
        if (rules == null) {
            return Optional.of(Component.translatable("message.ctdmod.style_manual.faded"));
        }
        if (StyleKnowledge.of(reader).knows(style)) {
            return Optional.of(Component.translatable("message.ctdmod.style_manual.known", CombatStyles.title(style)));
        }
        if (CultivationTier.getTierIndexFromSublevel(reader.getData(CTDAttachments.CULTIVATION).level()) < rules.realm()) {
            return Optional.of(Component.translatable("message.ctdmod.style_manual.realm", realm(rules)));
        }
        return Optional.empty();
    }

    private static Component realm(CombatStyle rules) {
        return Component.literal(CultivationTier.getFromLevel(rules.realm()).getName());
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
            level.playSound(null, reader.blockPosition(), SoundEvents.BOOK_PAGE_TURN, SoundSource.PLAYERS, 0.8f, 0.9f + 0.2f * level.random.nextFloat());
        }
    }

    @Override
    public ItemStack finishUsingItem(ItemStack stack, Level level, LivingEntity entity) {
        if (entity instanceof ServerPlayer reader && refusal(reader, stack).isEmpty()) {
            String style = style(stack);
            StyleKnowledge.set(reader, StyleKnowledge.of(reader).with(style));
            stack.consume(1, reader);
            reader.displayClientMessage(Component.translatable("message.ctdmod.style_manual.learned", CombatStyles.title(style)), true);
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
        String style = style(stack);
        return style == null ? super.getName(stack) : Component.translatable("item.ctdmod.style_manual.of", CombatStyles.title(style));
    }

    @Override
    public void appendHoverText(ItemStack stack, TooltipContext context, List<Component> tooltip, TooltipFlag flag) {
        String style = style(stack);
        if (style == null || context.registries() == null) {
            return;
        }
        tooltip.add(Component.translatable("tooltip.ctdmod.style_manual.weapon", Component.translatable("weapon.ctdmod." + CombatStyles.weapon(style))).withStyle(ChatFormatting.GRAY));
        context.registries().lookup(net.ctd.ctdmod.core.definition.CTDRegistries.COMBAT_STYLE).flatMap(styles -> styles.get(CombatStyles.key(style)))
                .ifPresent(rules -> tooltip.add(Component.translatable("tooltip.ctdmod.style_manual.realm", realm(rules.value())).withStyle(ChatFormatting.GRAY)));
        tooltip.add(Component.translatable("tooltip.ctdmod.style_manual.hint").withStyle(ChatFormatting.DARK_GRAY));
    }
}
