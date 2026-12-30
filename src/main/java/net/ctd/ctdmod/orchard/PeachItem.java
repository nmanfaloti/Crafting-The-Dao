package net.ctd.ctdmod.orchard;

import java.util.List;
import net.ctd.ctdmod.core.definition.CTDMobEffects;
import net.ctd.ctdmod.core.definition.CTDOrchard;
import net.ctd.ctdmod.data.ReserveQi;
import net.ctd.ctdmod.herb.HerbEffects;
import net.ctd.ctdmod.items.CTDBaseItem;
import net.ctd.ctdmod.network.HerbEffectPayload.Kind;
import net.minecraft.ChatFormatting;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.food.FoodProperties;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Rarity;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.level.Level;

/** A peach: gives Qi back and heals. One of immortality also gives {@link Longevity}. Its pit is found once it is eaten. */
public class PeachItem extends CTDBaseItem {
    private static final int GOLD = 0xFFC94A;
    private final boolean immortal;

    public PeachItem(Properties properties, boolean immortal) {
        super(properties.stacksTo(immortal ? 1 : 16).rarity(immortal ? Rarity.EPIC : Rarity.UNCOMMON)
                .food(new FoodProperties.Builder().nutrition(immortal ? 10 : 6).saturationModifier(0.6f).alwaysEdible().build()));
        this.immortal = immortal;
    }

    @Override
    public ItemStack finishUsingItem(ItemStack stack, Level level, LivingEntity entity) {
        ItemStack left = super.finishUsingItem(stack, level, entity);
        if (entity instanceof ServerPlayer player) {
            ReserveQi.rendre(player, ReserveQi.max(player) * (immortal ? 1 : OrchardSettings.PEACH_QI));
            player.addEffect(new MobEffectInstance(MobEffects.REGENERATION, OrchardSettings.PEACH_REGENERATION, 1));
            if (immortal) {
                player.addEffect(new MobEffectInstance(CTDMobEffects.LONGEVITY, OrchardSettings.LONGEVITY));
            }
            HerbEffects.show(Kind.DRUNK, player, immortal ? GOLD : PeachSaplingBlock.PINK);
            if (immortal || player.getRandom().nextFloat() < OrchardSettings.PIT) {
                player.getInventory().placeItemBackInInventory(CTDOrchard.PEACH_PIT.stack());
            }
        }
        return left;
    }

    @Override
    public boolean isFoil(ItemStack stack) {
        return immortal || super.isFoil(stack);
    }

    @Override
    public void appendHoverText(ItemStack stack, TooltipContext context, List<Component> lines, TooltipFlag flag) {
        lines.add(Component.translatable("tooltip.ctdmod." + (immortal ? "immortal_peach" : "spirit_peach")).withStyle(ChatFormatting.GRAY));
    }
}
