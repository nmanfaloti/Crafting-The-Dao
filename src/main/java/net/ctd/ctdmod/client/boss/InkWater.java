package net.ctd.ctdmod.client.boss;

import com.mojang.blaze3d.systems.RenderSystem;
import com.mojang.blaze3d.vertex.BufferBuilder;
import com.mojang.blaze3d.vertex.BufferUploader;
import com.mojang.blaze3d.vertex.DefaultVertexFormat;
import com.mojang.blaze3d.vertex.Tesselator;
import com.mojang.blaze3d.vertex.VertexFormat;
import net.ctd.ctdmod.CTDMod;
import net.ctd.ctdmod.client.fx.WorldEffects;
import net.ctd.ctdmod.client.vfx.Aura;
import net.ctd.ctdmod.combat.foe.boss.world.Places;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.ShaderInstance;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.Mth;
import net.minecraft.world.phys.Vec3;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.client.event.ClientTickEvent;
import net.neoforged.neoforge.client.event.RegisterShadersEvent;
import net.neoforged.neoforge.client.event.RenderLevelStageEvent;

import org.joml.Matrix4fStack;

import java.io.IOException;

/** The water of the lake of ink: one half black, one half white, that take each other's place in a wave from the middle, the more often the angrier they are. */
@EventBusSubscriber(modid = CTDMod.MODID, value = Dist.CLIENT)
final class InkWater {
    /** Where it lies over the ground, and how far it goes, in blocks. */
    private static final float OVER = 0.014f;
    private static final float SHEET = 400;
    /** How much of a turn passes in a tick: calm, then angry. */
    private static final float SLOW = 1 / 360f;
    private static final float FAST = 1 / 130f;

    private static InkSky sky;
    private static ShaderInstance shader;
    /** How many times they have changed places, and how far the next time is. */
    private static float turns;
    private static float turnsBefore;

    private InkWater() {
    }

    static void lieUnder(InkSky above) {
        sky = above;
    }

    /** That of the lake one is on. */
    static Vec3 middle(Vec3 eye) {
        return Places.near(eye);
    }

    @SubscribeEvent
    static void onTick(ClientTickEvent.Post event) {
        if (sky == null || !sky.isIn(Minecraft.getInstance().level)) {
            turns = 0;
            turnsBefore = 0;
        } else if (!Minecraft.getInstance().isPaused()) {
            turnsBefore = turns;
            turns += Mth.lerp(sky.fury(1), SLOW, FAST);
        }
    }

    /** Before anyone who stands on it, and before all that is painted over it. */
    @SubscribeEvent
    static void onStage(RenderLevelStageEvent event) {
        if (event.getStage() != RenderLevelStageEvent.Stage.AFTER_CUTOUT_BLOCKS || shader == null || sky == null || !sky.isIn(Minecraft.getInstance().level)) {
            return;
        }
        Vec3 eye = event.getCamera().getPosition();
        Vec3 middle = middle(eye);
        float y = (float) (middle.y + OVER - eye.y);
        float partialTick = event.getPartialTick().getGameTimeDeltaPartialTick(false);
        shader.safeGetUniform("Middle").set((float) (middle.x - eye.x), (float) (middle.z - eye.z));
        shader.safeGetUniform("Turns").set(Mth.lerp(partialTick, turnsBefore, turns));
        shader.safeGetUniform("Fury").set(sky.fury(partialTick));
        shader.safeGetUniform("Dark").set(WorldEffects.gloom(eye, partialTick));
        RenderSystem.setShader(() -> shader);
        RenderSystem.setShaderTexture(0, Aura.NOISE);
        RenderSystem.enableDepthTest();
        RenderSystem.disableBlend();
        RenderSystem.disableCull();
        BufferBuilder flat = Tesselator.getInstance().begin(VertexFormat.Mode.QUADS, DefaultVertexFormat.POSITION);
        flat.addVertex(-SHEET, y, -SHEET);
        flat.addVertex(-SHEET, y, SHEET);
        flat.addVertex(SHEET, y, SHEET);
        flat.addVertex(SHEET, y, -SHEET);
        // the game has not turned the world to the camera at this stage
        Matrix4fStack view = RenderSystem.getModelViewStack();
        view.pushMatrix();
        view.mul(event.getModelViewMatrix());
        RenderSystem.applyModelViewMatrix();
        BufferUploader.drawWithShader(flat.buildOrThrow());
        view.popMatrix();
        RenderSystem.applyModelViewMatrix();
        RenderSystem.enableCull();
    }

    @EventBusSubscriber(modid = CTDMod.MODID, bus = EventBusSubscriber.Bus.MOD, value = Dist.CLIENT)
    static final class Registration {
        private Registration() {
        }

        @SubscribeEvent
        static void onShaders(RegisterShadersEvent event) throws IOException {
            event.registerShader(new ShaderInstance(event.getResourceProvider(), ResourceLocation.fromNamespaceAndPath(CTDMod.MODID, "ink_water"), DefaultVertexFormat.POSITION), loaded -> shader = loaded);
        }
    }
}
