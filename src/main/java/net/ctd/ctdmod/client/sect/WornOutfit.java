package net.ctd.ctdmod.client.sect;

import java.util.OptionalInt;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;

import net.ctd.ctdmod.client.vfx.SkinHair;
import net.ctd.ctdmod.sect.outfit.OutfitItem;
import net.minecraft.client.Minecraft;
import net.minecraft.client.model.HumanoidModel;
import net.minecraft.client.model.Model;
import net.minecraft.client.player.AbstractClientPlayer;
import net.minecraft.client.renderer.BlockEntityWithoutLevelRenderer;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.core.component.DataComponents;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.item.ItemStack;
import net.neoforged.neoforge.client.extensions.common.IClientItemExtensions;

/** How pieces of outfits are shown: in volume on whoever wears them, as any armour, and in volume in the inventory. */
public final class WornOutfit implements IClientItemExtensions {
    private OutfitIcon icon;
    /** That of who is being drawn, for all their pieces, once one of them has asked for it. */
    private static OutfitPose current;
    private static boolean isDrawing;

    @Override
    public Model getGenericArmorModel(LivingEntity wearer, ItemStack stack, EquipmentSlot slot, HumanoidModel<?> original) {
        ResourceLocation outfit = OutfitItem.outfit(stack);
        OutfitPiece piece = outfit == null ? null : OutfitModel.of(outfit).map(model -> model.piece(slot)).orElse(null);
        return new Worn(piece, outfit, pose(wearer, original), wearer instanceof AbstractClientPlayer player ? SkinHair.of(player.getSkin().texture()) : OptionalInt.empty(),
                !stack.hasFoil() && !stack.has(DataComponents.TRIM));
    }

    private static OutfitPose pose(LivingEntity wearer, HumanoidModel<?> original) {
        if (!isDrawing) {
            return OutfitPose.of(wearer, original);
        }
        if (current == null) {
            current = OutfitPose.of(wearer, original);
        }
        return current;
    }

    /** All the pieces of someone are about to be drawn, or have been. */
    public static void startOrEnd(boolean starts) {
        isDrawing = starts;
        current = null;
    }

    @Override
    public BlockEntityWithoutLevelRenderer getCustomRenderer() {
        if (icon == null) {
            icon = new OutfitIcon();
        }
        return icon;
    }

    /** Draws a piece without asking for a buffer, that would send at once all that was drawn before it. Answers whether it did. */
    public static boolean draw(Model model, PoseStack stack, MultiBufferSource buffers, int light, int overlay, int color) {
        return model instanceof Worn worn && worn.queue(stack, buffers, light, overlay, color);
    }

    /** Lives as long as one piece is being drawn. */
    private static final class Worn extends Model {
        private final OutfitPiece piece;
        private final ResourceLocation outfit;
        private final OutfitPose pose;
        private final OptionalInt hair;
        /** Whether nothing has to be drawn right over it: a glint would not be at the very same place. */
        private final boolean isAlone;

        private Worn(OutfitPiece piece, ResourceLocation outfit, OutfitPose pose, OptionalInt hair, boolean isAlone) {
            super(RenderType::armorCutoutNoCull);
            this.piece = piece;
            this.outfit = outfit;
            this.pose = pose;
            this.hair = hair;
            this.isAlone = isAlone;
        }

        private boolean queue(PoseStack stack, MultiBufferSource buffers, int light, int overlay, int color) {
            if (piece == null) {
                return true;
            }
            ResourceLocation texture = OutfitItem.texture(outfit);
            if (!isAlone || !OutfitQueue.takes(buffers) || !piece.queue(stack, texture, pose, light, overlay, color, hair)) {
                return false;
            }
            piece.drawInked(stack, buffers, texture, pose, light, overlay);
            return true;
        }

        @Override
        public void renderToBuffer(PoseStack stack, VertexConsumer out, int light, int overlay, int color) {
            if (piece != null) {
                piece.draw(stack, out, pose, light, overlay, color, hair);
                piece.drawInked(stack, Minecraft.getInstance().renderBuffers().bufferSource(), OutfitItem.texture(outfit), pose, light, overlay);
            }
        }
    }
}
