package net.ctd.ctdmod.client.combat.anim;

import java.util.HashMap;
import java.util.Map;

import org.jetbrains.annotations.Nullable;
import org.joml.Matrix4f;
import org.joml.Vector3f;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.math.Axis;

import net.ctd.ctdmod.CTDMod;
import net.ctd.ctdmod.client.skill.StarDrainLight;
import net.ctd.ctdmod.skill.SkillCaster;
import net.minecraft.client.Minecraft;
import net.minecraft.client.model.geom.ModelPart;
import net.minecraft.client.model.geom.PartPose;
import net.minecraft.client.model.geom.builders.CubeListBuilder;
import net.minecraft.client.model.geom.builders.LayerDefinition;
import net.minecraft.client.model.geom.builders.MeshDefinition;
import net.minecraft.client.player.AbstractClientPlayer;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.client.resources.PlayerSkin;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.player.Player;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.client.event.RenderPlayerEvent;

/** The fingers of the right hand when a skill needs them: a straight one that seals, or all of them wide open to drink. */
@EventBusSubscriber(modid = CTDMod.MODID, value = Dist.CLIENT)
public final class SkillFingers {
    private static final String SEALS = "sealing_finger";
    private static final String DRINKS = "star_drain";
    /** Ticks a finger that has just touched stays straight. */
    private static final int STRAIGHT = 8;
    private static final float MODEL_SCALE = 0.9375f;
    private static final float MODEL_TOP = 1.501f;
    /** Where the skin of a hand is in the picture of a player. */
    private static final int SKIN_X = 42;
    private static final int SKIN_Y = 26;
    private static final int PICTURE = 64;
    /** From the middle of the fist, in pixels, y along the arm. */
    private static final ModelPart ONE = part(CubeListBuilder.create().texOffs(SKIN_X, SKIN_Y).addBox(-0.7f, 0.9f, -1.7f, 1.5f, 4.6f, 1.5f));
    private static final ModelPart OPEN = open();

    /** How narrow a slim hand is. */
    private static final float SLIM = 0.75f;
    /** How fast an open hand goes aside before the eyes, each tick. */
    private static final float ASIDE = 0.3f;

    /** Until when the finger of someone else is seen, in game time. */
    private static final Map<Integer, Long> POINTING = new HashMap<>();

    /** Where the player of this game last saw their own right hand: to the right, up and behind the eyes, in blocks. */
    private static final Vector3f OWN = new Vector3f(0.42f, -0.34f, -0.95f);
    private static float aside;

    private SkillFingers() {
    }

    /** How far the open hand has gone aside before the eyes, 0 to 1. Once a frame. */
    static float aside(Player player) {
        aside = Mth.approach(aside, of(player) == OPEN ? 1 : 0, ASIDE * Minecraft.getInstance().getTimer().getRealtimeDeltaTicks());
        return aside * aside * (3 - 2 * aside);
    }

    static void see(Vector3f hand) {
        OWN.set(hand);
    }

    /** See {@link #OWN}. */
    public static Vector3f own() {
        return OWN;
    }

    private static ModelPart part(CubeListBuilder cubes) {
        MeshDefinition mesh = new MeshDefinition();
        mesh.getRoot().addOrReplaceChild("fingers", cubes, PartPose.ZERO);
        return LayerDefinition.create(mesh, PICTURE, PICTURE).bakeRoot();
    }

    private static ModelPart open() {
        MeshDefinition mesh = new MeshDefinition();
        for (int i = 0; i < 4; i++) {
            float aside = i - 1.5f;
            mesh.getRoot().addOrReplaceChild("finger" + i, CubeListBuilder.create().texOffs(SKIN_X, SKIN_Y).addBox(-0.45f, 0, -0.5f, 0.9f, 3, 1),
                    PartPose.offsetAndRotation(aside * 1.15f, 1.6f, 0, 0, 0, -0.2f * aside));
        }
        mesh.getRoot().addOrReplaceChild("thumb", CubeListBuilder.create().texOffs(SKIN_X, SKIN_Y).addBox(-0.5f, 0, -0.5f, 1, 2.4f, 1), PartPose.offsetAndRotation(1.9f, 0, 0, 0, 0, -0.95f));
        return LayerDefinition.create(mesh, PICTURE, PICTURE).bakeRoot();
    }

    /** Their finger has just touched. */
    public static void point(Player player) {
        POINTING.values().removeIf(until -> until < player.level().getGameTime());
        POINTING.put(player.getId(), player.level().getGameTime() + STRAIGHT);
    }

    @Nullable
    private static ModelPart of(Player player) {
        // only the player of this game knows what they cast
        SkillCaster caster = player == Minecraft.getInstance().player ? SkillCaster.of(player) : null;
        String cast = caster != null && caster.isCasting() ? caster.cue().movement() : "";
        if (cast.equals(SEALS) || !POINTING.isEmpty() && POINTING.getOrDefault(player.getId(), 0L) > player.level().getGameTime()) {
            return ONE;
        }
        return cast.equals(DRINKS) || StarDrainLight.opens(player) ? OPEN : null;
    }

    /** For the others. */
    @SubscribeEvent
    static void onPlayer(RenderPlayerEvent.Post event) {
        if (!(event.getEntity() instanceof AbstractClientPlayer player) || player.isInvisible() || of(player) == null && !StarDrainLight.blackens(player)) {
            return;
        }
        BodyPose pose = CombatAnimator.shown(player);
        if (pose == null) {
            return;
        }
        PoseStack stack = event.getPoseStack();
        stack.pushPose();
        stack.mulPose(Axis.YP.rotationDegrees(180 - Mth.rotLerp(event.getPartialTick(), player.yBodyRotO, player.yBodyRot)));
        stack.mulPose(new Matrix4f().scale(-MODEL_SCALE, -MODEL_SCALE, MODEL_SCALE).translate(0, -MODEL_TOP, 0));
        stack.mulPose(pose.hand(FirstPersonFight.RIGHT, player.getSkin().model() == PlayerSkin.Model.SLIM).mul(BodyPose.wornAtFist().invert()));
        draw(player, stack, event.getMultiBufferSource(), event.getPackedLight(), event.getPartialTick());
        stack.popPose();
    }

    /** @param stack at the middle of the right fist, the arm along y */
    static void draw(AbstractClientPlayer player, PoseStack stack, MultiBufferSource buffers, int light, float partialTick) {
        ModelPart fingers = of(player);
        boolean slim = player.getSkin().model() == PlayerSkin.Model.SLIM;
        if (fingers != null) {
            stack.pushPose();
            stack.scale(slim ? SLIM : 1, 1, 1);
            fingers.render(stack, buffers.getBuffer(RenderType.entityTranslucent(player.getSkin().texture())), light, OverlayTexture.NO_OVERLAY, StarDrainLight.tint(player, partialTick));
            stack.popPose();
        }
        StarDrainLight.drawArm(player, slim, stack, buffers, partialTick);
    }
}
