package net.ctd.ctdmod.client.combat;

import com.mojang.blaze3d.vertex.PoseStack;

import net.ctd.ctdmod.CTDMod;
import net.ctd.ctdmod.client.combat.anim.BentLimbs;
import net.ctd.ctdmod.client.combat.anim.BodyPose;
import net.ctd.ctdmod.client.combat.anim.CombatAnimator;
import net.ctd.ctdmod.combat.Fighter;
import net.ctd.ctdmod.combat.foe.TrainingDummy;
import net.minecraft.ChatFormatting;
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
import net.minecraft.network.chat.MutableComponent;
import net.minecraft.resources.ResourceLocation;

/** A body of straw that moves as the players do. Its name tells its posture and what it has just received. */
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
        return entityRenderDispatcher.distanceToSqr(dummy) < READ * READ;
    }

    @Override
    protected void renderNameTag(TrainingDummy dummy, Component name, PoseStack stack, MultiBufferSource buffers, int light, float partialTick) {
        float posture = Fighter.of(dummy).posture().value();
        MutableComponent text = posture <= 0 ? Component.translatable("combat.ctdmod.dummy.broken").withStyle(ChatFormatting.RED)
                : Component.translatable("combat.ctdmod.dummy.posture", Math.round(posture));
        if (dummy.lastDamage() > 0) {
            text.append(" · ").append(Component.translatable("combat.ctdmod.dummy.damage", String.format(java.util.Locale.ROOT, "%.1f", dummy.lastDamage())));
        }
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
