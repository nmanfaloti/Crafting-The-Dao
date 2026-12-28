package net.ctd.ctdmod.client.insect;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.math.Axis;
import java.util.List;
import net.ctd.ctdmod.CTDMod;
import net.ctd.ctdmod.insect.InsectKind;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.renderer.texture.TextureAtlas;
import net.minecraft.client.resources.model.ModelResourceLocation;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.Mth;
import net.neoforged.neoforge.client.event.ModelEvent;
import net.neoforged.neoforge.client.model.data.ModelData;

/**
 * Puts the parts of an insect together (made by {@code tools/models3d/venom_insects.py}) and moves them. Everything here is in
 * pixels of the model, from its middle on the ground; its head is towards +z.
 */
public final class InsectPainter {
    private static final List<String> PARTS = List.of("azure_head", "azure_body", "azure_tail", "azure_leg", "scorpion_body", "scorpion_leg",
            "scorpion_claw", "scorpion_tail", "scorpion_sting", "silk_head", "silk_body", "silk_tail");
    private static final float PIXEL = 1 / 16f;
    private static final int RINGS = 6;
    /** How far a ring is behind the one before. */
    private static final float WAVE = 0.75f;

    private final PoseStack pose;
    private final MultiBufferSource buffers;
    private final int light;
    private final int overlay;

    /** @param pose at the middle of the insect, on the ground, in blocks */
    public InsectPainter(PoseStack pose, MultiBufferSource buffers, int light, int overlay) {
        this.pose = pose;
        this.buffers = buffers;
        this.light = light;
        this.overlay = overlay;
    }

    public static void registerModels(ModelEvent.RegisterAdditional event) {
        PARTS.forEach(part -> event.register(model(part)));
    }

    private static ModelResourceLocation model(String part) {
        return ModelResourceLocation.standalone(ResourceLocation.fromNamespaceAndPath(CTDMod.MODID, "insect/" + part));
    }

    /**
     * @param walk how far it has walked, as the game counts it for limbs
     * @param pace how fast it walks, from 0 to 1
     * @param age  its time, in ticks
     */
    public void draw(InsectKind kind, float walk, float pace, float age) {
        pose.pushPose();
        pose.scale(PIXEL, PIXEL, PIXEL);
        switch (kind) {
            case AZURE_CENTIPEDE -> centipede(walk * 1.6f, pace, age);
            case BLACK_SCORPION -> scorpion(walk * 1.6f, pace, age);
            case ICE_SILKWORM -> silkworm(walk * 0.9f, pace, age);
        }
        pose.popPose();
    }

    private void centipede(float walk, float pace, float age) {
        float sway = 0.35f + 1.6f * pace;
        float time = walk + age * 0.05f;
        ring("azure_head", 12.5f, Mth.sin(time) * sway, Mth.cos(time) * sway * 7, 0);
        for (int i = 0; i < RINGS; i++) {
            float late = time - WAVE * (i + 1);
            float side = Mth.sin(late) * sway;
            float z = 9.5f - 4 * i;
            ring("azure_body", z, side, Mth.cos(late) * sway * 7, 0);
            float step = Mth.sin(walk * 2 - i * 1.1f) * (6 + 22 * pace);
            leg("azure_leg", side, 2, z, 3, step);
        }
        float late = time - WAVE * (RINGS + 1);
        ring("azure_tail", 9.5f - 4 * RINGS, Mth.sin(late) * sway, Mth.cos(late) * sway * 7, 0);
    }

    private void scorpion(float walk, float pace, float age) {
        float breath = Mth.sin(age * 0.08f);
        part("scorpion_body", 0, 1, 0);
        for (int i = 0; i < 4; i++) {
            leg("scorpion_leg", 0, 2, 2.5f - 2 * i, 3, Mth.sin(walk * 2 + i * Mth.HALF_PI) * 24 * pace + 14 - 10 * i);
        }
        for (int side = -1; side <= 1; side += 2) {
            pose.pushPose();
            pose.translate(side * 3, 2, 4);
            pose.scale(side, 1, 1);
            pose.mulPose(Axis.YP.rotationDegrees(4 * breath + 8 * pace * Mth.sin(walk + side)));
            part("scorpion_claw", 0, 0, 0);
            pose.popPose();
        }
        pose.pushPose();
        pose.translate(0, 3, -7);
        pose.mulPose(Axis.XP.rotationDegrees(-62 + 2 * breath));
        for (int i = 0; i < 5; i++) {
            part("scorpion_tail", 0, 0, 0);
            pose.translate(0, 2.7f, 0);
            pose.mulPose(Axis.XP.rotationDegrees(27 + 1.5f * breath));
        }
        part("scorpion_sting", 0, 0, 0);
        pose.popPose();
    }

    /** It creeps: each ring rises after the one before. */
    private void silkworm(float walk, float pace, float age) {
        float time = walk * 1.5f + age * 0.06f;
        float rise = 0.35f + 1.5f * pace;
        ring("silk_head", 5, 0, Mth.sin(age * 0.04f) * 9, Math.max(0, Mth.sin(time)) * rise);
        for (int i = 0; i < 3; i++) {
            ring("silk_body", 3 - 4 * i, 0, 0, Math.max(0, Mth.sin(time - 1.1f * (i + 1))) * rise);
        }
        ring("silk_tail", -9, 0, 0, Math.max(0, Mth.sin(time - 4.4f)) * rise);
    }

    private void ring(String part, float z, float side, float turn, float up) {
        pose.pushPose();
        pose.translate(side, up, z);
        pose.mulPose(Axis.YP.rotationDegrees(turn));
        part(part, 0, 0, 0);
        pose.popPose();
    }

    /** One on each side, which step in turn. */
    private void leg(String part, float x, float y, float z, float half, float step) {
        for (int side = -1; side <= 1; side += 2) {
            pose.pushPose();
            pose.translate(x + side * half, y, z);
            pose.mulPose(Axis.YP.rotationDegrees((side < 0 ? 180 : 0) + step));
            part(part, 0, 0, 0.5f);
            pose.popPose();
        }
    }

    private void part(String part, float x, float y, float z) {
        pose.pushPose();
        pose.translate(x, y, z);
        pose.scale(16, 16, 16);
        Minecraft game = Minecraft.getInstance();
        game.getBlockRenderer().getModelRenderer().renderModel(pose.last(), buffers.getBuffer(RenderType.entityCutoutNoCull(TextureAtlas.LOCATION_BLOCKS)), null,
                game.getModelManager().getModel(model(part)), 1, 1, 1, light, overlay, ModelData.EMPTY, null);
        pose.popPose();
    }
}
