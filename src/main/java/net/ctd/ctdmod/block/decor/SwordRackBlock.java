package net.ctd.ctdmod.block.decor;

import net.ctd.ctdmod.CTDMod;
import net.minecraft.core.BlockPos;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.tags.TagKey;
import net.minecraft.world.Containers;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.ItemInteractionResult;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.EntityBlock;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.BlockHitResult;

/** A lacquered stand with two tiers: a weapon in hand is laid on the tier looked at, anything else takes the weapon back. */
public class SwordRackBlock extends DecorBlock implements EntityBlock {
    public static final TagKey<Item> HOLDS = TagKey.create(Registries.ITEM, ResourceLocation.fromNamespaceAndPath(CTDMod.MODID, "sword_rack_holds"));
    /** Between the two tiers, in blocks. */
    private static final double MIDDLE = 9 / 16.;

    public SwordRackBlock(Properties properties) {
        super(properties, Ambience.NONE, new double[] {1, 0, 4, 15, 15, 13});
    }

    @Override
    protected ItemInteractionResult useItemOn(ItemStack stack, BlockState state, Level level, BlockPos pos, Player player,
            InteractionHand hand, BlockHitResult hit) {
        if (!stack.is(HOLDS) || !(level.getBlockEntity(pos) instanceof SwordRackEntity rack)) {
            return ItemInteractionResult.PASS_TO_DEFAULT_BLOCK_INTERACTION;
        }
        int tier = rack.nearest(tier(pos, hit), true);
        if (tier < 0) {
            return ItemInteractionResult.PASS_TO_DEFAULT_BLOCK_INTERACTION;
        }
        if (!level.isClientSide()) {
            rack.set(tier, stack.consumeAndReturn(1, player));
            level.playSound(null, pos, SoundEvents.ARMOR_EQUIP_IRON.value(), SoundSource.BLOCKS, .8F, .9F);
        }
        return ItemInteractionResult.sidedSuccess(level.isClientSide());
    }

    @Override
    protected InteractionResult useWithoutItem(BlockState state, Level level, BlockPos pos, Player player, BlockHitResult hit) {
        if (!(level.getBlockEntity(pos) instanceof SwordRackEntity rack)) {
            return InteractionResult.PASS;
        }
        int tier = rack.nearest(tier(pos, hit), false);
        if (tier < 0) {
            return InteractionResult.PASS;
        }
        if (!level.isClientSide()) {
            ItemStack weapon = rack.get(tier);
            rack.set(tier, ItemStack.EMPTY);
            if (player.getMainHandItem().isEmpty()) {
                player.setItemInHand(InteractionHand.MAIN_HAND, weapon);
            } else {
                player.getInventory().placeItemBackInInventory(weapon);
            }
            level.playSound(null, pos, SoundEvents.ARMOR_EQUIP_IRON.value(), SoundSource.BLOCKS, .8F, 1.3F);
        }
        return InteractionResult.sidedSuccess(level.isClientSide());
    }

    private static int tier(BlockPos pos, BlockHitResult hit) {
        return hit.getLocation().y - pos.getY() > MIDDLE ? 1 : 0;
    }

    @Override
    protected void onRemove(BlockState state, Level level, BlockPos pos, BlockState next, boolean moving) {
        if (!state.is(next.getBlock()) && level.getBlockEntity(pos) instanceof SwordRackEntity rack) {
            Containers.dropContents(level, pos, rack.weapons());
        }
        super.onRemove(state, level, pos, next, moving);
    }

    @Override
    public BlockEntity newBlockEntity(BlockPos pos, BlockState state) {
        return new SwordRackEntity(pos, state);
    }
}
