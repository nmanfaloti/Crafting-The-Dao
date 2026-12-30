package net.ctd.ctdmod.client.skill;

import com.mojang.blaze3d.systems.RenderSystem;
import com.mojang.blaze3d.vertex.BufferBuilder;
import com.mojang.blaze3d.vertex.BufferUploader;
import com.mojang.blaze3d.vertex.DefaultVertexFormat;
import com.mojang.blaze3d.vertex.Tesselator;
import com.mojang.blaze3d.vertex.VertexFormat;
import java.io.IOException;
import net.ctd.ctdmod.CTDMod;
import net.ctd.ctdmod.client.combat.anim.CombatAnimator;
import net.ctd.ctdmod.combat.CombatCue;
import net.ctd.ctdmod.combat.Signal;
import net.ctd.ctdmod.data.CTDAttachments;
import net.ctd.ctdmod.skill.SkillGesture;
import net.minecraft.client.Camera;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.ShaderInstance;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.Mth;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.client.event.RegisterShadersEvent;
import net.neoforged.neoforge.client.event.RenderLevelStageEvent;
import org.jetbrains.annotations.Nullable;

/** What the player of this game sees when they are the one who is swallowed: a sky in the folds of a sleeve, all around, and the world behind its mouth. */
final class SleeveInside {
    /** How wide the mouth is, across and up, when it is far out of the view. */
    private static final float[] OUTSIDE = {4.5f, 4.5f};
    /** Ticks since they went in, and how wide it is then. The last one stays. */
    private static final float[][] FALLS = {{0, 4.5f, 4.5f}, {4, 0.50f, 0.66f}, {8, 0.42f, 0.62f}, {15, 0.10f, 0.58f}, {18, 0.012f, 0.42f}};
    /** The same from the end: it opens wide just before they come out. */
    private static final float WIDENS = 8;
    private static final float[] WIDE = {0.52f, 0.76f};
    /** Ticks the mouth takes to pass around them. */
    private static final float LEAVES = 5;
    /** How much of the sky passes when they turn their head, for each degree. */
    private static final float TURNS = 0.012f;

    @Nullable
    private static ShaderInstance shader;
    private static boolean in;
    private static int age;
    private static int stays;
    /** Ticks since they came out, and what the mouth was then. */
    private static int out = Integer.MAX_VALUE;
    private static float[] last = OUTSIDE;

    private SleeveInside() {
    }

    /** Once a tick. @param isIn whether they are in one */
    static void tick(boolean isIn) {
        var player = Minecraft.getInstance().player;
        if (isIn && !in) {
            age = 0;
            stays = player.getData(CTDAttachments.IN_SLEEVE).ticks();
            CombatAnimator.play(player, new CombatCue(SkillGesture.STYLE, "universe_sleeve_in", CombatCue.STANCE, true, Signal.NONE));
        } else if (isIn) {
            age++;
        } else if (in) {
            last = mouth(0);
            out = 0;
            CombatAnimator.play(player, CombatCue.release(SkillGesture.STYLE));
        } else if (out < LEAVES) {
            out++;
        }
        in = isIn;
    }

    private static float[] mouth(float partialTick) {
        float now = age + partialTick;
        float[] before = FALLS[0];
        float[] shape = {before[1], before[2]};
        for (float[] next : FALLS) {
            if (now >= before[0] && next[0] > before[0]) {
                float k = Mth.clamp((now - before[0]) / (next[0] - before[0]), 0, 1);
                k = 1 - (1 - k) * (1 - k);
                shape = new float[] {Mth.lerp(k, before[1], next[1]), Mth.lerp(k, before[2], next[2])};
            }
            before = next;
        }
        float opens = Veil.smooth(stays - WIDENS, stays, now);
        return new float[] {Mth.lerp(opens, shape[0], WIDE[0]), Mth.lerp(opens, shape[1], WIDE[1])};
    }

    @EventBusSubscriber(modid = CTDMod.MODID, bus = EventBusSubscriber.Bus.MOD, value = Dist.CLIENT)
    static final class Shaders {
        private Shaders() {
        }

        @SubscribeEvent
        static void onShaders(RegisterShadersEvent event) throws IOException {
            event.registerShader(new ShaderInstance(event.getResourceProvider(), ResourceLocation.fromNamespaceAndPath(CTDMod.MODID, "sleeve_inside"), DefaultVertexFormat.POSITION),
                    loaded -> shader = loaded);
        }
    }

    @EventBusSubscriber(modid = CTDMod.MODID, value = Dist.CLIENT)
    static final class Drawing {
        private Drawing() {
        }

        /** Over the world, under the hands. */
        @SubscribeEvent
        static void onRender(RenderLevelStageEvent event) {
            if (event.getStage() != RenderLevelStageEvent.Stage.AFTER_LEVEL || shader == null || !in && out >= LEAVES) {
                return;
            }
            float partialTick = event.getPartialTick().getGameTimeDeltaPartialTick(false);
            float[] mouth = in ? mouth(partialTick) : last;
            if (!in) {
                float k = Mth.square((out + partialTick) / LEAVES);
                mouth = new float[] {Mth.lerp(k, last[0], OUTSIDE[0]), Mth.lerp(k, last[1], OUTSIDE[1])};
            }
            Camera camera = event.getCamera();
            shader.safeGetUniform("Mouth").set(mouth[0], mouth[1]);
            shader.safeGetUniform("Turn").set(camera.getYRot() * TURNS, -camera.getXRot() * TURNS);
            shader.safeGetUniform("Since").set((age + partialTick) / 20);
            RenderSystem.setShader(() -> shader);
            RenderSystem.disableDepthTest();
            RenderSystem.depthMask(false);
            RenderSystem.disableBlend();
            RenderSystem.disableCull();
            BufferBuilder quad = Tesselator.getInstance().begin(VertexFormat.Mode.QUADS, DefaultVertexFormat.POSITION);
            quad.addVertex(-1, -1, 0);
            quad.addVertex(1, -1, 0);
            quad.addVertex(1, 1, 0);
            quad.addVertex(-1, 1, 0);
            BufferUploader.drawWithShader(quad.buildOrThrow());
            RenderSystem.enableCull();
            RenderSystem.depthMask(true);
            RenderSystem.enableDepthTest();
        }
    }
}
