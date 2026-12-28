package net.ctd.ctdmod.garden;

import java.util.List;
import net.ctd.ctdmod.data.ReserveQi;
import net.ctd.ctdmod.herb.HerbEffects;
import net.ctd.ctdmod.items.CTDBaseItem;
import net.ctd.ctdmod.network.HerbEffectPayload.Kind;
import net.ctd.ctdmod.toxicity.ToxicityManager;
import net.minecraft.ChatFormatting;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResultHolder;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.food.FoodProperties;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.ItemUtils;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.item.UseAnim;
import net.minecraft.world.level.Level;

/** Honey of the spirit bees: gives Qi back, drives poison out and washes a little of the toxicity of pills. */
public class SpiritHoneyItem extends CTDBaseItem {
    private static final int HONEY = 0xFFB52E;
    private static final FoodProperties FOOD = new FoodProperties.Builder().nutrition(6).saturationModifier(0.4f).alwaysEdible().build();

    public SpiritHoneyItem(Properties properties) {
        super(properties.stacksTo(16).food(FOOD).craftRemainder(Items.GLASS_BOTTLE));
    }

    @Override
    public InteractionResultHolder<ItemStack> use(Level level, Player player, InteractionHand hand) {
        return ItemUtils.startUsingInstantly(level, player, hand);
    }

    @Override
    public UseAnim getUseAnimation(ItemStack stack) {
        return UseAnim.DRINK;
    }

    @Override
    public SoundEvent getDrinkingSound() {
        return SoundEvents.HONEY_DRINK;
    }

    @Override
    public SoundEvent getEatingSound() {
        return SoundEvents.HONEY_DRINK;
    }

    @Override
    public int getUseDuration(ItemStack stack, LivingEntity entity) {
        return GardenSettings.DRINK_TICKS;
    }

    @Override
    public ItemStack finishUsingItem(ItemStack stack, Level level, LivingEntity entity) {
        if (entity instanceof ServerPlayer player) {
            ReserveQi.rendre(player, ReserveQi.max(player) * GardenSettings.HONEY_QI);
            ToxicityManager.add(player, -GardenSettings.HONEY_TOXICITY);
            player.removeEffect(MobEffects.POISON);
            HerbEffects.show(Kind.DRUNK, player, HONEY);
        }
        ItemStack left = super.finishUsingItem(stack, level, entity);
        if (!(entity instanceof Player player) || player.hasInfiniteMaterials()) {
            return left;
        }
        ItemStack bottle = new ItemStack(Items.GLASS_BOTTLE);
        if (left.isEmpty()) {
            return bottle;
        }
        if (!level.isClientSide() && !player.getInventory().add(bottle)) {
            player.drop(bottle, false);
        }
        return left;
    }

    @Override
    public void appendHoverText(ItemStack stack, TooltipContext context, List<Component> lines, TooltipFlag flag) {
        lines.add(Component.translatable("tooltip.ctdmod.spirit_honey").withStyle(ChatFormatting.GRAY));
    }
}
