package net.ctd.ctdmod.blockentity.component;

import java.util.function.UnaryOperator;

import net.ctd.ctdmod.CTDMod;
import net.minecraft.core.BlockPos;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;

/**
 * Lets a block pull in the items dropped on it (thrown by a player, dropped by a dispenser...),
 * like Create's basin. Event-driven: nothing runs while no item lies on the block.
 * <ul>
 * <li>the block entity implements {@link Receiver};</li>
 * <li>the block calls {@link #onEntityFallOn} from {@code Block.updateEntityAfterFallOn};</li>
 * <li>items the block throws out are made with {@link #eject}, so they are not pulled back in.</li>
 * </ul>
 */
public final class DroppedItemIntake {
    /** Marks item entities ejected by a block, so that they are not pulled back in at once. */
    public static final String EJECTED_TAG = CTDMod.MODID + ":ejected";

    /** A block entity that accepts dropped items. */
    public interface Receiver {
        /**
         * Inserts a stack.
         *
         * @return what did not fit
         */
        ItemStack receiveDroppedItem(ItemStack stack);
    }

    private DroppedItemIntake() {
    }

    /** To call from {@code Block.updateEntityAfterFallOn}, after {@code super}. */
    public static void onEntityFallOn(Block block, BlockGetter level, Entity entity) {
        if (!(entity instanceof ItemEntity item) || entity.level().isClientSide()) {
            return;
        }
        // An item resting on a block lower than a full cube is inside the block's space
        BlockPos pos = entity.blockPosition();
        if (level.getBlockState(pos).is(block) && level.getBlockEntity(pos) instanceof Receiver receiver) {
            absorb(item, receiver::receiveDroppedItem);
        }
    }

    /**
     * Inserts the entity's stack; what fits leaves the entity, which disappears when empty.
     *
     * @param insert inserts a stack and returns what did not fit
     */
    public static void absorb(ItemEntity entity, UnaryOperator<ItemStack> insert) {
        if (!entity.isAlive() || entity.getItem().isEmpty() || entity.getPersistentData().getBoolean(EJECTED_TAG)) {
            return;
        }
        ItemStack stack = entity.getItem();
        ItemStack remainder = insert.apply(stack.copy());
        if (remainder.getCount() == stack.getCount()) {
            return; // Nothing fitted
        }
        if (remainder.isEmpty()) {
            entity.discard();
        } else {
            entity.setItem(remainder);
        }
    }

    /** Throws a stack out of the block, on top of it, marked so that it is not pulled back in. */
    public static void eject(Level level, BlockPos pos, ItemStack stack) {
        if (stack.isEmpty()) {
            return;
        }
        ItemEntity entity = new ItemEntity(level, pos.getX() + 0.5, pos.getY() + 1.0, pos.getZ() + 0.5, stack);
        entity.getPersistentData().putBoolean(EJECTED_TAG, true);
        level.addFreshEntity(entity);
    }
}
