package net.ctd.ctdmod.formation.build;

import java.util.function.Predicate;

import net.ctd.ctdmod.core.definition.CTDBlocks;
import net.ctd.ctdmod.formation.FormationSupport;
import net.ctd.ctdmod.formation.RuneDrawing;
import net.ctd.ctdmod.items.formation.RuneBrushItem;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.util.StringRepresentable;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.item.ItemStack;

/** What the corners of each {@link FormationSupport} are placed with, taken from an inventory. */
enum CornerSupply implements StringRepresentable {
    FLAGS("flags", stack -> stack.is(CTDBlocks.FORMATION_FLAG.block().asItem())) {
        @Override
        void use(ItemStack source, ServerPlayer player, BlockPos corner) {
            source.consume(1, player);
            player.level().playSound(null, corner, SoundEvents.WOOD_PLACE, SoundSource.BLOCKS, 1f, 1f);
        }
    },
    BRUSH("brush", stack -> stack.getItem() instanceof RuneBrushItem) {
        @Override
        void use(ItemStack source, ServerPlayer player, BlockPos corner) {
            source.hurtAndBreak(1, player.serverLevel(), player, broken -> {});
            RuneDrawing.showDrawn(player.level(), corner);
        }
    };

    private final String name;
    private final Predicate<ItemStack> isSource;

    CornerSupply(String name, Predicate<ItemStack> isSource) {
        this.name = name;
        this.isSource = isSource;
    }

    static CornerSupply of(FormationSupport support) {
        return switch (support) {
            case FLAGS -> FLAGS;
            case RUNES -> BRUSH;
        };
    }

    /** What a player has to place a corner, in their hands first, or an empty stack. */
    ItemStack find(ServerPlayer player) {
        if (isSource.test(player.getMainHandItem())) {
            return player.getMainHandItem();
        }
        Inventory inventory = player.getInventory();
        for (int slot = 0; slot < inventory.getContainerSize(); slot++) {
            if (isSource.test(inventory.getItem(slot))) {
                return inventory.getItem(slot);
            }
        }
        return ItemStack.EMPTY;
    }

    /** Pays for a corner that was just placed. */
    abstract void use(ItemStack source, ServerPlayer player, BlockPos corner);

    @Override
    public String getSerializedName() {
        return name;
    }
}
