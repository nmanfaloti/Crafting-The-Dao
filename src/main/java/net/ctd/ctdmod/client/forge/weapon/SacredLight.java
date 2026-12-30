package net.ctd.ctdmod.client.forge.weapon;

import com.mojang.blaze3d.platform.GlStateManager;
import com.mojang.blaze3d.systems.RenderSystem;
import com.mojang.blaze3d.vertex.BufferBuilder;
import com.mojang.blaze3d.vertex.ByteBufferBuilder;
import com.mojang.blaze3d.vertex.DefaultVertexFormat;
import com.mojang.blaze3d.vertex.VertexBuffer;
import com.mojang.blaze3d.vertex.VertexFormat;
import java.io.IOException;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.concurrent.CompletableFuture;
import net.ctd.ctdmod.CTDMod;
import net.minecraft.Util;
import net.minecraft.client.renderer.ShaderInstance;
import net.minecraft.resources.ResourceLocation;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.client.event.RegisterShadersEvent;
import net.neoforged.neoforge.client.event.RenderLevelStageEvent;
import org.jetbrains.annotations.Nullable;
import org.joml.Matrix4f;

/** The light of a sacred sword: what runs through its blade, laid over its model, and a halo that follows its outline. */
@EventBusSubscriber(modid = CTDMod.MODID, value = Dist.CLIENT)
final class SacredLight {
    private static final ResourceLocation NOISE = ResourceLocation.fromNamespaceAndPath(CTDMod.MODID, "textures/vfx/tribulation/bruit.png");
    private static final int ROWS = 72;
    /** How far any halo may go around its sword, in blocks. */
    private static final float WIDEST = 0.13f;

    /** How a sword shines. @param runs whether light runs through its blade too, @param spread how far its halo goes, in blocks, @param strength of its halo, 1 for the strongest, @param from the height where its halo begins to show, in blocks */
    record Shine(boolean runs, float spread, float strength, float from) {
        /** Of the greatest. */
        static final Shine WHOLE = new Shine(true, WIDEST, 1, -WeaponMeshes.WHOLE);
        /** Only a small aura, along the blade. */
        static final Shine SMALL = new Shine(false, 0.09f, 0.55f, 0.18f);
    }

    @Nullable
    private static ShaderInstance inside;
    @Nullable
    private static ShaderInstance around;
    /** By the code of the sword. */
    private static final Map<Integer, Halo> HALOS = new HashMap<>();
    /** The halos of the world wait for the water to be drawn: it would cover them. */
    private static final List<Waiting> WAITING = new ArrayList<>();
    private static boolean waits;

    private SacredLight() {
    }

    private record Waiting(int code, Matrix4f pose, Matrix4f view, int rgb, Shine shine) {
    }

    private static final class Halo {
        private final CompletableFuture<FlameSheath.Silhouette> measured;
        @Nullable
        private VertexBuffer buffer;
        private float low;
        private float high;

        private Halo(int code) {
            measured = CompletableFuture.supplyAsync(() -> {
                Relique model = WeaponLook.of(code).model().get();
                return model.silhouette(model.maille().bas(), ROWS);
            }, WeaponMeshes.WORKSHOP);
        }

        /** Null while the sword is being measured. */
        @Nullable
        private VertexBuffer ready() {
            if (buffer == null && measured.isDone()) {
                buffer = sent(measured.join());
            }
            return buffer;
        }

        /** Two places at each height, told how wide and how thick the sword is there: the shader turns them to the eye. */
        private VertexBuffer sent(FlameSheath.Silhouette shape) {
            low = shape.middle()[0].y;
            high = shape.middle()[ROWS].y;
            try (ByteBufferBuilder memory = new ByteBufferBuilder(4096)) {
                BufferBuilder out = new BufferBuilder(memory, VertexFormat.Mode.TRIANGLE_STRIP, DefaultVertexFormat.POSITION_TEX);
                row(out, low - WIDEST, 0, 0);
                for (int i = 0; i <= ROWS; i++) {
                    row(out, shape.middle()[i].y, shape.wide()[i], shape.thick()[i]);
                }
                row(out, high + WIDEST, 0, 0);
                VertexBuffer made = new VertexBuffer(VertexBuffer.Usage.STATIC);
                made.bind();
                made.upload(out.buildOrThrow());
                VertexBuffer.unbind();
                return made;
            }
        }

        private static void row(BufferBuilder out, float y, float wide, float thick) {
            out.addVertex(-1, y, 0).setUv(wide, thick);
            out.addVertex(1, y, 0).setUv(wide, thick);
        }
    }

    /** Right after the sword itself, at the same place. @param drawn the code of the model that has just been drawn for it: this one, or the one seen from afar */
    static void draw(int code, int drawn, Matrix4f pose, int rgb, Shine shine) {
        VertexBuffer sword = WeaponMeshes.ready(drawn, WeaponLook.of(drawn).model());
        if (sword == null || inside == null || around == null) {
            return;
        }
        Matrix4f view = RenderSystem.getModelViewMatrix();
        if (shine.runs) {
            lay(sword, inside, pose, view, rgb);
        }
        if (waits) {
            WAITING.add(new Waiting(code, new Matrix4f(pose), new Matrix4f(view), rgb, shine));
        } else {
            halo(code, pose, view, rgb, shine);
        }
    }

    @SubscribeEvent
    static void onStage(RenderLevelStageEvent event) {
        if (event.getStage() == RenderLevelStageEvent.Stage.AFTER_SKY) {
            waits = true;
        } else if (event.getStage() == RenderLevelStageEvent.Stage.AFTER_PARTICLES) {
            waits = false;
            WAITING.forEach(one -> halo(one.code, one.pose, one.view, one.rgb, one.shine));
            WAITING.clear();
        }
    }

    private static void halo(int code, Matrix4f pose, Matrix4f view, int rgb, Shine shine) {
        Halo halo = HALOS.computeIfAbsent(code, Halo::new);
        VertexBuffer light = halo.ready();
        if (light != null) {
            around.safeGetUniform("Ends").set(halo.low, halo.high);
            around.safeGetUniform("Spread").set(shine.spread);
            around.safeGetUniform("Strength").set(shine.strength);
            around.safeGetUniform("From").set(shine.from);
            lay(light, around, pose, view, rgb);
        }
    }

    private static void lay(VertexBuffer shape, ShaderInstance shader, Matrix4f pose, Matrix4f view, int rgb) {
        RenderSystem.enableBlend();
        RenderSystem.blendFunc(GlStateManager.SourceFactor.SRC_ALPHA, GlStateManager.DestFactor.ONE);
        RenderSystem.enableDepthTest();
        RenderSystem.depthMask(false);
        RenderSystem.disableCull();
        RenderSystem.setShaderTexture(0, NOISE);
        shader.safeGetUniform("Modele").set(pose);
        shader.safeGetUniform("Temps").set((Util.getMillis() % 1_000_000) / 1000f);
        shader.safeGetUniform("Element").set((rgb >> 16 & 255) / 255f, (rgb >> 8 & 255) / 255f, (rgb & 255) / 255f);
        shape.bind();
        shape.drawWithShader(view, RenderSystem.getProjectionMatrix(), shader);
        VertexBuffer.unbind();
        RenderSystem.enableCull();
        RenderSystem.depthMask(true);
        RenderSystem.defaultBlendFunc();
        RenderSystem.disableBlend();
    }

    @EventBusSubscriber(modid = CTDMod.MODID, bus = EventBusSubscriber.Bus.MOD, value = Dist.CLIENT)
    static final class Shaders {
        private Shaders() {
        }

        @SubscribeEvent
        static void onRegister(RegisterShadersEvent event) throws IOException {
            event.registerShader(new ShaderInstance(event.getResourceProvider(), ResourceLocation.fromNamespaceAndPath(CTDMod.MODID, "sacred_blade"), DefaultVertexFormat.POSITION_TEX_COLOR_NORMAL),
                    loaded -> inside = loaded);
            event.registerShader(new ShaderInstance(event.getResourceProvider(), ResourceLocation.fromNamespaceAndPath(CTDMod.MODID, "sacred_halo"), DefaultVertexFormat.POSITION_TEX),
                    loaded -> around = loaded);
        }
    }
}
