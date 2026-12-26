package net.ctd.ctdmod.client.render.formation.puppet;

import org.joml.Quaternionf;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import com.mojang.math.Axis;

import net.ctd.ctdmod.CTDMod;
import net.ctd.ctdmod.client.mesh.Heat;
import net.ctd.ctdmod.client.mesh.Meshes;
import net.ctd.ctdmod.client.render.formation.FormationRenderTypes;
import net.ctd.ctdmod.client.render.formation.FormationVertices;
import net.ctd.ctdmod.formation.FormationCenter;
import net.ctd.ctdmod.formation.FormationFriends;
import net.ctd.ctdmod.formation.puppet.StonePuppet;
import net.ctd.ctdmod.formation.rune.effect.HidePuppetsEffect;
import net.minecraft.client.Minecraft;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.client.renderer.LightTexture;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.renderer.culling.Frustum;
import net.minecraft.client.renderer.entity.EntityRenderer;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.client.renderer.entity.LivingEntityRenderer;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.Mth;
import org.joml.Vector3f;

/**
 * Draws a puppet part by part, turned as its {@link PuppetPose} says. The meshes come from
 * {@code tools/models3d/formation_puppet.py}, which also gives the places of the joints.
 */
public final class StonePuppetRenderer extends EntityRenderer<StonePuppet> {
    /** A cube of the meshes, in blocks. The joints are counted in cubes. */
    private static final float CELL = 1f / 26;
    private static final int WAIST = 20;
    private static final int NECK = 35;
    private static final int SHOULDER = 31;
    private static final int SHOULDER_SIDE = 12;
    private static final int HIP = 18;
    private static final int HIP_SIDE = 4;
    // From the shoulder to where the weapon is held
    private static final float HAND_SIDE = -0.5f;
    private static final float HAND_DOWN = -16.5f;
    private static final float HAND_FRONT = 1;
    private static final float DEPTH = 2.3f;
    private static final float SHADOW = 0.5f;
    /** The lighter meshes are used from this far, in blocks for each block of height. */
    private static final float FAR = 16;

    /**
     * A part.
     *
     * @param light  what shines on it, if anything does
     * @param statue its look when it is a statue
     */
    private record Part(ResourceLocation living, ResourceLocation light, ResourceLocation statue) {
        static Part of(String name) {
            return new Part(mesh(name), mesh("light/" + name), mesh("statue/" + name));
        }

        private static ResourceLocation mesh(String name) {
            return ResourceLocation.fromNamespaceAndPath(CTDMod.MODID, "formation/puppet/" + name);
        }
    }

    private static final Part HEAD = Part.of("head");
    private static final Part TORSO = Part.of("torso");
    private static final Part SKIRT = Part.of("skirt");
    private static final Part RIGHT_LEG = Part.of("right_leg");
    private static final Part LEFT_LEG = Part.of("left_leg");
    private static final Part RIGHT_ARM = Part.of("right_arm");
    private static final Part LEFT_ARM = Part.of("left_arm");
    private static final Part HALBERD = Part.of("halberd");

    // The giant: how much larger its parts are, and the eye on its forehead, in cubes from the neck
    private static final Vector3f GIANT_ARM = new Vector3f(1.4f, 1.6f, 1.4f);
    private static final Vector3f GIANT_TORSO = new Vector3f(1.12f);
    private static final RenderType GIANT_EYE = FormationRenderTypes.glow(FormationVertices.formationTexture(
            ResourceLocation.fromNamespaceAndPath(CTDMod.MODID, "colossus_eye")));
    private static final float EYE_UP = 9;
    private static final float EYE_FRONT = 8.4f;
    private static final float EYE_HALF_WIDTH = 6.7f;
    private static final float EYE_HALF_HEIGHT = 4.2f;

    /** How the parts are drawn now. */
    private record Brush(PoseStack pose, MultiBufferSource buffers, int light, int overlay, boolean statue,
            boolean giant, boolean far) {
        void draw(Part part) {
            draw(statue || giant ? part.statue : part.living, light);
            if (!statue && !far) {
                draw(part.light, LightTexture.FULL_BRIGHT);
            }
        }

        /** The graphics card keeps the meshes, but cannot draw them red when it is hurt. */
        private void draw(ResourceLocation mesh, int light) {
            if (overlay == OverlayTexture.NO_OVERLAY) {
                Meshes.renderKept(mesh, far, Heat.NONE, pose, buffers, light, overlay);
            } else {
                Meshes.render(mesh, far, pose, buffers, light, overlay);
            }
        }

        /** Draws a part from its joint, turned. */
        void draw(Part part, float x, float y, float lean, float turn) {
            pose.pushPose();
            move(x, y, 0);
            pose.mulPose(turned(lean, turn));
            draw(part);
            pose.popPose();
        }

        /** The same, larger for a giant. */
        void draw(Part part, float x, float y, float lean, float turn, Vector3f giantSize) {
            pose.pushPose();
            move(x, y, 0);
            pose.mulPose(turned(lean, turn));
            grow(giantSize);
            draw(part);
            pose.popPose();
        }

        void grow(Vector3f giantSize) {
            if (giant) {
                pose.scale(giantSize.x, giantSize.y, giantSize.z);
            }
        }

        void move(float x, float y, float z) {
            pose.translate(x * CELL, y * CELL, z * CELL);
        }
    }

    public StonePuppetRenderer(EntityRendererProvider.Context context) {
        super(context);
    }

    private static Quaternionf turned(float lean, float turn) {
        return Axis.YP.rotationDegrees(turn).mul(Axis.XP.rotationDegrees(lean));
    }

    @Override
    public boolean shouldRender(StonePuppet puppet, Frustum frustum, double x, double y, double z) {
        return super.shouldRender(puppet, frustum, x, y, z) && !isHidden(puppet);
    }

    /** Runes may hide it from strangers far from it. */
    private static boolean isHidden(StonePuppet puppet) {
        LocalPlayer player = Minecraft.getInstance().player;
        return FormationCenter.runnerAt(puppet.level(), puppet.core()).filter(runner -> runner.isActive()
                && runner.runes().effects(HidePuppetsEffect.class)
                        .anyMatch(hiding -> !puppet.closerThan(player, hiding.effect().blocks()))
                && FormationFriends.isStranger(runner, player)).isPresent();
    }

    @Override
    public void render(StonePuppet puppet, float yaw, float partialTick, PoseStack pose, MultiBufferSource buffers,
            int light) {
        boolean far = entityRenderDispatcher.distanceToSqr(puppet) > Mth.square(FAR * puppet.size());
        Brush brush = new Brush(pose, buffers, light,
                LivingEntityRenderer.getOverlayCoords(puppet, 0),
                puppet.state() == StonePuppet.State.STATUE, puppet.isGiant(), far);
        float body = Mth.rotLerp(partialTick, puppet.yBodyRotO, puppet.yBodyRot);
        pose.pushPose();
        pose.scale(puppet.getScale(), puppet.getScale(), puppet.getScale());
        pose.translate(0, (puppet.risen(partialTick) - 1) * DEPTH, 0);
        pose.mulPose(Axis.YP.rotationDegrees(-body));
        draw(brush, poseOf(puppet, body, partialTick));
        pose.popPose();
        super.render(puppet, yaw, partialTick, pose, buffers, light);
    }

    private static PuppetPose poseOf(StonePuppet puppet, float body, float partialTick) {
        return switch (puppet.state()) {
            case STATUE -> PuppetPose.IDLE;
            case RISING, SINKING -> PuppetPose.rising(puppet.risen(partialTick));
            case AWAKE -> PuppetPose.walking(puppet.walkAnimation.position(partialTick) / puppet.getScale(),
                            Math.min(1, puppet.walkAnimation.speed(partialTick)))
                    .hitting(puppet.isGiant() ? PuppetPose.SLAM : PuppetPose.CUT, puppet.swingTime(partialTick),
                            StonePuppet.IMPACT_TICK, StonePuppet.SWING_TICKS)
                    .looking(puppet.getViewXRot(partialTick),
                            Mth.wrapDegrees(body - Mth.rotLerp(partialTick, puppet.yHeadRotO, puppet.yHeadRot)));
        };
    }

    private static void draw(Brush brush, PuppetPose pose) {
        brush.draw(RIGHT_LEG, HIP_SIDE, HIP, pose.rightLegLean(), 0);
        brush.draw(LEFT_LEG, -HIP_SIDE, HIP, pose.leftLegLean(), 0);
        brush.draw(SKIRT, 0, WAIST, 0, 0);
        brush.pose.pushPose();
        brush.move(0, WAIST, 0);
        brush.pose.mulPose(Axis.XP.rotationDegrees(pose.waistLean()).mul(Axis.YP.rotationDegrees(pose.waistTurn())));
        brush.grow(GIANT_TORSO);
        brush.draw(TORSO);
        brush.draw(HEAD, 0, NECK - WAIST, pose.headLean(), pose.headTurn());
        brush.draw(LEFT_ARM, -SHOULDER_SIDE, SHOULDER - WAIST, pose.leftArmLean(), pose.leftArmTurn(), GIANT_ARM);
        brush.draw(RIGHT_ARM, SHOULDER_SIDE, SHOULDER - WAIST, pose.rightArmLean(), pose.rightArmTurn(), GIANT_ARM);
        if (brush.giant) {
            drawEye(brush, pose);
        } else {
            drawWeapon(brush, pose);
        }
        brush.pose.popPose();
    }

    /** It moves with the head. */
    private static void drawEye(Brush brush, PuppetPose pose) {
        brush.pose.pushPose();
        brush.move(0, NECK - WAIST, 0);
        brush.pose.mulPose(turned(pose.headLean(), pose.headTurn()));
        brush.move(0, EYE_UP, EYE_FRONT);
        VertexConsumer buffer = brush.buffers.getBuffer(GIANT_EYE);
        eyeCorner(brush, buffer, -1, 1);
        eyeCorner(brush, buffer, 1, 1);
        eyeCorner(brush, buffer, 1, -1);
        eyeCorner(brush, buffer, -1, -1);
        brush.pose.popPose();
    }

    private static void eyeCorner(Brush brush, VertexConsumer buffer, int side, int up) {
        FormationVertices.addColored(buffer, brush.pose.last(), side * EYE_HALF_WIDTH * CELL,
                up * EYE_HALF_HEIGHT * CELL, 0, (side + 1) / 2f, (1 - up) / 2f, 0xFFFFFFFF, LightTexture.FULL_BRIGHT);
    }

    /** The weapon follows the hand, but turns by itself. */
    private static void drawWeapon(Brush brush, PuppetPose pose) {
        Quaternionf arm = turned(pose.rightArmLean(), pose.rightArmTurn());
        brush.pose.pushPose();
        brush.move(SHOULDER_SIDE, SHOULDER - WAIST, 0);
        brush.pose.mulPose(arm);
        brush.move(HAND_SIDE, HAND_DOWN, HAND_FRONT);
        brush.pose.mulPose(arm.invert(new Quaternionf()));
        brush.draw(HALBERD, 0, 0, pose.halberdLean(), pose.halberdTurn());
        brush.pose.popPose();
    }

    @Override
    protected float getShadowRadius(StonePuppet puppet) {
        return SHADOW * puppet.getScale() * puppet.risen(0);
    }

    /** Each part has its own. */
    @Override
    public ResourceLocation getTextureLocation(StonePuppet puppet) {
        return TORSO.living.withPath(path -> "textures/mesh/" + path + ".png");
    }
}
