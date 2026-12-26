package net.ctd.ctdmod.client.render.formation.rift;

import com.mojang.blaze3d.systems.RenderSystem;
import com.mojang.blaze3d.vertex.BufferBuilder;
import com.mojang.blaze3d.vertex.DefaultVertexFormat;
import com.mojang.blaze3d.vertex.Tesselator;
import com.mojang.blaze3d.vertex.VertexBuffer;
import com.mojang.blaze3d.vertex.VertexFormat;
import net.ctd.ctdmod.CTDMod;
import net.minecraft.client.Camera;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.client.renderer.DimensionSpecialEffects;
import net.minecraft.client.renderer.GameRenderer;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.Mth;
import net.minecraft.world.phys.Vec3;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.client.event.RegisterDimensionSpecialEffectsEvent;
import org.joml.Matrix4f;

/** The starry sky all around the secret rooms, also below them. */
final class GrainSky extends DimensionSpecialEffects {
    private static final ResourceLocation ID = ResourceLocation.fromNamespaceAndPath(CTDMod.MODID, "grain_of_sand");
    private static final String TEXTURE = "grain_sky";
    private static final float RADIUS = 60;
    private static final int COLUMNS = 48;
    private static final int ROWS = 24;

    /** The sphere, kept by the graphics card. */
    private static VertexBuffer sphere;

    private GrainSky() {
        super(Float.NaN, false, SkyType.NONE, false, false);
    }

    @EventBusSubscriber(modid = CTDMod.MODID, bus = EventBusSubscriber.Bus.MOD, value = Dist.CLIENT)
    static final class Registration {
        private Registration() {
        }

        @SubscribeEvent
        static void onRegister(RegisterDimensionSpecialEffectsEvent event) {
            event.register(ID, new GrainSky());
        }
    }

    @Override
    public Vec3 getBrightnessDependentFogColor(Vec3 color, float brightness) {
        return color;
    }

    @Override
    public boolean isFoggyAt(int x, int y) {
        return false;
    }

    @Override
    public boolean renderSky(ClientLevel level, int ticks, float partialTick, Matrix4f modelView, Camera camera,
            Matrix4f projection, boolean isFoggy, Runnable setupFog) {
        draw(modelView, projection);
        return true;
    }

    static void draw(Matrix4f modelView, Matrix4f projection) {
        if (sphere == null) {
            sphere = build();
        }
        RenderSystem.depthMask(false);
        RenderSystem.disableCull();
        RenderSystem.disableBlend();
        RenderSystem.setShaderColor(1, 1, 1, 1);
        SmoothTexture.use(TEXTURE);
        sphere.bind();
        sphere.drawWithShader(modelView, projection, GameRenderer.getPositionTexShader());
        VertexBuffer.unbind();
        RenderSystem.enableCull();
        RenderSystem.depthMask(true);
    }

    private static VertexBuffer build() {
        BufferBuilder builder = Tesselator.getInstance().begin(VertexFormat.Mode.QUADS,
                DefaultVertexFormat.POSITION_TEX);
        for (int row = 0; row < ROWS; row++) {
            for (int column = 0; column < COLUMNS; column++) {
                addPoint(builder, column, row);
                addPoint(builder, column + 1, row);
                addPoint(builder, column + 1, row + 1);
                addPoint(builder, column, row + 1);
            }
        }
        VertexBuffer buffer = new VertexBuffer(VertexBuffer.Usage.STATIC);
        buffer.bind();
        buffer.upload(builder.buildOrThrow());
        VertexBuffer.unbind();
        return buffer;
    }

    private static void addPoint(BufferBuilder builder, int column, int row) {
        float u = (float) column / COLUMNS;
        float v = (float) row / ROWS;
        float height = 1 - 2 * v; // The picture has the same area everywhere
        float around = Mth.sqrt(Math.max(0, 1 - height * height)) * RADIUS;
        builder.addVertex(Mth.cos(u * Mth.TWO_PI) * around, height * RADIUS, Mth.sin(u * Mth.TWO_PI) * around)
                .setUv(u, v);
    }
}
