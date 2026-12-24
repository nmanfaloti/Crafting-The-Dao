package net.ctd.ctdmod.alchemy.pill;

import java.util.List;

import net.ctd.ctdmod.core.definition.CTDDataComponents;
import net.ctd.ctdmod.items.AuraSource;
import net.ctd.ctdmod.items.OpenableItem;
import net.minecraft.ChatFormatting;
import net.minecraft.network.chat.Component;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResultHolder;
import net.minecraft.world.entity.SlotAccess;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.ClickAction;
import net.minecraft.world.inventory.Slot;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.level.Level;

/**
 * Pill Casket: keeps one precious pill and shows it. Right-click opens and closes it; open, sneak + right-click puts in
 * the pill of the other hand, or takes out the one inside. In the inventory it is filled like a bundle.
 */
public class PillCasketItem extends Item implements AuraSource, OpenableItem {
    /** Ticks the lid takes. */
    private static final int LID_TICKS = 9;

    public PillCasketItem(Properties properties) {
        super(properties.stacksTo(1).component(CTDDataComponents.CASKET_CONTENTS.get(), CasketContents.EMPTY));
    }

    public static CasketContents contents(ItemStack casket) {
        return casket.getOrDefault(CTDDataComponents.CASKET_CONTENTS.get(), CasketContents.EMPTY);
    }

    private static void set(ItemStack casket, CasketContents contents) {
        casket.set(CTDDataComponents.CASKET_CONTENTS.get(), contents);
    }

    // IN HAND

    @Override
    public InteractionResultHolder<ItemStack> use(Level level, Player player, InteractionHand hand) {
        ItemStack casket = player.getItemInHand(hand);
        if (!level.isClientSide()) {
            if (player.isShiftKeyDown() && contents(casket).open()) {
                swapPill(level, player, casket, player.getItemInHand(
                        hand == InteractionHand.MAIN_HAND ? InteractionHand.OFF_HAND : InteractionHand.MAIN_HAND));
            } else {
                CasketContents moved = contents(casket).toggled(level.getGameTime());
                set(casket, moved);
                sound(level, player, moved.open());
            }
        }
        return InteractionResultHolder.sidedSuccess(casket, level.isClientSide());
    }

    private static void swapPill(Level level, Player player, ItemStack casket, ItemStack other) {
        CasketContents contents = contents(casket);
        if (!contents.pill().isEmpty()) {
            set(casket, contents.withPill(ItemStack.EMPTY));
            player.getInventory().placeItemBackInInventory(contents.pill());
        } else if (other.getItem() instanceof PillItem) {
            set(casket, contents.withPill(other.split(1)));
        } else {
            return;
        }
        level.playSound(null, player.blockPosition(), SoundEvents.BUNDLE_INSERT, SoundSource.PLAYERS, 0.8f, 1.2f);
    }

    private static void sound(Level level, Player player, boolean opens) {
        level.playSound(null, player.blockPosition(), opens ? SoundEvents.CHEST_OPEN : SoundEvents.CHEST_CLOSE,
                SoundSource.PLAYERS, 0.5f, 1.6f);
        if (opens) {
            level.playSound(null, player.blockPosition(), SoundEvents.AMETHYST_BLOCK_CHIME, SoundSource.PLAYERS, 0.7f, 1.3f);
        }
    }

    /** Opening it must not play the animation of a new item in hand. */
    @Override
    public boolean shouldCauseReequipAnimation(ItemStack before, ItemStack now, boolean slotChanged) {
        return slotChanged || !before.is(now.getItem());
    }

    // IN THE INVENTORY

    @Override
    public boolean overrideStackedOnOther(ItemStack casket, Slot slot, ClickAction action, Player player) {
        if (action != ClickAction.SECONDARY) {
            return false;
        }
        CasketContents contents = contents(casket);
        ItemStack other = slot.getItem();
        if (other.isEmpty() && !contents.pill().isEmpty()) {
            set(casket, contents.withPill(slot.safeInsert(contents.pill())));
        } else if (other.getItem() instanceof PillItem && contents.pill().isEmpty()) {
            set(casket, contents.withPill(slot.safeTake(other.getCount(), 1, player)));
        } else {
            return other.getItem() instanceof PillItem;
        }
        player.playSound(SoundEvents.BUNDLE_INSERT, 0.8f, 1.2f);
        return true;
    }

    @Override
    public boolean overrideOtherStackedOnMe(ItemStack casket, ItemStack other, Slot slot, ClickAction action,
            Player player, SlotAccess carried) {
        if (action != ClickAction.SECONDARY || !slot.allowModification(player)) {
            return false;
        }
        CasketContents contents = contents(casket);
        if (other.isEmpty() && !contents.pill().isEmpty()) {
            carried.set(contents.pill());
            set(casket, contents.withPill(ItemStack.EMPTY));
        } else if (other.getItem() instanceof PillItem && contents.pill().isEmpty()) {
            set(casket, contents.withPill(other.split(1)));
        } else {
            return other.getItem() instanceof PillItem;
        }
        player.playSound(SoundEvents.BUNDLE_INSERT, 0.8f, 1.2f);
        return true;
    }

    // LOOKS

    @Override
    public float openness(ItemStack stack, double time) {
        CasketContents contents = contents(stack);
        float moved = (float) Math.clamp((time - contents.movedAt()) / LID_TICKS, 0, 1);
        float eased = moved * moved * (3 - 2 * moved);
        return contents.open() ? eased : 1 - eased;
    }

    @Override
    public ItemStack inside(ItemStack stack) {
        return contents(stack).pill();
    }

    /** The light in it is the pill's; an empty casket has none. */
    @Override
    public int auraLevel(ItemStack stack) {
        ItemStack pill = inside(stack);
        return pill.isEmpty() ? 0 : PillConsumption.gradeOf(pill).level();
    }

    @Override
    public void appendHoverText(ItemStack casket, TooltipContext context, List<Component> tooltip, TooltipFlag flag) {
        ItemStack pill = inside(casket);
        tooltip.add(pill.isEmpty() ? Component.translatable("tooltip.ctdmod.casket.empty").withStyle(ChatFormatting.GRAY)
                : Component.translatable("tooltip.ctdmod.casket.pill", pill.getHoverName(), PillConsumption.gradeOf(pill).displayName())
                        .withStyle(ChatFormatting.WHITE));
        tooltip.add(Component.translatable("tooltip.ctdmod.casket.hint").withStyle(ChatFormatting.DARK_GRAY));
        tooltip.add(Component.translatable("tooltip.ctdmod.casket.hint_pill").withStyle(ChatFormatting.DARK_GRAY));
    }
}
