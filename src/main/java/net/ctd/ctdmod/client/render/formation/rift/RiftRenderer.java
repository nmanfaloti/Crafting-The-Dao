package net.ctd.ctdmod.client.render.formation.rift;

import java.io.IOException;
import java.util.Comparator;
import java.util.HashMap;
import java.util.Map;

import javax.annotation.Nullable;

import org.joml.Matrix4f;
import org.joml.Vector3f;
import org.joml.Vector4f;
import org.lwjgl.opengl.GL11;

import com.mojang.blaze3d.pipeline.RenderTarget;
import com.mojang.blaze3d.pipeline.TextureTarget;
import com.mojang.blaze3d.shaders.FogShape;
import com.mojang.blaze3d.systems.RenderSystem;
import com.mojang.blaze3d.vertex.BufferBuilder;
import com.mojang.blaze3d.vertex.BufferUploader;
import com.mojang.blaze3d.vertex.DefaultVertexFormat;
import com.mojang.blaze3d.vertex.Tesselator;
import com.mojang.blaze3d.vertex.VertexBuffer;
import com.mojang.blaze3d.vertex.VertexFormat;

import net.ctd.ctdmod.CTDMod;
import net.ctd.ctdmod.client.ClientConfig;
import net.ctd.ctdmod.formation.teleportation.RiftPlane;
import net.ctd.ctdmod.formation.teleportation.RiftStyle;
import net.ctd.ctdmod.formation.teleportation.RiftView;
import net.minecraft.Util;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.GameRenderer;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.renderer.ShaderInstance;
import net.minecraft.client.renderer.culling.Frustum;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.Mth;
import net.minecraft.world.phys.Vec3;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.client.event.RegisterShadersEvent;
import net.neoforged.neoforge.client.event.RenderLevelStageEvent;

/**
 * Draws the rifts. The other side is first drawn in a picture as big as the screen, as seen by a camera that stands
 * there like the player stands here. The rift then only shows its part of this picture.
 */
@EventBusSubscriber(modid = CTDMod.MODID, value = Dist.CLIENT)
public final class RiftRenderer {
    /** The other side is seen from this close... */
    private static final double VIEW_DISTANCE = 16;
    /** ...and appears little by little over this many blocks. */
    private static final double VIEW_FADE = 3;

    // Where the mist starts and hides everything, from the other rift
    private static final float MIST_START = RiftView.RADIUS / 2f;
    private static final float MIST_END = RiftView.RADIUS - 0.5f;

    private static final int SKY_SEGMENTS = 24;
    private static final float SKY_RADIUS = 60;
    private static final float SKY_TOP = 30;
    private static final float HORIZON = 3;

    /** The part of the screen a rift takes, from -1 to 1 on both axes. */
    private record ScreenArea(float left, float bottom, float right, float top) {
        boolean isEmpty() {
            return left >= right || bottom >= top;
        }
    }

    private static final Map<String, ShaderInstance> SHADERS = new HashMap<>();
    /** The picture of the other side. */
    @Nullable
    private static TextureTarget picture;

    private RiftRenderer() {
    }

    @EventBusSubscriber(modid = CTDMod.MODID, bus = EventBusSubscriber.Bus.MOD, value = Dist.CLIENT)
    static final class Shaders {
        private Shaders() {
        }

        @SubscribeEvent
        static void onRegisterShaders(RegisterShadersEvent event) throws IOException {
            for (RiftStyle style : RiftStyle.values()) {
                String name = RiftLook.of(style).shader();
                event.registerShader(new ShaderInstance(event.getResourceProvider(),
                        ResourceLocation.fromNamespaceAndPath(CTDMod.MODID, name),
                        DefaultVertexFormat.POSITION_TEX), loaded -> SHADERS.put(name, loaded));
            }
        }
    }

    @SubscribeEvent
    public static void onRenderLevel(RenderLevelStageEvent event) {
        if (event.getStage() != RenderLevelStageEvent.Stage.AFTER_BLOCK_ENTITIES || ClientRifts.all().isEmpty()) {
            return;
        }
        Vec3 camera = event.getCamera().getPosition();
        ClientRift nearest = ClientRifts.all().stream()
                .min(Comparator.comparingDouble(rift -> distance(rift, camera))).orElseThrow();
        for (ClientRift rift : ClientRifts.all()) {
            draw(rift, rift == nearest, camera, event.getModelViewMatrix(), event.getProjectionMatrix(),
                    event.getPartialTick().getGameTimeDeltaPartialTick(false));
        }
    }

    private static double distance(ClientRift rift, Vec3 camera) {
        return camera.distanceTo(rift.plane().at(0, 0, RiftPlane.HEIGHT / 2));
    }

    private static void draw(ClientRift rift, boolean nearest, Vec3 camera, Matrix4f modelView,
            Matrix4f projection, float partialTick) {
        double distance = distance(rift, camera);
        boolean showsView = nearest && distance < VIEW_DISTANCE && ClientConfig.RIFT_VIEW.get()
                && !ShaderPacks.isInUse();
        if (showsView) {
            rift.prepareView(Minecraft.getInstance().level);
        }
        ScreenArea area = findArea(rift, camera, new Matrix4f(projection).mul(modelView));
        if (area.isEmpty()) {
            return;
        }
        float seen = 0;
        if (showsView && rift.isViewReady()) {
            seen = rift.viewing() * (float) Mth.clamp((VIEW_DISTANCE - distance) / VIEW_FADE, 0, 1);
            drawOtherSide(rift, camera, (float) distance, area, modelView, projection, partialTick);
        }
        if (Minecraft.getInstance().level.effects() instanceof GrainSky) {
            RoomEdges.draw(Minecraft.getInstance().level, rift.plane(), camera, modelView);
        }
        drawRift(rift, camera, seen, modelView);
        rift.look().frame().draw(rift, camera, modelView);
    }

    private static Vector3f corner(RiftPlane plane, Vec3 camera, float aside, float up) {
        return plane.at(0, aside, up).subtract(camera).toVector3f();
    }

    private static ScreenArea findArea(ClientRift rift, Vec3 camera, Matrix4f toScreen) {
        RiftLook look = rift.look();
        float left = 1;
        float bottom = 1;
        float right = -1;
        float top = -1;
        for (float aside : new float[] {-look.right(), look.right()}) {
            for (float up : new float[] {look.bottom(), look.top()}) {
                Vector4f point = toScreen.transform(new Vector4f(corner(rift.plane(), camera, aside, up), 1));
                if (point.w < GameRenderer.PROJECTION_Z_NEAR) {
                    // Partly behind the camera: it may be anywhere
                    return new ScreenArea(-1, -1, 1, 1);
                }
                left = Math.min(left, point.x / point.w);
                right = Math.max(right, point.x / point.w);
                bottom = Math.min(bottom, point.y / point.w);
                top = Math.max(top, point.y / point.w);
            }
        }
        return new ScreenArea(Math.max(left, -1), Math.max(bottom, -1), Math.min(right, 1), Math.min(top, 1));
    }

    // THE OTHER SIDE

    private static void drawOtherSide(ClientRift rift, Vec3 camera, float distance, ScreenArea area,
            Matrix4f modelView, Matrix4f projection, float partialTick) {
        Minecraft minecraft = Minecraft.getInstance();
        RenderTarget screen = minecraft.getMainRenderTarget();
        if (picture == null || picture.width != screen.width || picture.height != screen.height) {
            freeMemory();
            picture = new TextureTarget(screen.width, screen.height, true, Minecraft.ON_OSX);
        }
        RiftPlane here = rift.plane();
        RiftPlane there = rift.other();
        float turn = here.turnTo(there) * Mth.DEG_TO_RAD;
        Matrix4f otherModelView = new Matrix4f(modelView).rotateY(turn);
        Vec3 otherCamera = there.at(here.ahead(camera), here.aside(camera), camera.y - here.base().y);
        Matrix4f clipped = clipBefore(here, camera, modelView, projection);

        float[] fogColor = RenderSystem.getShaderFogColor().clone();
        float fogStart = RenderSystem.getShaderFogStart();
        float fogEnd = RenderSystem.getShaderFogEnd();
        FogShape fogShape = RenderSystem.getShaderFogShape();

        Vec3 mist = rift.sky().mist();
        picture.bindWrite(true);
        int x = (int) ((area.left + 1) / 2 * screen.width);
        int y = (int) ((area.bottom + 1) / 2 * screen.height);
        RenderSystem.enableScissor(x, y, Mth.ceil((area.right + 1) / 2 * screen.width) - x + 1,
                Mth.ceil((area.top + 1) / 2 * screen.height) - y + 1);
        RenderSystem.depthMask(true);
        RenderSystem.clearColor((float) mist.x, (float) mist.y, (float) mist.z, 1);
        RenderSystem.clear(GL11.GL_COLOR_BUFFER_BIT | GL11.GL_DEPTH_BUFFER_BIT, Minecraft.ON_OSX);
        boolean isStarry = rift.sky().isStarry();
        if (isStarry) {
            GrainSky.draw(otherModelView, projection);
        } else {
            drawSky(rift.sky(), otherModelView);
        }
        RenderSystem.setShaderFogColor((float) mist.x, (float) mist.y, (float) mist.z, 1);
        RenderSystem.setShaderFogStart(isStarry ? Float.MAX_VALUE : distance + MIST_START);
        RenderSystem.setShaderFogEnd(isStarry ? Float.MAX_VALUE : distance + MIST_END);
        RenderSystem.setShaderFogShape(FogShape.SPHERE);
        Vector3f offset = Vec3.atLowerCornerOf(rift.viewOrigin()).subtract(otherCamera).toVector3f();
        for (RenderType layer : RenderType.chunkBufferLayers()) {
            if (layer == RenderType.translucent()) {
                // Water and glass come over who is behind them
                VertexBuffer.unbind();
                RiftActors.View viewer = new RiftActors.View(minecraft.gameRenderer.getMainCamera(), otherCamera,
                        here.turnTo(there));
                Frustum seen = new Frustum(otherModelView, zoomOn(area).mul(clipped));
                seen.prepare(otherCamera.x, otherCamera.y, otherCamera.z);
                rift.actors().draw(rift.world(), viewer, seen, otherModelView, clipped, picture,
                        rift.sky().needsOwnLight() ? rift.sky().lightTexture() : 0, partialTick);
            }
            if (rift.mesh().has(layer)) {
                drawLayer(rift, layer, offset, otherModelView, clipped);
            }
        }
        VertexBuffer.unbind();

        if (isStarry) {
            RoomEdges.draw(rift.world(), there.turned(), otherCamera, otherModelView);
        }
        RenderSystem.disableScissor();
        RenderSystem.setShaderFogColor(fogColor[0], fogColor[1], fogColor[2], fogColor[3]);
        RenderSystem.setShaderFogStart(fogStart);
        RenderSystem.setShaderFogEnd(fogEnd);
        RenderSystem.setShaderFogShape(fogShape);
        screen.bindWrite(true);
    }

    /** Makes a part of the screen fill it. */
    private static Matrix4f zoomOn(ScreenArea area) {
        return new Matrix4f().scale(2 / (area.right - area.left), 2 / (area.top - area.bottom), 1)
                .translate(-(area.left + area.right) / 2, -(area.bottom + area.top) / 2, 0);
    }

    /** Changes a projection so that nothing between the camera and the rift is drawn, whatever the angle. */
    private static Matrix4f clipBefore(RiftPlane plane, Vec3 camera, Matrix4f modelView, Matrix4f projection) {
        // Lengyel, "Oblique view frustum depth projection and clipping"
        float ahead = (float) -plane.ahead(camera);
        Vector3f normal = Vec3.atLowerCornerOf(plane.facing().getNormal()).toVector3f();
        if (ahead < 0) {
            normal.negate();
            ahead = -ahead;
        }
        modelView.transformDirection(normal);
        Vector4f clip = new Vector4f(normal, -Math.max(ahead - 0.02f, 0.03f));
        Matrix4f inverse = new Matrix4f(projection).invert();
        Vector4f side = new Matrix4f(inverse).transpose().transform(new Vector4f(clip));
        Vector4f far = inverse.transform(new Vector4f(Math.signum(side.x), Math.signum(side.y), 1, 1));
        clip.mul(2 / clip.dot(far)).sub(projection.getRow(3, new Vector4f()));
        return new Matrix4f(projection).setRow(2, clip);
    }

    /** Draws a wide cone going from the colour of the mist to the one of the sky. */
    private static void drawSky(RiftSky sky, Matrix4f modelView) {
        Vector3f mist = sky.mist().toVector3f();
        Vector3f zenith = sky.zenith().toVector3f();
        RenderSystem.depthMask(false);
        RenderSystem.disableCull();
        RenderSystem.disableBlend();
        RenderSystem.setShader(GameRenderer::getPositionColorShader);
        BufferBuilder buffer = Tesselator.getInstance().begin(VertexFormat.Mode.TRIANGLE_FAN,
                DefaultVertexFormat.POSITION_COLOR);
        buffer.addVertex(0, SKY_TOP, 0).setColor(zenith.x, zenith.y, zenith.z, 1);
        for (int i = 0; i <= SKY_SEGMENTS; i++) {
            float angle = i * Mth.TWO_PI / SKY_SEGMENTS;
            buffer.addVertex(SKY_RADIUS * Mth.cos(angle), HORIZON, SKY_RADIUS * Mth.sin(angle))
                    .setColor(mist.x, mist.y, mist.z, 1);
        }
        drawWith(modelView, buffer);
        RenderSystem.depthMask(true);
        RenderSystem.enableCull();
    }

    private static void drawLayer(ClientRift rift, RenderType layer, Vector3f offset, Matrix4f modelView,
            Matrix4f projection) {
        layer.setupRenderState();
        picture.bindWrite(false); // Some layers go to another target
        if (rift.sky().needsOwnLight()) {
            RenderSystem.setShaderTexture(2, rift.sky().lightTexture());
        }
        ShaderInstance current = RenderSystem.getShader();
        current.setDefaultUniforms(VertexFormat.Mode.QUADS, modelView, projection,
                Minecraft.getInstance().getWindow());
        if (current.CHUNK_OFFSET != null) {
            current.CHUNK_OFFSET.set(offset);
        }
        current.apply();
        rift.mesh().draw(layer);
        if (current.CHUNK_OFFSET != null) {
            current.CHUNK_OFFSET.set(0f, 0f, 0f);
        }
        current.clear();
        layer.clearRenderState();
    }

    // THE RIFT

    private static void drawRift(ClientRift rift, Vec3 camera, float seen, Matrix4f modelView) {
        RenderSystem.enableBlend();
        RenderSystem.defaultBlendFunc();
        RenderSystem.enableDepthTest();
        RenderSystem.disableCull();
        RenderSystem.setShaderTexture(0, picture == null ? 0 : picture.getColorTextureId());
        RiftLook look = rift.look();
        ShaderInstance shader = SHADERS.get(look.shader());
        RenderSystem.setShader(() -> shader);
        shader.safeGetUniform("Seconds").set(Util.getMillis() % 1_000_000 / 1000f);
        // The opening hides what is behind it. Its halo must not
        for (int halo = 0; halo <= 1; halo++) {
            RenderSystem.depthMask(halo == 0);
            RenderSystem.setShaderColor(rift.opening(), seen, rift.flashing(), halo);
            BufferBuilder buffer = Tesselator.getInstance().begin(VertexFormat.Mode.QUADS,
                    DefaultVertexFormat.POSITION_TEX);
            addCorner(buffer, rift, camera, -look.right(), look.bottom());
            addCorner(buffer, rift, camera, look.right(), look.bottom());
            addCorner(buffer, rift, camera, look.right(), look.top());
            addCorner(buffer, rift, camera, -look.right(), look.top());
            drawWith(modelView, buffer);
        }
        RenderSystem.setShaderColor(1, 1, 1, 1);
        RenderSystem.depthMask(true);
        RenderSystem.enableCull();
        RenderSystem.disableBlend();
    }

    /** The shader gets positions from the middle of the rift, where 1 is its edge. */
    private static void addCorner(BufferBuilder buffer, ClientRift rift, Vec3 camera, float aside, float up) {
        RiftLook look = rift.look();
        buffer.addVertex(corner(rift.plane(), camera, aside, up)).setUv(aside / look.halfWidth(),
                (up - look.middle()) / look.halfHeight());
    }

    static void drawWith(Matrix4f modelView, BufferBuilder buffer) {
        RenderSystem.getModelViewStack().pushMatrix().set(modelView);
        RenderSystem.applyModelViewMatrix();
        BufferUploader.drawWithShader(buffer.buildOrThrow());
        RenderSystem.getModelViewStack().popMatrix();
        RenderSystem.applyModelViewMatrix();
    }

    static void freeMemory() {
        if (picture != null) {
            picture.destroyBuffers();
            picture = null;
        }
    }
}
