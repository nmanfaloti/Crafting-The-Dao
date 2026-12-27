package net.ctd.ctdmod.client.boss;


import org.joml.Matrix4f;
import org.joml.Vector3f;

import com.mojang.blaze3d.systems.RenderSystem;
import com.mojang.blaze3d.vertex.BufferBuilder;
import com.mojang.blaze3d.vertex.DefaultVertexFormat;
import com.mojang.blaze3d.vertex.Tesselator;
import com.mojang.blaze3d.vertex.VertexFormat;

import net.ctd.ctdmod.CTDMod;
import net.ctd.ctdmod.client.fx.FxBrush;
import net.ctd.ctdmod.client.fx.WorldEffect;
import net.ctd.ctdmod.client.fx.WorldEffects;
import net.ctd.ctdmod.client.forge.weapon.LightBrush;
import net.ctd.ctdmod.client.skill.art.Petals;
import net.ctd.ctdmod.skill.art.ArtColor;
import net.minecraft.client.Camera;
import net.minecraft.client.Minecraft;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.resources.ResourceKey;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.Vec3;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.client.event.RenderLevelStageEvent;

/** The sky of the world of the head of Mount Hua: a morning over a sea of clouds, that turns red when they hold nothing back any more. */
final class PlumSky extends BossSky {
    static final ResourceKey<Level> WORLD = world("plum_peak");
    /** Height of the clouds, and of the thin ones over them that hide where the mountain goes in, in blocks. */
    private static final float CLOUDS = 66;
    private static final float[] MIST = {2.5f, 5, 8};
    private static final float SHEET = 230;

    private static PlumSky now;

    PlumSky() {
        super(WORLD, "plum_sky", new Vec3(0.42, 0.06, 0.09), new Vector3f(1), new Vector3f(0.95f, 0.52f, 0.50f));
        now = this;
    }

    @Override
    protected WorldEffect air(ClientLevel level) {
        return new Wind(level);
    }

    @Override
    protected void tell(Camera camera) {
        over(camera, CLOUDS, false);
        shader.safeGetUniform("Drift").set((float) camera.getPosition().x, (float) camera.getPosition().z);
        shader.safeGetUniform("Gloom").set(0f);
    }

    private void over(Camera camera, float height, boolean veil) {
        shader.safeGetUniform("Above").set(Math.max(1, (float) camera.getPosition().y - height));
        shader.safeGetUniform("Veil").set(veil ? 1f : 0f);
    }

    // ------------------------------------------------------------------ the clouds

    private void sea(RenderLevelStageEvent event) {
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

    private void sheet(RenderLevelStageEvent event, float partialTick, float height, boolean veil) {
        float y = (float) (height - event.getCamera().getPosition().y);
        if (y > -0.5f) {
            return;                                                                 // the eyes are in it
        }
        begin(partialTick, event.getCamera());
        over(event.getCamera(), height, veil);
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

    // ------------------------------------------------------------------ petals in the wind

    /** They cross the place all the time; it also darkens the day when the sky is red. */
    private final class Wind implements WorldEffect {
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
                petals.fling(eyes.add((petals.draw() * 2 - 1.3) * AROUND, petals.draw() * 12 - 3, (petals.draw() * 2 - 1.2) * AROUND), BLOWS.scale(1 + fury(1)), 0.08);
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
            return DARK * fury(partialTick);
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

    /** Apart from the sky itself: the game refuses a listener whose parent is one too. */
    @EventBusSubscriber(modid = CTDMod.MODID, value = Dist.CLIENT)
    static final class Clouds {
        private Clouds() {
        }

        /** Once the mountain is there: its foot is under the clouds. */
        @SubscribeEvent
        static void onStage(RenderLevelStageEvent event) {
            if (event.getStage() == RenderLevelStageEvent.Stage.AFTER_PARTICLES && now != null && now.shader != null && now.isIn(Minecraft.getInstance().level)) {
                now.sea(event);
            }
        }
    }
}
