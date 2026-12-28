package net.ctd.ctdmod.garden;

import com.mojang.serialization.MapCodec;
import net.ctd.ctdmod.core.definition.CTDBlockEntities;
import net.ctd.ctdmod.core.definition.CTDGarden;
import net.ctd.ctdmod.insight.InsightContext;
import net.ctd.ctdmod.insight.InsightProvider;
import net.ctd.ctdmod.insight.InsightTooltip;
import net.minecraft.core.BlockPos;
import net.minecraft.network.chat.Component;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.ItemInteractionResult;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.ItemUtils;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.BeehiveBlock;
import net.minecraft.world.level.block.CampfireBlock;
import net.minecraft.world.level.block.entity.BeehiveBlockEntity;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.entity.BlockEntityTicker;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.BlockHitResult;

/** The hive of the spirit bees: its honey is full of Qi. Like that of the game for all the rest, smoke included. */
public class SpiritHiveBlock extends BeehiveBlock implements InsightProvider {
    private static final MapCodec<BeehiveBlock> CODEC = simpleCodec(SpiritHiveBlock::new);
    private static final String KEY = "insight.ctdmod.spirit_hive.";

    public SpiritHiveBlock(Properties properties) {
        super(properties);
    }

    @Override
    public MapCodec<BeehiveBlock> codec() {
        return CODEC;
    }

    @Override
    public BlockEntity newBlockEntity(BlockPos pos, BlockState state) {
        return new SpiritHiveEntity(pos, state);
    }

    @Override
    public <T extends BlockEntity> BlockEntityTicker<T> getTicker(Level level, BlockState state, BlockEntityType<T> type) {
        return level.isClientSide() ? null : createTickerHelper(type, CTDBlockEntities.SPIRIT_HIVE.get(), BeehiveBlockEntity::serverTick);
    }

    @Override
    protected ItemInteractionResult useItemOn(ItemStack stack, BlockState state, Level level, BlockPos pos, Player player, InteractionHand hand, BlockHitResult hit) {
        if (!stack.is(Items.GLASS_BOTTLE) || state.getValue(HONEY_LEVEL) < MAX_HONEY_LEVELS) {
            return super.useItemOn(stack, state, level, pos, player, hand, hit);
        }
        if (!level.isClientSide()) {
            level.playSound(null, pos, SoundEvents.BOTTLE_FILL, SoundSource.BLOCKS, 1, 1);
            player.setItemInHand(hand, ItemUtils.createFilledResult(stack, player, new ItemStack(CTDGarden.SPIRIT_HONEY.get()), false));
            if (CampfireBlock.isSmokeyPos(level, pos)) {
                resetHoneyLevel(level, state, pos);
            } else {
                releaseBeesAndResetHoneyLevel(level, state, pos, player, BeehiveBlockEntity.BeeReleaseStatus.EMERGENCY);
            }
        }
        return ItemInteractionResult.sidedSuccess(level.isClientSide());
    }

    @Override
    public void addInsight(InsightTooltip tooltip, InsightContext context) {
        int honey = context.level().getBlockState(context.pos()).getValue(HONEY_LEVEL);
        tooltip.status(Component.translatable(KEY + "honey", honey, MAX_HONEY_LEVELS));
        if (honey == MAX_HONEY_LEVELS) {
            tooltip.nextStep(Component.translatable(KEY + "ready"));
        }
    }
}
