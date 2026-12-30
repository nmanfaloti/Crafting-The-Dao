package net.ctd.ctdmod.client.skill;

import com.mojang.blaze3d.vertex.PoseStack;
import net.ctd.ctdmod.CTDMod;
import net.ctd.ctdmod.client.combat.anim.BodyPose;
import net.ctd.ctdmod.client.combat.anim.CombatAnimator;
import net.ctd.ctdmod.data.CTDAttachments;
import net.minecraft.client.model.PlayerModel;
import net.minecraft.client.player.AbstractClientPlayer;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.entity.RenderLayerParent;
import net.minecraft.client.renderer.entity.layers.RenderLayer;
import net.minecraft.client.renderer.entity.player.PlayerRenderer;
import net.minecraft.client.resources.PlayerSkin;
import net.minecraft.util.Mth;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.client.event.EntityRenderersEvent;
import org.joml.Matrix4f;
import org.joml.Vector3f;

/** The sleeve of someone as the others see it: the great one while it is open, and a cuff of night with its stars as long as it holds someone. */
@EventBusSubscriber(modid = CTDMod.MODID, bus = EventBusSubscriber.Bus.MOD, value = Dist.CLIENT)
public final class SleeveLayer extends RenderLayer<AbstractClientPlayer, PlayerModel<AbstractClientPlayer>> {
    private static final float MODEL_SCALE = 0.9375f;
    private static final float MODEL_TOP = 1.501f;
    private static final float PIXEL = 1 / 16f;
    /** Of the arm of the model: its elbow and its fist, from the shoulder, and its middle. */
    private static final float ELBOW = 4 * PIXEL;
    private static final float FIST = 9 * PIXEL;
    private static final float MIDDLE = 1 * PIXEL;
    private static final float SLIM_MIDDLE = 0.5f * PIXEL;
    /** Of the cuff: how wide it is at its two ends, and where they are between the elbow and the fist. */
    private static final float THIN = 3.0f * PIXEL;
    private static final float THICK = 3.6f * PIXEL;
    private static final float FROM = 0.04f;
    private static final float TO = 0.80f;
    private static final int STARS = 14;
    private static final int PALE = 0xF2F7FF;
    /** How much of the sky is seen in a block of the mouth. */
    private static final float ZOOM = 0.9f;
    /** From the directions of a {@link SleeveShape} to those of a model. */
    private static final Matrix4f TO_MODEL = new Matrix4f(-1 / MODEL_SCALE, 0, 0, 0, 0, 0, -1 / MODEL_SCALE, 0, 0, -1 / MODEL_SCALE, 0, 0, 0, MODEL_TOP, 0, 1);
    private static final Matrix4f FROM_MODEL = new Matrix4f(TO_MODEL).invert();

    private final boolean slim;

    private SleeveLayer(RenderLayerParent<AbstractClientPlayer, PlayerModel<AbstractClientPlayer>> parent, boolean slim) {
        super(parent);
        this.slim = slim;
    }

    @SubscribeEvent
    static void onAddLayers(EntityRenderersEvent.AddLayers event) {
        for (PlayerSkin.Model shape : event.getSkins()) {
            if (event.getSkin(shape) instanceof PlayerRenderer renderer) {
                renderer.addLayer(new SleeveLayer(renderer, shape == PlayerSkin.Model.SLIM));
            }
        }
    }

    @Override
    public void render(PoseStack stack, MultiBufferSource buffers, int light, AbstractClientPlayer player, float limbSwing, float limbSwingAmount, float partialTick, float age,
            float headYaw, float headPitch) {
        SleeveOpening opening = SleeveOpening.of(player);
        boolean open = opening != null && opening.isSeen(partialTick);
        if (player.isInvisible() || !open && !player.hasData(CTDAttachments.SLEEVE_FULL)) {
            return;
        }
        BodyPose pose = CombatAnimator.shown(player);
        Vector3f elbow;
        Vector3f fist;
        if (pose != null) {
            elbow = pose.elbowAt(Hands.RIGHT, slim);
            fist = pose.fistAt(Hands.RIGHT, slim);
        } else {
            PoseStack arm = new PoseStack();
            getParentModel().rightArm.translateAndRotate(arm);
            float middle = slim ? SLIM_MIDDLE : MIDDLE;
            elbow = arm.last().pose().transformPosition(new Vector3f(-middle, ELBOW, 0));
            fist = arm.last().pose().transformPosition(new Vector3f(-middle, FIST, 0));
        }
        if (open) {
            Matrix4f frame = new Matrix4f(stack.last().pose()).mul(TO_MODEL);
            SleeveShape shape = opening.onArm(FROM_MODEL.transformPosition(elbow), FROM_MODEL.transformPosition(fist), partialTick);
            opening.draw(shape, frame, buffers, light, ZOOM, partialTick);
            opening.drawVeil(shape, frame, buffers, partialTick);
        } else {
            cuff(new Matrix4f(stack.last().pose()), buffers, light, elbow, fist, player.tickCount + partialTick);
        }
    }

    /** @param frame from where the elbow and the fist are told to the camera */
    static void cuff(Matrix4f frame, MultiBufferSource buffers, int light, Vector3f elbow, Vector3f fist, float now) {
        Vector3f from = new Vector3f(elbow).lerp(fist, FROM);
        Vector3f to = new Vector3f(elbow).lerp(fist, TO);
        new SleevePaint(frame, buffers, light).cuff(from, to, THIN, THICK);
        StarInk ink = new StarInk(frame, buffers);
        Vector3f eye = new Matrix4f(frame).invert().transformPosition(new Vector3f());
        Vector3f[] plane = SleevePaint.plane(from, to);
        for (int i = 0; i < STARS; i++) {
            float angle = Mth.TWO_PI * Mth.frac(i * 0.618f);
            float along = 0.10f + 0.64f * Mth.frac(i * 0.379f + 0.2f);
            Vector3f away = new Vector3f(plane[0]).mul(Mth.cos(angle)).fma(Mth.sin(angle), plane[1]);
            Vector3f at = new Vector3f(from).lerp(to, along).fma(Mth.lerp(along, THIN, THICK) + 0.01f, away);
            // those behind the arm are not seen
            if (away.dot(new Vector3f(eye).sub(at)) > 0) {
                float size = PIXEL * (i % 4 == 0 ? 0.62f : 0.32f) * (0.75f + 0.25f * Mth.sin(0.21f * now + 2.4f * i));
                ink.star(at, ink.facing(at), 4, size, 0, 0, 1, PALE, 1);
            }
        }
    }
}
