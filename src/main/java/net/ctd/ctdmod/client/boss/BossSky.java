package net.ctd.ctdmod.client.boss;

import java.io.IOException;

import org.joml.Matrix4f;
import org.joml.Matrix4fStack;
import org.joml.Vector3f;
import org.lwjgl.opengl.GL11;
import org.lwjgl.opengl.GL32;

import com.mojang.blaze3d.systems.RenderSystem;
import com.mojang.blaze3d.vertex.BufferBuilder;
import com.mojang.blaze3d.vertex.BufferUploader;
import com.mojang.blaze3d.vertex.DefaultVertexFormat;
import com.mojang.blaze3d.vertex.Tesselator;
import com.mojang.blaze3d.vertex.VertexFormat;

import net.ctd.ctdmod.CTDMod;
import net.ctd.ctdmod.client.fx.WorldEffect;
import net.ctd.ctdmod.client.fx.WorldEffects;
import net.ctd.ctdmod.client.vfx.Aura;
import net.ctd.ctdmod.combat.foe.WanderingCultivator;
import java.util.List;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.ResourceKey;
import net.minecraft.world.level.Level;
import net.minecraft.client.Camera;
import net.minecraft.client.Minecraft;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.client.renderer.DimensionSpecialEffects;
import net.minecraft.client.renderer.ShaderInstance;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.phys.Vec3;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.client.event.ClientTickEvent;
import net.neoforged.neoforge.client.event.RegisterDimensionSpecialEffectsEvent;
import net.neoforged.neoforge.client.event.RegisterShadersEvent;

/**
 * The sky of the world of the head of a sect, painted by a shader of its own, and the light it gives to the place.
 * It changes when they hold nothing back any more. A new one only has to be added to {@link Registration#ALL}.
 */
@EventBusSubscriber(modid = CTDMod.MODID, value = Dist.CLIENT)
abstract class BossSky extends DimensionSpecialEffects {
    private static final Vector3f FULL = new Vector3f(1);
    /** The phase from which the sky is another, and how much of that comes in a tick. */
    private static final int LAST = 2;
    private static final float TURNS = 0.02f;
    /** Half of the box it is painted on, in blocks: as good as endless, or it would sway with the steps of whoever walks. */
    private static final float SKY = 4096;

    private final ResourceKey<Level> world;
    private final String painted;
    private final Vec3 angry;
    private final Vector3f calmLight;
    private final Vector3f angryLight;
    protected ShaderInstance shader;
    private float fury;
    private float furyBefore;
    private ClientLevel here;

    /** @param painted name of the shader @param angry colour of the far away then @param calmLight what is left of the light, before and then */
    protected BossSky(ResourceKey<Level> world, String painted, Vec3 angry, Vector3f calmLight, Vector3f angryLight) {
        super(Float.NaN, true, SkyType.NONE, false, false);
        this.world = world;
        this.painted = painted;
        this.angry = angry;
        this.calmLight = calmLight;
        this.angryLight = angryLight;
    }

    static ResourceKey<Level> world(String name) {
        return ResourceKey.create(Registries.DIMENSION, ResourceLocation.fromNamespaceAndPath(CTDMod.MODID, name));
    }

    /** What is in the air of the place, until it {@link #isIn} it no more. */
    protected abstract WorldEffect air(ClientLevel level);

    /** What the shader needs to know besides how angry they are. */
    protected void tell(Camera camera) {
    }

    /** 0 to 1. */
    protected final float fury(float partialTick) {
        return Mth.lerp(partialTick, furyBefore, fury);
    }

    protected final boolean isIn(ClientLevel level) {
        return level != null && level.dimension() == world;
    }

    @Override
    public Vec3 getBrightnessDependentFogColor(Vec3 color, float brightness) {
        return color.lerp(angry, fury);
    }

    @Override
    public boolean isFoggyAt(int x, int y) {
        return false;
    }

    /** The whole place takes the colour of the sky. */
    @Override
    public void adjustLightmapColors(ClientLevel level, float partialTick, float skyDarken, float flicker, float skyLight, int x, int y, Vector3f colors) {
        colors.min(FULL);                                                        // the game only cuts it down later: it would hide the colour
        colors.mul(calmLight.lerp(angryLight, fury(partialTick), new Vector3f()));
    }

    @SubscribeEvent
    static void onTick(ClientTickEvent.Post event) {
        Registration.ALL.forEach(sky -> sky.tick(Minecraft.getInstance()));
    }

    private void tick(Minecraft minecraft) {
        if (!isIn(minecraft.level)) {
            fury = 0;
            furyBefore = 0;
            here = null;
            return;
        }
        if (minecraft.isPaused()) {
            return;
        }
        boolean angry = false;
        for (Entity one : minecraft.level.entitiesForRendering()) {
            angry |= one instanceof WanderingCultivator lord && lord.isAlive() && lord.phase() >= LAST;
        }
        furyBefore = fury;
        fury = Mth.clamp(fury + (angry ? TURNS : -TURNS), 0, 1);
        if (here != minecraft.level) {
            here = minecraft.level;
            WorldEffects.add(air(here));
        }
    }

    @Override
    public boolean renderSky(ClientLevel level, int ticks, float partialTick, Matrix4f modelView, Camera camera, Matrix4f projection, boolean isFoggy, Runnable setupFog) {
        if (shader == null) {
            return false;
        }
        RenderSystem.disableBlend();
        RenderSystem.disableDepthTest();
        RenderSystem.depthMask(false);
        // the game has not turned the world to the camera yet
        Matrix4fStack view = RenderSystem.getModelViewStack();
        view.pushMatrix();
        view.mul(modelView);
        RenderSystem.applyModelViewMatrix();
        begin(partialTick, camera);
        BufferBuilder box = Tesselator.getInstance().begin(VertexFormat.Mode.QUADS, DefaultVertexFormat.POSITION);
        for (int axis = 0; axis < 3; axis++) {
            for (int side = -1; side <= 1; side += 2) {
                for (int corner = 0; corner < 4; corner++) {
                    float a = corner == 1 || corner == 2 ? SKY : -SKY;
                    float b = corner >= 2 ? SKY : -SKY;
                    float c = side * SKY;
                    box.addVertex(axis == 0 ? c : a, axis == 1 ? c : axis == 0 ? a : b, axis == 2 ? c : b);
                }
            }
        }
        // it is farther than what the game draws
        GL11.glEnable(GL32.GL_DEPTH_CLAMP);
        draw(box);
        GL11.glDisable(GL32.GL_DEPTH_CLAMP);
        view.popMatrix();
        RenderSystem.applyModelViewMatrix();
        RenderSystem.depthMask(true);
        RenderSystem.enableDepthTest();
        return true;
    }

    protected final void begin(float partialTick, Camera camera) {
        shader.safeGetUniform("Fury").set(fury(partialTick));
        tell(camera);
        RenderSystem.setShader(() -> shader);
        RenderSystem.setShaderTexture(0, Aura.NOISE);
        RenderSystem.disableCull();
    }

    protected static void draw(BufferBuilder shape) {
        BufferUploader.drawWithShader(shape.buildOrThrow());
        RenderSystem.enableCull();
    }

    @EventBusSubscriber(modid = CTDMod.MODID, bus = EventBusSubscriber.Bus.MOD, value = Dist.CLIENT)
    static final class Registration {
        /** Here, for none of them to be made before their own class is ready. */
        private static final List<BossSky> ALL = List.of(new PlumSky(), new BambooSky(), new TempleSky(), new InkSky(), new SunsetSky(), new GardenSky(), new StarSky(), new AzureSky(), new MoonSky(), new EclipseSky());

        private Registration() {
        }

        @SubscribeEvent
        static void onEffects(RegisterDimensionSpecialEffectsEvent event) {
            ALL.forEach(sky -> event.register(sky.world.location(), sky));
        }

        @SubscribeEvent
        static void onShaders(RegisterShadersEvent event) throws IOException {
            for (BossSky sky : ALL) {
                event.registerShader(new ShaderInstance(event.getResourceProvider(), ResourceLocation.fromNamespaceAndPath(CTDMod.MODID, sky.painted), DefaultVertexFormat.POSITION), loaded -> sky.shader = loaded);
            }
        }
    }
}
