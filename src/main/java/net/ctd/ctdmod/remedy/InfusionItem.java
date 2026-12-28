package net.ctd.ctdmod.remedy;

import net.ctd.ctdmod.herb.HerbEffects;
import net.ctd.ctdmod.network.HerbEffectPayload.Kind;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResultHolder;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.ItemUtils;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.UseAnim;
import net.minecraft.world.level.Level;

/** Powder in water. A body only takes one at a time. */
public class InfusionItem extends RemedyItem {
    public InfusionItem(Properties properties) {
        super(properties.stacksTo(16).craftRemainder(Items.GLASS_BOTTLE), "infusion");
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
    public int getUseDuration(ItemStack stack, LivingEntity entity) {
        return RemedySettings.DRINK_TICKS;
    }

    @Override
    public ItemStack finishUsingItem(ItemStack stack, Level level, LivingEntity entity) {
        if (!(entity instanceof Player player)) {
            return stack;
        }
        if (player instanceof ServerPlayer drinker) {
            Remedy remedy = remedy(stack);
            remedy.drink(drinker);
            HerbEffects.show(Kind.DRUNK, drinker, remedy.kind().color());
        }
        player.getCooldowns().addCooldown(this, RemedySettings.INFUSION_COOLDOWN);
        return ItemUtils.createFilledResult(stack, player, new ItemStack(Items.GLASS_BOTTLE), false);
    }
}
