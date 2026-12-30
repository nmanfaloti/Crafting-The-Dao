package net.ctd.ctdmod.season;

import java.util.List;
import net.ctd.ctdmod.herb.HerbAge;
import net.ctd.ctdmod.herb.HerbBlock;
import net.ctd.ctdmod.herb.HerbEffects;
import net.ctd.ctdmod.items.CTDBaseItem;
import net.ctd.ctdmod.network.HerbEffectPayload.Kind;
import net.minecraft.ChatFormatting;
import net.minecraft.network.chat.Component;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Rarity;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.item.context.UseOnContext;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.state.BlockState;

/** What is left of a star that fell: an herb that drinks it grows by a century at once. */
public class StarShardItem extends CTDBaseItem {
    private static final int PALE = 0xBFD8FF;

    public StarShardItem(Properties properties) {
        super(properties.rarity(Rarity.RARE).fireResistant());
    }

    @Override
    public InteractionResult useOn(UseOnContext context) {
        Level level = context.getLevel();
        BlockState state = level.getBlockState(context.getClickedPos());
        if (!(state.getBlock() instanceof HerbBlock herb) || HerbBlock.years(state) >= HerbAge.OLDEST) {
            return InteractionResult.PASS;
        }
        if (!level.isClientSide()) {
            level.setBlockAndUpdate(context.getClickedPos(), herb.aged(HerbBlock.years(state) + HerbAge.CENTURY));
            HerbEffects.show(level, Kind.GROWN, context.getClickedPos(), PALE);
            level.playSound(null, context.getClickedPos(), SoundEvents.AMETHYST_BLOCK_CHIME, SoundSource.BLOCKS, 1.5f, 1.3f);
            context.getItemInHand().consume(1, context.getPlayer());
        }
        return InteractionResult.sidedSuccess(level.isClientSide());
    }

    @Override
    public boolean isFoil(ItemStack stack) {
        return true;
    }

    @Override
    public void appendHoverText(ItemStack stack, TooltipContext context, List<Component> lines, TooltipFlag flag) {
        super.appendHoverText(stack, context, lines, flag);
        lines.add(Component.translatable("tooltip.ctdmod.star_shard").withStyle(ChatFormatting.GRAY));
    }
}
