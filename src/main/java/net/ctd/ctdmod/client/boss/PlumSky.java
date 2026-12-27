package net.ctd.ctdmod.client.boss;

import java.io.IOException;

import org.joml.Matrix4f;
import org.joml.Matrix4fStack;
import org.joml.Vector3f;

import com.mojang.blaze3d.systems.RenderSystem;
import com.mojang.blaze3d.vertex.BufferBuilder;
import com.mojang.blaze3d.vertex.BufferUploader;
import com.mojang.blaze3d.vertex.DefaultVertexFormat;
import com.mojang.blaze3d.vertex.Tesselator;
import com.mojang.blaze3d.vertex.VertexFormat;

import net.ctd.ctdmod.CTDMod;
import net.ctd.ctdmod.client.fx.FxBrush;
import net.ctd.ctdmod.client.fx.WorldEffect;
import net.ctd.ctdmod.client.fx.WorldEffects;
import net.ctd.ctdmod.client.forge.weapon.LightBrush;
import net.ctd.ctdmod.client.skill.art.Petals;
import net.ctd.ctdmod.client.vfx.Aura;
import net.ctd.ctdmod.combat.foe.WanderingCultivator;
import net.ctd.ctdmod.skill.art.ArtColor;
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
import net.neoforged.neoforge.client.event.RenderLevelStageEvent;

/** The sky of the world of the head of Mount Hua: a morning over a sea of clouds, that turns red when they hold nothing back any more. */
@EventBusSubscriber(modid = CTDMod.MODID, value = Dist.CLIENT)
final class PlumSky extends DimensionSpecialEffects {
    private static final ResourceLocation ID = ResourceLocation.fromNamespaceAndPath(CTDMod.MODID, "plum_peak");
    private static final Vec3 ANGRY = new Vec3(0.42, 0.06, 0.09);
    private static final Vector3f FULL = new Vector3f(1);
    /** What is left of the light then. */
    private static final Vector3f RED = new Vector3f(0.95f, 0.52f, 0.50f);
    /** The phase from which the sky is red, and how much of that comes in a tick. */
    private static final int LAST = 2;
    private static final float TURNS = 0.02f;
    /** Height of the clouds, and of the thin ones over them that hide where the mountain goes in, in blocks. */
    private static final float CLOUDS = 66;
    private static final float[] MIST = {2.5f, 5, 8};
    private static final float SHEET = 230;
    private static final float SKY = 10;

    private static ShaderInstance shader;
    private static float fury;
    private static float furyBefore;
    private static Wind wind;

    private PlumSky() {
        super(Float.NaN, true, SkyType.NONE, false, false);
    }

    @Override
    public Vec3 getBrightnessDependentFogColor(Vec3 color, float brightness) {
        return color.lerp(ANGRY, fury);
    }

    @Override
    public boolean isFoggyAt(int x, int y) {
        return false;
    }

    /** The whole place takes the colour of the sky. */
    @Override
    public void adjustLightmapColors(ClientLevel level, float partialTick, float skyDarken, float flicker, float skyLight, int x, int y, Vector3f colors) {
        float angry = Mth.lerp(partialTick, furyBefore, fury);
        colors.min(FULL);                                                        // the game only cuts it down later: it would hide the red
        colors.mul(Mth.lerp(angry, 1, RED.x), Mth.lerp(angry, 1, RED.y), Mth.lerp(angry, 1, RED.z));
    }

    private static boolean isHere(ClientLevel level) {
        return level != null && level.dimension() == PetalVeil.PLUM_PEAK;
    }

    @SubscribeEvent
    static void onTick(ClientTickEvent.Post event) {
        Minecraft minecraft = Minecraft.getInstance();
        if (!isHere(minecraft.level)) {
            fury = 0;
            furyBefore = 0;
            wind = null;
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
        if (wind == null || wind.level != minecraft.level) {
            wind = new Wind(minecraft.level);
            WorldEffects.add(wind);
        }
    }

    // ------------------------------------------------------------------ the sky and the clouds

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
        begin(partialTick, camera, CLOUDS, false);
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
        draw(box);
        view.popMatrix();
        RenderSystem.applyModelViewMatrix();
        RenderSystem.depthMask(true);
        RenderSystem.enableDepthTest();
        return true;
    }

    /** Once the mountain is there: its foot is under the clouds. */
    @SubscribeEvent
    static void onStage(RenderLevelStageEvent event) {
        if (event.getStage() != RenderLevelStageEvent.Stage.AFTER_PARTICLES || shader == null || !isHere(Minecraft.getInstance().level)) {
            return;
        }
        float partialTick = event.getPartialTick().getGameTimeDeltaPartialTick(false);
        RenderSystem.enableDepthTest();
        RenderSystem.disableBlend();
        sheet(event, partialTick, CLOUDS, false);
        RenderSystem.enableBlend();
        RenderSystem.defaultBlendFunc();
        RenderSystem.depthMask(false);
        for (float over : MIST) {
            sheet(event, partialTick, CLOUDS + over, true);
        }
        RenderSystem.depthMask(true);
        RenderSystem.disableBlend();
    }

    private static void sheet(RenderLevelStageEvent event, float partialTick, float height, boolean veil) {
        float y = (float) (height - event.getCamera().getPosition().y);
        if (y > -0.5f) {
            return;                                                                 // the eyes are in it
        }
        begin(partialTick, event.getCamera(), height, veil);
        // the sky behind was darkened as a whole
        shader.safeGetUniform("Gloom").set(WorldEffects.gloom(event.getCamera().getPosition(), partialTick));
        shader.safeGetUniform("Dark").set(WorldEffects.dark());
        BufferBuilder flat = Tesselator.getInstance().begin(VertexFormat.Mode.QUADS, DefaultVertexFormat.POSITION);
        flat.addVertex(-SHEET, y, -SHEET);
        flat.addVertex(-SHEET, y, SHEET);
        flat.addVertex(SHEET, y, SHEET);
        flat.addVertex(SHEET, y, -SHEET);
        draw(flat);
    }

    private static void begin(float partialTick, Camera camera, float height, boolean veil) {
        Vec3 eyes = camera.getPosition();
        shader.safeGetUniform("Fury").set(Mth.lerp(partialTick, furyBefore, fury));
        shader.safeGetUniform("Above").set(Math.max(1, (float) eyes.y - height));
        shader.safeGetUniform("Drift").set((float) eyes.x, (float) eyes.z);
        shader.safeGetUniform("Gloom").set(0f);
        shader.safeGetUniform("Veil").set(veil ? 1f : 0f);
        RenderSystem.setShader(() -> shader);
        RenderSystem.setShaderTexture(0, Aura.NOISE);
        RenderSystem.disableCull();
    }

    private static void draw(BufferBuilder shape) {
        BufferUploader.drawWithShader(shape.buildOrThrow());
        RenderSystem.enableCull();
    }

    // ------------------------------------------------------------------ petals in the wind

    /** They cross the place all the time; it also darkens the day when the sky is red. */
    private static final class Wind implements WorldEffect {
        private static final int MANY = 5;
        private static final double AROUND = 22;
        private static final Vec3 BLOWS = new Vec3(0.34, 0.03, 0.16);
        private static final float DARK = 0.45f;

        private final ClientLevel level;
        private final Petals petals = new Petals(new ArtColor(0xF58CB0, 0xFFD9E6), LightBrush.Light.PETAL);

        private Wind(ClientLevel level) {
            this.level = level;
        }

        private static Vec3 eyes() {
            return Minecraft.getInstance().gameRenderer.getMainCamera().getPosition();
        }

        @Override
        public void tick() {
            Vec3 eyes = eyes();
            for (int i = 0; i < MANY; i++) {
                petals.fling(eyes.add((petals.draw() * 2 - 1.3) * AROUND, petals.draw() * 12 - 3, (petals.draw() * 2 - 1.2) * AROUND), BLOWS.scale(1 + fury), 0.08);
            }
            petals.tick();
        }

        @Override
        public boolean isOver() {
            return Minecraft.getInstance().level != level;
        }

        @Override
        public void render(FxBrush fx, float partialTick) {
            LightBrush light = new LightBrush(new Matrix4f());
            petals.draw(fx, light, partialTick);
            light.paint();
        }

        @Override
        public float gloom(float partialTick) {
            return DARK * fury;
        }

        @Override
        public Vec3 center() {
            return eyes();
        }

        @Override
        public double reach() {
            return 64;
        }
    }

    @EventBusSubscriber(modid = CTDMod.MODID, bus = EventBusSubscriber.Bus.MOD, value = Dist.CLIENT)
    static final class Registration {
        private Registration() {
        }

        @SubscribeEvent
        static void onEffects(RegisterDimensionSpecialEffectsEvent event) {
            event.register(ID, new PlumSky());
        }

        @SubscribeEvent
        static void onShaders(RegisterShadersEvent event) throws IOException {
            event.registerShader(new ShaderInstance(event.getResourceProvider(), ID.withPath("plum_sky"), DefaultVertexFormat.POSITION), loaded -> shader = loaded);
        }
    }
}
