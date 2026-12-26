package net.ctd.ctdmod.client.combat.anim;

import java.util.HashMap;
import java.util.Map;

import org.jetbrains.annotations.Nullable;
import org.joml.Matrix4f;
import org.joml.Quaternionf;
import org.joml.Vector3f;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.math.Axis;

import net.ctd.ctdmod.CTDMod;
import net.ctd.ctdmod.client.skill.SoulBannerModel;
import net.ctd.ctdmod.client.skill.SoulBannerRenderer;
import net.ctd.ctdmod.skill.SoulBannerItem;
import net.ctd.ctdmod.skill.effect.PlantedBanner;
import net.minecraft.client.Minecraft;
import net.minecraft.client.player.AbstractClientPlayer;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.client.resources.PlayerSkin;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.Entity;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.EventPriority;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.client.event.ClientTickEvent;
import net.neoforged.neoforge.client.event.RenderHandEvent;
import net.neoforged.neoforge.client.event.RenderPlayerEvent;

/** Whoever raises a soul banner holds its pole in both hands, plants it, then points at who its souls go to. */
@EventBusSubscriber(modid = CTDMod.MODID, value = Dist.CLIENT)
public final class BannerBearer {
    private static final float MODEL_SCALE = 0.9375f;
    private static final float MODEL_TOP = 1.501f;
    /** Ticks into the gesture when it is up, begins to fall, and is in the ground. */
    private static final float UP = 6;
    private static final float FALLS = 6.4f;
    private static final float DOWN = 8;
    /** Ticks after that when two fingers are out, and are not any more. */
    private static final float POINTS = 3;
    private static final float POINTED = 10;
    /** What there is of the pole under the left hand at first, and once it is up, in blocks. */
    private static final float LOW = 0.55f;
    private static final float HIGH = 1.0f;
    private static final float SUNK = 0.12f;
    /** How much the pole follows the line of the hands. */
    private static final float FOLLOWS = 0.3f;
    /** Where the cloth faces, from where the body does, in degrees. */
    private static final float TURNED = -75;

    /** Before the eyes, in blocks: the foot of the pole, how it stands, and where its cloth faces. */
    private static final Vector3f SEEN = new Vector3f(-1.06f, -1.55f, -0.80f);
    private static final Vector3f SEEN_WAY = new Vector3f(-0.10f, 1, -0.10f).normalize();
    private static final float SEEN_TURN = -110;
    /** It comes from this much lower, and goes down by this much. */
    private static final float SEEN_FROM = 1.2f;
    private static final float SEEN_FALL = 0.25f;
    /** The hands on the pole, from its foot, and their elbows. */
    private static final float[] SEEN_HANDS = {1.06f, 0.80f};
    private static final Vector3f[] SEEN_ELBOWS = {new Vector3f(0.55f, -0.70f, -0.10f), new Vector3f(-0.75f, -0.75f, -0.10f)};
    /** The right one when it points. */
    private static final Vector3f POINTING = new Vector3f(0.46f, -0.44f, -0.84f);
    private static final Vector3f POINTING_ELBOW = new Vector3f(0.80f, -0.72f, -0.12f);
    private static final Vector3f THUMB = new Vector3f(-0.6f, 1, 0);
    private static final int[] SIDES = {FirstPersonFight.RIGHT, FirstPersonFight.LEFT};

    /** The last banner of each player. */
    private static final Map<Integer, PlantedBanner> BANNERS = new HashMap<>();
    private static boolean drawingOne;

    private BannerBearer() {
    }

    /** At each tick of a banner. */
    public static void bears(PlantedBanner banner) {
        PlantedBanner known = BANNERS.get(banner.owner());
        if (known == null || known.tickCount >= banner.tickCount) {
            BANNERS.put(banner.owner(), banner);
        }
    }

    /** Whether the player being drawn has their banner out: what they have in their hand is not there. */
    public static boolean isDrawingOne() {
        return drawingOne;
    }

    @Nullable
    private static PlantedBanner of(Entity player) {
        PlantedBanner banner = BANNERS.isEmpty() ? null : BANNERS.get(player.getId());
        return banner == null || banner.isRemoved() ? null : banner;
    }

    @SubscribeEvent
    static void onTick(ClientTickEvent.Post event) {
        BANNERS.values().removeIf(banner -> banner.isRemoved() || banner.level() != Minecraft.getInstance().level);
    }

    // ------------------------------------------------------------------ for the others

    @SubscribeEvent
    static void beforePlayer(RenderPlayerEvent.Pre event) {
        drawingOne = of(event.getEntity()) != null;
    }

    @SubscribeEvent
    static void onPlayer(RenderPlayerEvent.Post event) {
        drawingOne = false;
        PlantedBanner banner = of(event.getEntity());
        BodyPose pose = banner == null || event.getEntity().isInvisible() ? null : CombatAnimator.shown(event.getEntity());
        if (pose == null || !(event.getEntity() instanceof AbstractClientPlayer player)) {
            return;
        }
        float since = banner.since() + event.getPartialTick();
        if (banner.state() == PlantedBanner.State.RAISED) {
            raise(event, player, pose, banner, since);
        } else if (banner.state() == PlantedBanner.State.PLANTED && since > POINTS && since < POINTED) {
            SwordGuide.draw(event, player, pose);
        }
    }

    private static void raise(RenderPlayerEvent.Post event, AbstractClientPlayer player, BodyPose pose, PlantedBanner banner, float since) {
        boolean slim = player.getSkin().model() == PlayerSkin.Model.SLIM;
        float yaw = Mth.rotLerp(event.getPartialTick(), player.yBodyRotO, player.yBodyRot);
        Matrix4f body = new Matrix4f().rotateY((180 - yaw) * Mth.DEG_TO_RAD).scale(-MODEL_SCALE, -MODEL_SCALE, MODEL_SCALE).translate(0, -MODEL_TOP, 0);
        Vector3f left = body.transformPosition(pose.fistAt(FirstPersonFight.LEFT, slim));
        Vector3f right = body.transformPosition(pose.fistAt(FirstPersonFight.RIGHT, slim));
        float falls = (float) Mth.smoothstep(Mth.clamp((since - FALLS) / (DOWN - FALLS), 0, 1));
        Vector3f way = new Vector3f(right).sub(left).normalize().mul(FOLLOWS * (1 - falls)).add(0, 1 - FOLLOWS, 0).normalize();
        float low = Mth.lerp(falls, Mth.lerp((float) Mth.smoothstep(Math.min(1, since / UP)), LOW, HIGH), left.y + SUNK);
        PoseStack stack = event.getPoseStack();
        stack.pushPose();
        stand(stack, new Vector3f(left).fma(-low, way), way, -(yaw + TURNED));
        SoulBannerModel.draw(stack, event.getMultiBufferSource(), event.getPackedLight(), OverlayTexture.NO_OVERLAY, banner.souls(), SoulBannerRenderer.time(), 1);
        stack.popPose();
    }

    private static void stand(PoseStack stack, Vector3f foot, Vector3f way, float turn) {
        stack.translate(foot.x, foot.y, foot.z);
        stack.mulPose(new Quaternionf().rotationTo(new Vector3f(0, 1, 0), way));
        stack.mulPose(Axis.YP.rotationDegrees(turn));
    }

    // ------------------------------------------------------------------ through their own eyes

    /** After the gesture, the hand that held the banner is empty as long as it stands. */
    @SubscribeEvent(priority = EventPriority.HIGHEST)
    static void onRenderHand(RenderHandEvent event) {
        LocalPlayer player = Minecraft.getInstance().player;
        PlantedBanner banner = player == null || !(event.getItemStack().getItem() instanceof SoulBannerItem) ? null : of(player);
        if (banner != null && banner.state() != PlantedBanner.State.RAISED && banner.since() > POINTED) {
            event.setCanceled(true);
        }
    }

    /**
     * The hands of a player who has a banner to plant, at the sides of the view: the target stays in sight.
     *
     * @param stack before the eyes, already lowered when the gesture begins or ends
     * @return false if they do something else
     */
    static boolean drawHands(RenderHandEvent event, LocalPlayer player, PoseStack stack, float partialTick) {
        PlantedBanner banner = of(player);
        if (banner == null || banner.state() == PlantedBanner.State.LEAVES || banner.state() == PlantedBanner.State.PLANTED && banner.since() > 2 * POINTED) {
            return false;
        }
        float since = banner.since() + partialTick;
        boolean raised = banner.state() == PlantedBanner.State.RAISED;
        float up = raised ? (float) Mth.smoothstep(Math.min(1, since / UP)) : 1;
        float falls = raised ? Mth.clamp((since - FALLS) / (DOWN - FALLS), 0, 1) : 1;
        float points = raised ? 0 : (float) Mth.smoothstep(Math.min(1, since / POINTS));
        Vector3f foot = new Vector3f(SEEN).add(0, -SEEN_FROM * (1 - up) - SEEN_FALL * falls, 0);
        if (raised) {
            stack.pushPose();
            stand(stack, foot, SEEN_WAY, SEEN_TURN);
            SoulBannerModel.draw(stack, event.getMultiBufferSource(), event.getPackedLight(), OverlayTexture.NO_OVERLAY, banner.souls(), SoulBannerRenderer.time(), 1);
            stack.popPose();
        }
        for (int i = 0; i < SIDES.length; i++) {
            int side = SIDES[i];
            Vector3f hand = new Vector3f(foot).fma(SEEN_HANDS[i], SEEN_WAY);
            Vector3f elbow = new Vector3f(SEEN_ELBOWS[i]);
            if (side == FirstPersonFight.RIGHT) {
                hand.lerp(POINTING, points);
                elbow.lerp(POINTING_ELBOW, points);
            } else {
                // it stays on the pole, out of the view
                hand.add(-points, -points, 0);
                elbow.add(-points, -points, 0);
            }
            Vector3f thumb = new Vector3f(-side * THUMB.x, THUMB.y, THUMB.z);
            CombatBodyLayer.drawArm(stack, event.getMultiBufferSource(), event.getPackedLight(), player, side, elbow, hand, thumb);
            if (side == FirstPersonFight.RIGHT && points > 0.5f) {
                stack.pushPose();
                CombatBodyLayer.toHand(stack, elbow, hand, thumb);
                SwordGuide.draw(player, stack, event.getMultiBufferSource(), event.getPackedLight());
                stack.popPose();
            }
        }
        return true;
    }
}
