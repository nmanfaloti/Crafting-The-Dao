package net.ctd.ctdmod.herb;

import java.util.List;
import java.util.Locale;
import java.util.Optional;

import net.ctd.ctdmod.items.AuraSource;
import net.ctd.ctdmod.items.CTDBaseItem;
import net.ctd.ctdmod.items.LookSource;
import net.minecraft.ChatFormatting;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResultHolder;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.CreativeModeTab;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.item.UseAnim;
import net.minecraft.world.level.Level;

/** A picked spirit herb, see {@link HerbAge}. Some give a constitution to who eats them, once ancestral and pure. */
public class HerbItem extends CTDBaseItem implements AuraSource, LookSource {
    private static final String KEY = "tooltip.ctdmod.herb.";
    private final Optional<Constitution> constitution;

    public HerbItem(Properties properties, Optional<Constitution> constitution) {
        super(properties);
        this.constitution = constitution;
    }

    public Optional<Constitution> constitution() {
        return constitution;
    }

    /** A pure herb of this age, which does not age as long as nobody carries it. */
    public ItemStack ofYears(int years) {
        ItemStack stack = new ItemStack(this);
        HerbAge.set(stack, HerbAge.kept(years, true));
        return stack;
    }

    @Override
    public void addToAlchemyCreativeTab(CreativeModeTab.ItemDisplayParameters parameters, CreativeModeTab.Output output) {
        for (HerbStage stage : List.of(HerbStage.YOUNG, HerbStage.MATURE, HerbStage.ANCESTRAL)) {
            output.accept(ofYears(stage.years()));
        }
    }

    // AGING

    @Override
    public void inventoryTick(ItemStack stack, Level level, Entity holder, int slot, boolean selected) {
        if (!level.isClientSide()) {
            HerbAge age = HerbAge.of(stack);
            HerbAge now = age.aging(HerbAge.today(level));
            if (now != age) {
                HerbAge.set(stack, now);
            }
        }
    }

    // EATING

    /** Why the player gets nothing from eating it, or empty if they do. */
    public Optional<Component> refusal(Player player, ItemStack stack) {
        HerbAge age = HerbAge.of(stack).on(HerbAge.today(player.level()));
        String why = constitution.isEmpty() ? "no_constitution" : Constitutions.has(player, constitution.get()) ? "already"
                : age.stage() != HerbStage.ANCESTRAL ? "too_young" : age.pure() ? "" : "soiled";
        return why.isEmpty() ? Optional.empty() : Optional.of(Component.translatable("message.ctdmod.herb." + why, HerbAge.OLDEST));
    }

    @Override
    public InteractionResultHolder<ItemStack> use(Level level, Player player, InteractionHand hand) {
        ItemStack stack = player.getItemInHand(hand);
        if (constitution.isEmpty()) {
            return InteractionResultHolder.pass(stack);
        }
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
    public UseAnim getUseAnimation(ItemStack stack) {
        return constitution.isPresent() ? UseAnim.EAT : UseAnim.NONE;
    }

    @Override
    public int getUseDuration(ItemStack stack, LivingEntity entity) {
        return constitution.isPresent() ? HerbSettings.EAT_TICKS : 0;
    }

    @Override
    public ItemStack finishUsingItem(ItemStack stack, Level level, LivingEntity entity) {
        if (entity instanceof ServerPlayer player && refusal(player, stack).isEmpty()) {
            Constitutions.awaken(player, constitution.orElseThrow());
            stack.consume(1, player);
        }
        return stack;
    }

    // LOOKS

    @Override
    public Component getName(ItemStack stack) {
        return Component.translatable("item.ctdmod.herb.aged", super.getName(stack), HerbAge.of(stack).years());
    }

    @Override
    public int auraLevel(ItemStack stack) {
        return HerbAge.of(stack).stage().aura();
    }

    @Override
    public Optional<ResourceLocation> look(ItemStack stack) {
        String stage = HerbAge.of(stack).stage().name().toLowerCase(Locale.ROOT);
        return Optional.of(BuiltInRegistries.ITEM.getKey(this).withPath(name -> "herb/" + name + "_" + stage));
    }

    @Override
    public void appendHoverText(ItemStack stack, TooltipContext context, List<Component> lines, TooltipFlag flag) {
        HerbAge age = HerbAge.of(stack);
        lines.add(age.stage().displayName().copy().withStyle(age.stage() == HerbStage.ANCESTRAL ? ChatFormatting.GOLD : ChatFormatting.GREEN));
        constitution.ifPresent(gift -> lines.add(gift.displayName().copy().withStyle(ChatFormatting.AQUA)));
        if (!age.pure()) {
            lines.add(Component.translatable(KEY + "soiled").withStyle(ChatFormatting.RED));
        }
        if (!age.isKept() && age.years() > HerbAge.CENTURY) {
            lines.add(Component.translatable(KEY + "ages", HerbAge.CENTURY).withStyle(ChatFormatting.GRAY));
        }
    }
}
