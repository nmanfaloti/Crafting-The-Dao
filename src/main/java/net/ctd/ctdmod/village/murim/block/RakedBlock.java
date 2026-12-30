package net.ctd.ctdmod.village.murim.block;

import com.mojang.serialization.MapCodec;
import java.util.List;
import java.util.Locale;
import javax.annotation.Nullable;
import net.minecraft.ChatFormatting;
import net.minecraft.network.chat.Component;
import net.minecraft.util.StringRepresentable;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.item.context.BlockPlaceContext;
import net.minecraft.world.item.context.UseOnContext;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.HorizontalDirectionalBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.StateDefinition;
import net.minecraft.world.level.block.state.properties.EnumProperty;
import net.neoforged.neoforge.common.ItemAbilities;
import net.neoforged.neoforge.common.ItemAbility;

/** Sand or gravel of a dry garden: a hoe rakes the next drawing, turned the way its user looks; a shovel smooths it. */
public class RakedBlock extends HorizontalDirectionalBlock {
    /** The lines of each one meet those of the others. */
    public enum Pattern implements StringRepresentable {
        SMOOTH, STRAIGHT, CURVE, WAVES;

        /** Raking never smooths. */
        Pattern next() {
            return this == WAVES ? STRAIGHT : values()[ordinal() + 1];
        }

        @Override
        public String getSerializedName() {
            return name().toLowerCase(Locale.ROOT);
        }
    }

    public static final EnumProperty<Pattern> PATTERN = EnumProperty.create("pattern", Pattern.class);
    private static final MapCodec<RakedBlock> CODEC = simpleCodec(RakedBlock::new);

    public RakedBlock(Properties properties) {
        super(properties);
        registerDefaultState(defaultBlockState().setValue(PATTERN, Pattern.SMOOTH));
    }

    @Override
    protected MapCodec<RakedBlock> codec() {
        return CODEC;
    }

    @Override
    protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> builder) {
        builder.add(FACING, PATTERN);
    }

    @Override
    public BlockState getStateForPlacement(BlockPlaceContext context) {
        return defaultBlockState().setValue(FACING, context.getHorizontalDirection());
    }

    @Nullable
    @Override
    public BlockState getToolModifiedState(BlockState state, UseOnContext context, ItemAbility ability, boolean simulate) {
        if (ability == ItemAbilities.HOE_TILL) {
            return state.setValue(PATTERN, state.getValue(PATTERN).next()).setValue(FACING, context.getHorizontalDirection());
        }
        if (ability == ItemAbilities.SHOVEL_FLATTEN && state.getValue(PATTERN) != Pattern.SMOOTH) {
            return state.setValue(PATTERN, Pattern.SMOOTH);
        }
        return super.getToolModifiedState(state, context, ability, simulate);
    }

    @Override
    public void appendHoverText(ItemStack stack, Item.TooltipContext context, List<Component> lines, TooltipFlag flag) {
        lines.add(Component.translatable("tooltip.ctdmod.raked").withStyle(ChatFormatting.GRAY));
    }
}
