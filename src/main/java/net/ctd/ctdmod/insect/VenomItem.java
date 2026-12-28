package net.ctd.ctdmod.insect;

import java.util.List;
import net.ctd.ctdmod.core.definition.CTDDataComponents;
import net.ctd.ctdmod.herb.HerbStage;
import net.minecraft.ChatFormatting;
import net.minecraft.network.chat.Component;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResultHolder;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.ClickAction;
import net.minecraft.world.inventory.Slot;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.level.Level;
import net.neoforged.neoforge.items.ItemHandlerHelper;

/** A vial of venom. It coats the weapon in the other hand, or the one it is right-clicked on in the inventory. */
public class VenomItem extends Item {
    private static final String KEY = "tooltip.ctdmod.venom.";

    public VenomItem(Properties properties) {
        super(properties.stacksTo(16).component(CTDDataComponents.VENOM.get(), Venom.DEFAULT));
    }

    public static Venom venom(ItemStack vial) {
        return vial.getOrDefault(CTDDataComponents.VENOM.get(), Venom.DEFAULT);
    }

    public ItemStack of(Venom venom) {
        ItemStack vial = new ItemStack(this);
        vial.set(CTDDataComponents.VENOM.get(), venom);
        return vial;
    }

    static Component name(Venom venom) {
        return Component.translatable("item.ctdmod.venom." + venom.kind().getSerializedName());
    }

    @Override
    public Component getName(ItemStack stack) {
        return name(venom(stack));
    }

    @Override
    public InteractionResultHolder<ItemStack> use(Level level, Player player, InteractionHand hand) {
        ItemStack vial = player.getItemInHand(hand);
        ItemStack weapon = player.getItemInHand(hand == InteractionHand.MAIN_HAND ? InteractionHand.OFF_HAND : InteractionHand.MAIN_HAND);
        if (!VenomCoating.canCoat(weapon)) {
            if (!level.isClientSide()) {
                player.displayClientMessage(Component.translatable("message.ctdmod.venom.no_weapon"), true);
            }
            return InteractionResultHolder.fail(vial);
        }
        if (!level.isClientSide()) {
            VenomCoating.coat(weapon, vial, player);
            ItemStack bottle = new ItemStack(Items.GLASS_BOTTLE);
            if (vial.isEmpty()) {
                return InteractionResultHolder.success(bottle); // In its place: the game clears the hand after the last vial
            }
            ItemHandlerHelper.giveItemToPlayer(player, bottle);
        }
        return InteractionResultHolder.sidedSuccess(vial, level.isClientSide());
    }

    @Override
    public boolean overrideStackedOnOther(ItemStack vial, Slot slot, ClickAction action, Player player) {
        if (action != ClickAction.SECONDARY || !slot.allowModification(player) || !VenomCoating.coat(slot.getItem(), vial, player)) {
            return false;
        }
        slot.setChanged();
        if (!player.getInventory().add(new ItemStack(Items.GLASS_BOTTLE)) && !player.level().isClientSide()) {
            player.drop(new ItemStack(Items.GLASS_BOTTLE), false);
        }
        return true;
    }

    @Override
    public void appendHoverText(ItemStack stack, TooltipContext context, List<Component> lines, TooltipFlag flag) {
        Venom venom = venom(stack);
        lines.add(venom.stage().displayName().copy().withStyle(venom.stage() == HerbStage.ANCESTRAL ? ChatFormatting.GOLD : ChatFormatting.GREEN));
        lines.add(Component.translatable(KEY + venom.kind().getSerializedName()).withStyle(ChatFormatting.GRAY));
        lines.add(Component.translatable(KEY + "use", InsectSettings.BLOWS).withStyle(ChatFormatting.DARK_GRAY));
    }
}
