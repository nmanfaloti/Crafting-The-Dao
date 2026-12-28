package net.ctd.ctdmod.herb;

import java.util.List;

import net.ctd.ctdmod.core.definition.CTDDataComponents;
import net.ctd.ctdmod.items.AuraSource;
import net.minecraft.ChatFormatting;
import net.minecraft.network.chat.Component;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.util.Mth;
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
import net.neoforged.neoforge.items.ItemHandlerHelper;

/**
 * Sandalwood Box: the herbs in it keep their age. Filled and emptied like a bundle; in hand, right-click stores all the herbs
 * of the inventory, and sneak + right-click takes the last ones out.
 */
public class SandalwoodBoxItem extends Item implements AuraSource {
    private static final int BAR_COLOR = 0xD9A45B;

    public SandalwoodBoxItem(Properties properties) {
        super(properties.stacksTo(1).component(CTDDataComponents.BOXED_HERBS.get(), BoxedHerbs.EMPTY));
    }

    public static BoxedHerbs contents(ItemStack box) {
        return box.getOrDefault(CTDDataComponents.BOXED_HERBS.get(), BoxedHerbs.EMPTY);
    }

    /** @return how many herbs went in; they are taken from the stack */
    private static int store(ItemStack box, ItemStack herbs, Player player) {
        BoxedHerbs.Inserted inserted = contents(box).insert(herbs, HerbAge.today(player.level()));
        if (inserted.amount() > 0) {
            herbs.shrink(inserted.amount());
            box.set(CTDDataComponents.BOXED_HERBS.get(), inserted.box());
        }
        return inserted.amount();
    }

    private static ItemStack takeLast(ItemStack box, Player player) {
        BoxedHerbs.Removed removed = contents(box).removeLast(HerbAge.today(player.level()));
        box.set(CTDDataComponents.BOXED_HERBS.get(), removed.box());
        return removed.taken();
    }

    // LIKE A BUNDLE

    /** Right-click with the box on a slot: its herbs go in, or the last ones come out into an empty slot. */
    @Override
    public boolean overrideStackedOnOther(ItemStack box, Slot slot, ClickAction action, Player player) {
        if (action != ClickAction.SECONDARY) {
            return false;
        }
        ItemStack other = slot.getItem();
        if (other.isEmpty()) {
            ItemStack taken = takeLast(box, player);
            if (!taken.isEmpty()) {
                store(box, slot.safeInsert(taken), player);
                player.playSound(SoundEvents.BUNDLE_REMOVE_ONE, 0.8f, 0.8f);
            }
            return true;
        }
        if (other.getItem() instanceof HerbItem && slot.mayPickup(player)) {
            if (store(box, other, player) > 0) {
                slot.setChanged();
                player.playSound(SoundEvents.BUNDLE_INSERT, 0.8f, 0.8f);
            }
            return true;
        }
        return false;
    }

    /** Right-click on the box with herbs: they go in; with nothing: the last ones come out. */
    @Override
    public boolean overrideOtherStackedOnMe(ItemStack box, ItemStack other, Slot slot, ClickAction action, Player player,
            SlotAccess carried) {
        if (action != ClickAction.SECONDARY || !slot.allowModification(player)) {
            return false;
        }
        if (other.isEmpty()) {
            ItemStack taken = takeLast(box, player);
            if (!taken.isEmpty()) {
                carried.set(taken);
                player.playSound(SoundEvents.BUNDLE_REMOVE_ONE, 0.8f, 0.8f);
            }
            return true;
        }
        if (other.getItem() instanceof HerbItem) {
            if (store(box, other, player) > 0) {
                player.playSound(SoundEvents.BUNDLE_INSERT, 0.8f, 0.8f);
            }
            return true;
        }
        return false;
    }

    // IN HAND

    @Override
    public InteractionResultHolder<ItemStack> use(Level level, Player player, InteractionHand hand) {
        ItemStack box = player.getItemInHand(hand);
        if (!level.isClientSide()) {
            if (player.isSecondaryUseActive()) {
                ItemStack taken = takeLast(box, player);
                if (!taken.isEmpty()) {
                    ItemHandlerHelper.giveItemToPlayer(player, taken);
                    sound(player, false);
                }
            } else {
                int stored = 0;
                for (ItemStack herbs : player.getInventory().items) {
                    stored += herbs.getItem() instanceof HerbItem ? store(box, herbs, player) : 0;
                }
                if (stored > 0) {
                    sound(player, true);
                }
                BoxedHerbs contents = contents(box);
                player.displayClientMessage(stored == 0 && contents.count() < BoxedHerbs.CAPACITY
                        ? Component.translatable("message.ctdmod.box.no_herb")
                        : Component.translatable("tooltip.ctdmod.box.count", contents.count(), BoxedHerbs.CAPACITY), true);
            }
        }
        return InteractionResultHolder.sidedSuccess(box, level.isClientSide());
    }

    private static void sound(Player player, boolean in) {
        player.level().playSound(null, player.blockPosition(), in ? SoundEvents.BUNDLE_INSERT : SoundEvents.BUNDLE_REMOVE_ONE,
                SoundSource.PLAYERS, 0.8f, 0.8f);
    }

    // LOOKS

    /** That of its oldest herb. */
    @Override
    public int auraLevel(ItemStack box) {
        return contents(box).herbs().stream().mapToInt(herb -> HerbAge.of(herb).stage().aura()).max().orElse(0);
    }

    @Override
    public boolean isBarVisible(ItemStack box) {
        return !contents(box).isEmpty();
    }

    @Override
    public int getBarWidth(ItemStack box) {
        return Mth.clamp(Math.round(13f * contents(box).count() / BoxedHerbs.CAPACITY), 1, 13);
    }

    @Override
    public int getBarColor(ItemStack box) {
        return BAR_COLOR;
    }

    @Override
    public void appendHoverText(ItemStack box, TooltipContext context, List<Component> lines, TooltipFlag flag) {
        BoxedHerbs contents = contents(box);
        lines.add(Component.translatable("tooltip.ctdmod.box.count", contents.count(), BoxedHerbs.CAPACITY).withStyle(ChatFormatting.GRAY));
        for (ItemStack herb : contents.herbs()) {
            lines.add(Component.translatable("tooltip.ctdmod.box.herb", herb.getCount(), herb.getHoverName(), HerbAge.of(herb).stage().displayName())
                    .withStyle(HerbAge.of(herb).stage() == HerbStage.ANCESTRAL ? ChatFormatting.GOLD : ChatFormatting.DARK_GRAY));
        }
        lines.add(Component.translatable("tooltip.ctdmod.box.hint").withStyle(ChatFormatting.DARK_GRAY));
    }
}
