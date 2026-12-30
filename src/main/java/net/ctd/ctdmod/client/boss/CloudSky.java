package net.ctd.ctdmod.client.boss;

import java.util.ArrayList;
import java.util.List;

import org.joml.Vector3f;

import com.mojang.blaze3d.systems.RenderSystem;
import com.mojang.blaze3d.vertex.BufferBuilder;
import com.mojang.blaze3d.vertex.DefaultVertexFormat;
import com.mojang.blaze3d.vertex.Tesselator;
import com.mojang.blaze3d.vertex.VertexFormat;

import net.ctd.ctdmod.CTDMod;
import net.ctd.ctdmod.client.fx.WorldEffects;
import net.minecraft.client.Camera;
import net.minecraft.client.Minecraft;
import net.minecraft.resources.ResourceKey;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.Vec3;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.client.event.RenderLevelStageEvent;

/** A sky over a sea of clouds: its shader paints both, and is told how high the eyes are over them. */
abstract class CloudSky extends BossSky {
    /** Height of the clouds, and of the thin ones over them that hide where the ground goes in, in blocks. */
    private static final float CLOUDS = 66;
    private static final float[] MIST = {2.5f, 5, 8};
    private static final float SHEET = 230;
    private static final List<CloudSky> ALL = new ArrayList<>();

    protected CloudSky(ResourceKey<Level> world, String painted, Vec3 angry, Vector3f calmLight, Vector3f angryLight) {
        super(world, painted, angry, calmLight, angryLight);
        ALL.add(this);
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

    /** Apart from the sky itself: the game refuses a listener whose parent is one too. */
    @EventBusSubscriber(modid = CTDMod.MODID, value = Dist.CLIENT)
    static final class Clouds {
        private Clouds() {
        }

        /** Once what stands in them is there: its foot is under the clouds. */
        @SubscribeEvent
        static void onStage(RenderLevelStageEvent event) {
            if (event.getStage() == RenderLevelStageEvent.Stage.AFTER_PARTICLES) {
                ALL.stream().filter(sky -> sky.shader != null && sky.isIn(Minecraft.getInstance().level)).forEach(sky -> sky.sea(event));
            }
        }
    }
}
