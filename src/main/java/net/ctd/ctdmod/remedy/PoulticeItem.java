package net.ctd.ctdmod.remedy;

import net.ctd.ctdmod.herb.HerbEffects;
import net.ctd.ctdmod.network.HerbEffectPayload.Kind;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.InteractionResultHolder;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.animal.Animal;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.ItemUtils;
import net.minecraft.world.item.UseAnim;
import net.minecraft.world.level.Level;

/** Powder on paper, for oneself or, with a click, for another player or an animal. */
public class PoulticeItem extends RemedyItem {
    public PoulticeItem(Properties properties) {
        super(properties.stacksTo(16), "poultice");
    }

    private void lay(ItemStack stack, Player healer, LivingEntity body) {
        if (healer.level() instanceof ServerLevel level) {
            Remedy remedy = remedy(stack);
            remedy.lay(body);
            HerbEffects.show(Kind.LAID, body, remedy.kind().color());
            level.playSound(null, body.blockPosition(), SoundEvents.ARMOR_EQUIP_LEATHER.value(), SoundSource.PLAYERS, 0.8f, 1.2f);
        }
        stack.consume(1, healer);
        healer.getCooldowns().addCooldown(this, RemedySettings.POULTICE_COOLDOWN);
    }

    @Override
    public InteractionResult interactLivingEntity(ItemStack stack, Player player, LivingEntity target, InteractionHand hand) {
        if (!(target instanceof Player || target instanceof Animal) || !target.isAlive() || player.getCooldowns().isOnCooldown(this)) {
            return InteractionResult.PASS;
        }
        lay(stack, player, target);
        return InteractionResult.sidedSuccess(player.level().isClientSide());
    }

    @Override
    public InteractionResultHolder<ItemStack> use(Level level, Player player, InteractionHand hand) {
        return ItemUtils.startUsingInstantly(level, player, hand);
    }

    @Override
    public UseAnim getUseAnimation(ItemStack stack) {
        return UseAnim.BRUSH;
    }

    @Override
    public int getUseDuration(ItemStack stack, LivingEntity entity) {
        return RemedySettings.LAY_TICKS;
    }

    @Override
    public ItemStack finishUsingItem(ItemStack stack, Level level, LivingEntity entity) {
        if (entity instanceof Player player) {
            lay(stack, player, player);
        }
        return stack;
    }
}
