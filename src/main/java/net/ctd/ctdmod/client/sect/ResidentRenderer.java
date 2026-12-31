package net.ctd.ctdmod.client.sect;

import com.mojang.blaze3d.vertex.PoseStack;

import net.ctd.ctdmod.data.CTDAttachments;
import net.ctd.ctdmod.sect.outfit.OutfitItem;
import net.ctd.ctdmod.village.murim.folk.Resident;
import net.minecraft.client.model.PlayerModel;
import net.minecraft.client.model.geom.ModelLayers;
import net.minecraft.client.model.geom.ModelPart;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.client.renderer.entity.LivingEntityRenderer;
import net.minecraft.client.renderer.entity.RenderLayerParent;
import net.minecraft.client.renderer.entity.VillagerRenderer;
import net.minecraft.client.renderer.entity.layers.ItemInHandLayer;
import net.minecraft.client.renderer.entity.layers.RenderLayer;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.npc.Villager;

/** Villagers as the game draws them, but for those of the murim: they have the body of a player, and the clothes of their trade. */
public final class ResidentRenderer extends VillagerRenderer {
    private final Murim murim;

    public ResidentRenderer(EntityRendererProvider.Context context) {
        super(context);
        murim = new Murim(context);
    }

    @Override
    public void render(Villager one, float turn, float partialTick, PoseStack stack, MultiBufferSource buffers, int light) {
        if (one.hasData(CTDAttachments.RESIDENT)) {
            murim.render(one, turn, partialTick, stack, buffers, light);
        } else {
            super.render(one, turn, partialTick, stack, buffers, light);
        }
    }

    private static final class Murim extends LivingEntityRenderer<Villager, PlayerModel<Villager>> {
        private static final float SHADOW = 0.4f;
        private static final float SCALE = 0.9375f;
        private static final float CHILD = 0.6f;

        private Murim(EntityRendererProvider.Context context) {
            super(context, new Body(context.bakeLayer(ModelLayers.PLAYER)), SHADOW);
            addLayer(new Clothes(this));
            addLayer(new ItemInHandLayer<>(this, context.getItemInHandRenderer()));
        }

        @Override
        public ResourceLocation getTextureLocation(Villager one) {
            return SectMemberLayer.skin(Wardrobe.head(one.getData(CTDAttachments.RESIDENT)));
        }

        @Override
        protected void scale(Villager one, PoseStack stack, float partialTick) {
            float scale = one.isBaby() ? CHILD : SCALE;
            stack.scale(scale, scale, scale);
        }

        @Override
        protected float getShadowRadius(Villager one) {
            return super.getShadowRadius(one) * (one.isBaby() ? CHILD : 1);
        }

        /** Nobody tells their name. */
        @Override
        protected boolean shouldShowName(Villager one) {
            return super.shouldShowName(one) && (one.shouldShowName() || one.hasCustomName() && one == entityRenderDispatcher.crosshairPickEntity);
        }
    }

    /** A child is a smaller body with a bigger head: that of the game moves the parts in a way clothes do not follow. */
    private static final class Body extends PlayerModel<Villager> {
        private static final float HEAD = 1.3f;

        private Body(ModelPart root) {
            super(root, false);
        }

        @Override
        public void setupAnim(Villager one, float swing, float swingAmount, float age, float yaw, float pitch) {
            young = false;
            super.setupAnim(one, swing, swingAmount, age, yaw, pitch);
            float size = one.isBaby() ? HEAD : 1;
            head.xScale = head.yScale = head.zScale = size;
            hat.copyFrom(head);
        }
    }

    private static final class Clothes extends RenderLayer<Villager, PlayerModel<Villager>> {
        private Clothes(RenderLayerParent<Villager, PlayerModel<Villager>> parent) {
            super(parent);
        }

        @Override
        public void render(PoseStack stack, MultiBufferSource buffers, int light, Villager one, float swing, float swingAmount, float partialTick, float age, float yaw, float pitch) {
            if (one.isInvisible()) {
                return;
            }
            Resident who = one.getData(CTDAttachments.RESIDENT);
            ResourceLocation clothes = Wardrobe.clothes(one, who);
            ResourceLocation head = Wardrobe.head(who);
            OutfitPose pose = OutfitPose.of(one, getParentModel());
            int overlay = getOverlayCoords(one, 0);
            boolean hasHat = OutfitModel.of(clothes).filter(model -> model.piece(EquipmentSlot.HEAD) != null).isPresent();
            OutfitModel.of(clothes).ifPresent(model -> model.pieces().forEach(piece -> piece.draw(stack, buffers.getBuffer(RenderType.entityCutoutNoCull(OutfitItem.texture(clothes))), pose, light, overlay, -1)));
            OutfitModel.of(head).ifPresent(model -> {
                var out = buffers.getBuffer(RenderType.entityCutoutNoCull(OutfitItem.texture(head)));
                if (model.person() != null) {
                    model.person().draw(stack, out, pose, light, overlay, -1);
                }
                if (!hasHat && model.piece(EquipmentSlot.HEAD) != null) {
                    model.piece(EquipmentSlot.HEAD).draw(stack, out, pose, light, overlay, -1);
                }
            });
        }

        private static int getOverlayCoords(Villager one, float white) {
            return LivingEntityRenderer.getOverlayCoords(one, white);
        }
    }
}
