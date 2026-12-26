package net.ctd.ctdmod.client.combat.anim;

import java.util.HashMap;
import java.util.Map;

import org.joml.Matrix4f;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.math.Axis;

import net.ctd.ctdmod.CTDMod;
import net.ctd.ctdmod.combat.CombatCue;
import net.ctd.ctdmod.skill.SkillCaster;
import net.ctd.ctdmod.skill.SkillGesture;
import net.ctd.ctdmod.skill.effect.FlyingWeapon;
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
import net.neoforged.neoforge.client.event.ClientTickEvent;
import net.neoforged.neoforge.client.event.RenderPlayerEvent;

/** Whoever leads a sword that flies and does nothing else points at its way with two straight fingers. */
@EventBusSubscriber(modid = CTDMod.MODID, value = Dist.CLIENT)
public final class SwordGuide {
    private static final String POSE = "flying_sword_guide";
    /** Ticks the hand takes to leave the middle of the view of who leads. */
    private static final float RAISE = 3;
    /** Ticks without a sword after which nobody leads it any more. */
    private static final int LEFT = 2;
    private static final float MODEL_SCALE = 0.9375f;
    private static final float MODEL_TOP = 1.501f;
    /** Where the skin of a hand is in the picture of a player. */
    private static final int SKIN_X = 42;
    private static final int SKIN_Y = 26;
    private static final int PICTURE = 64;
    /** From the middle of the fist, in pixels, y along the arm. */
    private static final ModelPart FINGERS = fingers();

    /** Someone who leads one. */
    private static final class Lead {
        private int seen;
        /** Whether their body took the pose, and since then left what it did before. */
        private boolean told;
        private boolean settled;
        /** How far they are in the pose, 0 to 1. */
        private float raised;
        private float raisedBefore;
    }

    private static final Map<Integer, Lead> LEADS = new HashMap<>();

    private SwordGuide() {
    }

    private static ModelPart fingers() {
        MeshDefinition mesh = new MeshDefinition();
        mesh.getRoot().addOrReplaceChild("fingers", CubeListBuilder.create().texOffs(SKIN_X, SKIN_Y)
                .addBox(0.15f, 0.9f, -1.6f, 1.6f, 3.9f, 1.5f).addBox(-1.6f, 0.9f, -1.6f, 1.6f, 3.6f, 1.5f), PartPose.ZERO);
        return LayerDefinition.create(mesh, PICTURE, PICTURE).bakeRoot();
    }

    /** Their sword flies. */
    public static void leads(int player) {
        LEADS.computeIfAbsent(player, any -> new Lead()).seen = LEFT;
    }

    /** Whether someone has nothing better to do than to lead their sword: this holds their pose. */
    static boolean holds(Player player) {
        Lead lead = LEADS.isEmpty() ? null : LEADS.get(player.getId());
        return lead != null && lead.seen > 0 && player.isAlive() && player.getMainHandItem().isEmpty() && !player.swinging && !player.isUsingItem();
    }

    /** Whether they are seen doing it. */
    static boolean points(Player player) {
        Lead lead = LEADS.isEmpty() ? null : LEADS.get(player.getId());
        return lead != null && lead.told && holds(player);
    }

    /** How far someone is in the pose, 0 to 1. */
    static float amount(Player player, float partialTick) {
        Lead lead = LEADS.isEmpty() ? null : LEADS.get(player.getId());
        return lead == null ? 0 : (float) Mth.smoothstep(Mth.lerp(partialTick, lead.raisedBefore, lead.raised));
    }

    @SubscribeEvent
    static void onTick(ClientTickEvent.Post event) {
        Minecraft minecraft = Minecraft.getInstance();
        if (minecraft.level == null) {
            LEADS.clear();
            return;
        }
        if (minecraft.isPaused()) {
            return;
        }
        LEADS.values().removeIf(lead -> --lead.seen <= 0 && lead.raised == 0);
        if (minecraft.player != null && isThrowing(minecraft.player)) {
            LEADS.computeIfAbsent(minecraft.player.getId(), any -> new Lead());
        }
        if (!LEADS.isEmpty()) {
            LEADS.forEach((id, lead) -> {
                if (!(minecraft.level.getEntity(id) instanceof Player player)) {
                    lead.raised = 0;
                } else {
                    lead(player, lead);
                    lead.raisedBefore = lead.raised;
                    lead.raised = Mth.clamp(lead.raised + (isAside(player) ? 1 : -1) / RAISE, 0, 1);
                }
            });
        }
    }

    /** From the beginning of the throw, so that the hand never goes over whom it shows. */
    private static boolean isAside(Player player) {
        return points(player) || isThrowing(player) || holds(player) && !SkillCaster.of(player).isCasting();
    }

    /** Known of the player of this game only. */
    private static boolean isThrowing(Player player) {
        SkillCaster caster = SkillCaster.of(player);
        return caster.isCasting() && FlyingWeapon.isThrownBy(player.registryAccess(), caster.cue().movement());
    }

    /** Takes the pose once the gesture before it is over. */
    private static void lead(Player player, Lead lead) {
        CombatAnimation guide = CombatAnimations.get(SkillGesture.STYLE + "/" + POSE);
        boolean still = CombatAnimator.amount(player, 1) == 0;
        boolean casts = !still && guide != null && CombatAnimator.movement(player, POSE) == guide;
        float poise = CombatAnimator.poise(player, 1);
        if (still || !casts || lead.settled && poise > 0) {
            lead.told = false;
        }
        lead.settled |= lead.told && poise == 0;
        if (!lead.told && holds(player) && (still || casts && poise > 0)) {
            CombatAnimator.play(player, CombatCue.stay(SkillGesture.STYLE, POSE));
            lead.told = true;
            lead.settled = false;
        }
    }

    // ------------------------------------------------------------------ the fingers

    /** For the others. */
    @SubscribeEvent
    static void onPlayer(RenderPlayerEvent.Post event) {
        BodyPose pose = !points(event.getEntity()) || event.getEntity().isInvisible() ? null : CombatAnimator.shown(event.getEntity());
        if (pose == null || !(event.getEntity() instanceof AbstractClientPlayer player)) {
            return;
        }
        draw(event, player, pose);
    }

    /** The two fingers of someone, in their pose. */
    static void draw(RenderPlayerEvent.Post event, AbstractClientPlayer player, BodyPose pose) {
        PoseStack stack = event.getPoseStack();
        stack.pushPose();
        stack.mulPose(Axis.YP.rotationDegrees(180 - Mth.rotLerp(event.getPartialTick(), player.yBodyRotO, player.yBodyRot)));
        stack.mulPose(new Matrix4f().scale(-MODEL_SCALE, -MODEL_SCALE, MODEL_SCALE).translate(0, -MODEL_TOP, 0));
        stack.mulPose(pose.hand(FirstPersonFight.RIGHT, player.getSkin().model() == PlayerSkin.Model.SLIM).mul(BodyPose.wornAtFist().invert()));
        draw(player, stack, event.getMultiBufferSource(), event.getPackedLight());
        stack.popPose();
    }

    /** @param stack at the middle of the right fist, the arm along y */
    static void draw(AbstractClientPlayer player, PoseStack stack, MultiBufferSource buffers, int light) {
        FINGERS.render(stack, buffers.getBuffer(RenderType.entityTranslucent(player.getSkin().texture())), light, OverlayTexture.NO_OVERLAY);
    }
}
