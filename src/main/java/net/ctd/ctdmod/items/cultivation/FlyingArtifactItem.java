package net.ctd.ctdmod.items.cultivation;

import net.ctd.ctdmod.core.definition.CTDDataComponents;
import net.ctd.ctdmod.cultivation.flight.ArtifactKeeping;
import net.ctd.ctdmod.cultivation.flight.FlyingArtifact;
import net.ctd.ctdmod.items.CTDBaseItem;
import net.ctd.ctdmod.items.GradedItemStack;
import net.ctd.ctdmod.items.ItemGrade;
import net.minecraft.core.BlockPos;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.item.CreativeModeTab;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.context.UseOnContext;
import net.minecraft.world.level.Level;

/** Something to fly on, in every grade: see {@link FlyingArtifact}. It is no weapon. */
public class FlyingArtifactItem extends CTDBaseItem {
    public FlyingArtifactItem(Properties properties) {
        super(properties.stacksTo(1).component(CTDDataComponents.GRADE, ItemGrade.min().level()));
    }

    @Override
    public Component getName(ItemStack stack) {
        return super.getName(stack).copy().withStyle(ItemGrade.fromLevel(GradedItemStack.getGradeFromStack(stack)).color());
    }

    @Override
    public void addToMainCreativeTab(CreativeModeTab.ItemDisplayParameters parameters, CreativeModeTab.Output output) {
        for (ItemGrade grade : ItemGrade.values()) {
            output.accept(GradedItemStack.createFromStack(new ItemStack(this), grade.level()).getStack());
        }
    }

    /** Puts it there, for its owner to ride. */
    @Override
    public InteractionResult useOn(UseOnContext context) {
        Level level = context.getLevel();
        BlockPos at = context.getClickedPos().relative(context.getClickedFace());
        if (!level.getBlockState(at).getCollisionShape(level, at).isEmpty()) {
            return InteractionResult.FAIL;
        }
        if (context.getPlayer() instanceof ServerPlayer owner) {
            ArtifactKeeping.place(owner, context.getItemInHand(), at.getBottomCenter());
        }
        return InteractionResult.sidedSuccess(level.isClientSide);
    }
}
