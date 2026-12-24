package net.ctd.ctdmod.alchemy.pill;

import java.util.List;

import net.ctd.ctdmod.core.definition.CTDDataComponents;
import net.ctd.ctdmod.items.AuraSource;
import net.ctd.ctdmod.items.ItemGrade;
import net.minecraft.ChatFormatting;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.util.Mth;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResultHolder;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.SlotAccess;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.ClickAction;
import net.minecraft.world.inventory.Slot;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.item.UseAnim;
import net.minecraft.world.level.Level;

/**
 * Jade Vial: holds up to {@link VialContents#CAPACITY} pills. Filled and emptied like a bundle
 * (right-click in the inventory); in hand, right-click swallows the selected pill, and
 * sneak + mouse wheel selects another one.
 */
public class JadeVialItem extends Item implements AuraSource {
    private static final int SWALLOW_TICKS = 16;
    private static final int BAR_COLOR = 0x5FD39B;

    public JadeVialItem(Properties properties) {
        super(properties.stacksTo(1).component(CTDDataComponents.VIAL_CONTENTS.get(), VialContents.EMPTY));
    }

    public static VialContents contents(ItemStack vial) {
        return vial.getOrDefault(CTDDataComponents.VIAL_CONTENTS.get(), VialContents.EMPTY);
    }

    public static void setContents(ItemStack vial, VialContents contents) {
        vial.set(CTDDataComponents.VIAL_CONTENTS.get(), contents);
    }

    // FILLING (like a bundle)

    /** Right-click with the vial on a slot: a pill goes in, or the selected pill comes out into an empty slot. */
    @Override
    public boolean overrideStackedOnOther(ItemStack vial, Slot slot, ClickAction action, Player player) {
        if (action != ClickAction.SECONDARY) {
            return false;
        }
        ItemStack other = slot.getItem();
        VialContents contents = contents(vial);
        if (other.isEmpty()) {
            VialContents.Removed removed = contents.removeSelected(PillItem.STACK);
            if (!removed.taken().isEmpty()) {
                slot.safeInsert(removed.taken());
                setContents(vial, removed.contents());
                player.playSound(SoundEvents.BUNDLE_REMOVE_ONE, 0.8f, 1.2f);
            }
            return true;
        }
        if (other.getItem() instanceof PillItem) {
            VialContents.Inserted inserted = contents.insert(other);
            if (inserted.amount() > 0) {
                slot.safeTake(other.getCount(), inserted.amount(), player);
                setContents(vial, inserted.contents());
                player.playSound(SoundEvents.BUNDLE_INSERT, 0.8f, 1.2f);
            }
            return true;
        }
        return false;
    }

    /** Right-click on the vial with a pill: it goes in; with nothing: the selected pill comes out. */
    @Override
    public boolean overrideOtherStackedOnMe(ItemStack vial, ItemStack other, Slot slot, ClickAction action,
            Player player, SlotAccess carried) {
        if (action != ClickAction.SECONDARY || !slot.allowModification(player)) {
            return false;
        }
        VialContents contents = contents(vial);
        if (other.isEmpty()) {
            VialContents.Removed removed = contents.removeSelected(PillItem.STACK);
            if (!removed.taken().isEmpty()) {
                carried.set(removed.taken());
                setContents(vial, removed.contents());
                player.playSound(SoundEvents.BUNDLE_REMOVE_ONE, 0.8f, 1.2f);
            }
            return true;
        }
        if (other.getItem() instanceof PillItem) {
            VialContents.Inserted inserted = contents.insert(other);
            if (inserted.amount() > 0) {
                other.shrink(inserted.amount());
                setContents(vial, inserted.contents());
                player.playSound(SoundEvents.BUNDLE_INSERT, 0.8f, 1.2f);
            }
            return true;
        }
        return false;
    }

    // SWALLOWING

    @Override
    public InteractionResultHolder<ItemStack> use(Level level, Player player, InteractionHand hand) {
        ItemStack vial = player.getItemInHand(hand);
        if (contents(vial).isEmpty()) {
            return InteractionResultHolder.pass(vial);
        }
        player.startUsingItem(hand);
        return InteractionResultHolder.consume(vial);
    }

    @Override
    public UseAnim getUseAnimation(ItemStack stack) {
        return UseAnim.DRINK;
    }

    @Override
    public int getUseDuration(ItemStack stack, LivingEntity entity) {
        return SWALLOW_TICKS;
    }

    @Override
    public ItemStack finishUsingItem(ItemStack vial, Level level, LivingEntity entity) {
        if (entity instanceof ServerPlayer player) {
            VialContents contents = contents(vial);
            ItemStack pill = contents.selectedPill();
            if (!pill.isEmpty() && PillConsumption.swallow(player, pill)) {
                setContents(vial, contents.removeSelected(1).contents());
            }
        }
        return vial;
    }

    /** Selects the next or previous pill (sent by the client on sneak + mouse wheel). */
    public static void cycle(ItemStack vial, int step) {
        setContents(vial, contents(vial).cycle(step));
    }

    // LOOKS

    /** The spirit fire of the vial follows the pill swallowed next; an empty vial has none. */
    @Override
    public int auraLevel(ItemStack stack) {
        ItemStack pill = contents(stack).selectedPill();
        return pill.isEmpty() ? 0 : PillConsumption.gradeOf(pill).level();
    }

    @Override
    public boolean isBarVisible(ItemStack stack) {
        return !contents(stack).isEmpty();
    }

    @Override
    public int getBarWidth(ItemStack stack) {
        return Mth.clamp(Math.round(13f * contents(stack).count() / VialContents.CAPACITY), 1, 13);
    }

    @Override
    public int getBarColor(ItemStack stack) {
        return BAR_COLOR;
    }

    @Override
    public void appendHoverText(ItemStack vial, TooltipContext context, List<Component> tooltip, TooltipFlag flag) {
        VialContents contents = contents(vial);
        tooltip.add(Component.translatable("tooltip.ctdmod.vial.count", contents.count(), VialContents.CAPACITY)
                .withStyle(ChatFormatting.GRAY));
        List<ItemStack> pills = contents.pills();
        for (int i = 0; i < pills.size(); i++) {
            ItemStack pill = pills.get(i);
            Component line = Component.translatable("tooltip.ctdmod.vial.pill", pill.getCount(), pill.getHoverName(),
                    ItemGrade.fromLevel(PillConsumption.gradeOf(pill).level()).displayName());
            tooltip.add(i == contents.selected()
                    ? Component.literal("> ").append(line).withStyle(ChatFormatting.WHITE)
                    : Component.literal("  ").append(line).withStyle(ChatFormatting.DARK_GRAY));
        }
        if (!contents.isEmpty()) {
            tooltip.add(Component.translatable("tooltip.ctdmod.vial.hint").withStyle(ChatFormatting.DARK_GRAY));
        }
    }
}
