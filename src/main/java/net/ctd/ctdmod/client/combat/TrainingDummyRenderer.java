package net.ctd.ctdmod.client.combat;

import java.util.Locale;

import com.mojang.blaze3d.vertex.PoseStack;

import net.ctd.ctdmod.CTDMod;
import net.ctd.ctdmod.client.combat.anim.BentLimbs;
import net.ctd.ctdmod.client.combat.anim.BodyPose;
import net.ctd.ctdmod.client.combat.anim.CombatAnimator;
import net.ctd.ctdmod.combat.foe.TrainingDummy;
import net.minecraft.client.model.PlayerModel;
import net.minecraft.client.model.geom.ModelLayers;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.client.renderer.entity.LivingEntityRenderer;
import net.minecraft.client.renderer.entity.RenderLayerParent;
import net.minecraft.client.renderer.entity.layers.ItemInHandLayer;
import net.minecraft.client.renderer.entity.layers.RenderLayer;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;

/** A body of straw that moves as the players do. What it has just received is written over it. */
public final class TrainingDummyRenderer extends LivingEntityRenderer<TrainingDummy, PlayerModel<TrainingDummy>> {
    private static final ResourceLocation TEXTURE = ResourceLocation.fromNamespaceAndPath(CTDMod.MODID, "textures/entity/combat/training_dummy.png");
    private static final float SHADOW = 0.4f;
    private static final float SCALE = 0.9375f;
    /** From how far its name is read, in blocks. */
    private static final double READ = 12;

    public TrainingDummyRenderer(EntityRendererProvider.Context context) {
        super(context, new PlayerModel<>(context.bakeLayer(ModelLayers.PLAYER), false), SHADOW);
        addLayer(new Limbs(this));
        addLayer(new ItemInHandLayer<>(this, context.getItemInHandRenderer()));
    }

    @Override
    public ResourceLocation getTextureLocation(TrainingDummy dummy) {
        return TEXTURE;
    }

    @Override
    protected void scale(TrainingDummy dummy, PoseStack stack, float partialTick) {
        stack.scale(SCALE, SCALE, SCALE);
    }

    @Override
    protected boolean shouldShowName(TrainingDummy dummy) {
        return dummy.lastDamage() > 0 && entityRenderDispatcher.distanceToSqr(dummy) < READ * READ;
    }

    @Override
    protected void renderNameTag(TrainingDummy dummy, Component name, PoseStack stack, MultiBufferSource buffers, int light, float partialTick) {
        Component text = Component.translatable("combat.ctdmod.dummy.damage", String.format(Locale.ROOT, "%.1f", dummy.lastDamage()));
        super.renderNameTag(dummy, text, stack, buffers, light, partialTick);
    }

    /** Elbows and knees, while it fights. */
    private static final class Limbs extends RenderLayer<TrainingDummy, PlayerModel<TrainingDummy>> {
        private final BentLimbs limbs = new BentLimbs(false);

        private Limbs(RenderLayerParent<TrainingDummy, PlayerModel<TrainingDummy>> parent) {
            super(parent);
        }

        @Override
        public void render(PoseStack stack, MultiBufferSource buffers, int light, TrainingDummy dummy, float limbSwing, float limbSwingAmount, float partialTick, float age,
                float headYaw, float headPitch) {
            BodyPose pose = CombatAnimator.shown(dummy);
            if (pose != null) {
                limbs.skin(getParentModel(), pose, stack, buffers.getBuffer(RenderType.entityCutoutNoCull(TEXTURE)), light, getOverlayCoords(dummy, 0));
            }
        }
    }
}
