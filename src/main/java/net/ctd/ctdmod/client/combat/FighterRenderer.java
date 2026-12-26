package net.ctd.ctdmod.client.combat;

import com.mojang.blaze3d.vertex.PoseStack;

import net.ctd.ctdmod.client.combat.anim.BentLimbs;
import net.ctd.ctdmod.client.combat.anim.BodyPose;
import net.ctd.ctdmod.client.combat.anim.CombatAnimator;
import net.ctd.ctdmod.client.combat.anim.CombatBodyLayer;
import net.minecraft.client.model.PlayerModel;
import net.minecraft.client.model.geom.ModelLayers;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.client.renderer.entity.LivingEntityRenderer;
import net.minecraft.client.renderer.entity.RenderLayerParent;
import net.minecraft.client.renderer.entity.layers.ItemInHandLayer;
import net.minecraft.client.renderer.entity.layers.RenderLayer;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.entity.LivingEntity;

/** A creature with the body of a player, that moves as they do in a fight. */
public class FighterRenderer<T extends LivingEntity> extends LivingEntityRenderer<T, PlayerModel<T>> {
    /** The skin of one of them. */
    public interface Skin<T> {
        ResourceLocation of(T entity);
    }

    private static final float SHADOW = 0.4f;
    private static final float SCALE = 0.9375f;

    private final Skin<T> skin;

    public FighterRenderer(EntityRendererProvider.Context context, Skin<T> skin) {
        super(context, new PlayerModel<>(context.bakeLayer(ModelLayers.PLAYER), false), SHADOW);
        this.skin = skin;
        addLayer(new Limbs(this));
        addLayer(new ScabbardLayer<>(this, false));
        addLayer(new ItemInHandLayer<>(this, context.getItemInHandRenderer()));
    }

    @Override
    public ResourceLocation getTextureLocation(T entity) {
        return skin.of(entity);
    }

    @Override
    protected void scale(T entity, PoseStack stack, float partialTick) {
        stack.scale(SCALE, SCALE, SCALE);
    }

    @Override
    protected boolean shouldShowName(T entity) {
        return super.shouldShowName(entity) && (entity.shouldShowName() || entity.hasCustomName() && entity == entityRenderDispatcher.crosshairPickEntity);
    }

    /** Elbows and knees, while it fights, and the other glove. */
    private final class Limbs extends RenderLayer<T, PlayerModel<T>> {
        private final BentLimbs limbs = new BentLimbs(false);

        private Limbs(RenderLayerParent<T, PlayerModel<T>> parent) {
            super(parent);
        }

        @Override
        public void render(PoseStack stack, MultiBufferSource buffers, int light, T entity, float limbSwing, float limbSwingAmount, float partialTick, float age,
                float headYaw, float headPitch) {
            BodyPose pose = CombatAnimator.shown(entity);
            CombatBodyLayer.otherGlove(stack, buffers, light, entity, getParentModel(), pose, false);
            if (pose != null && !entity.isInvisible()) {
                int overlay = getOverlayCoords(entity, 0);
                limbs.skin(getParentModel(), pose, stack, buffers.getBuffer(RenderType.entityCutoutNoCull(getTextureLocation(entity))), light, overlay);
                limbs.clothes(getParentModel(), pose, stack, buffers.getBuffer(RenderType.entityCutoutNoCull(getTextureLocation(entity))), light, overlay, part -> true);
            }
        }
    }
}
