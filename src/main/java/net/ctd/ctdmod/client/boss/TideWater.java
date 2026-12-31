package net.ctd.ctdmod.client.boss;

import java.io.IOException;

import com.mojang.blaze3d.vertex.DefaultVertexFormat;

import net.ctd.ctdmod.CTDMod;
import net.ctd.ctdmod.client.fx.WorldEffects;
import net.ctd.ctdmod.combat.foe.boss.world.Places;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.ShaderInstance;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.phys.Vec3;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.client.event.RegisterShadersEvent;
import net.neoforged.neoforge.client.event.RenderLevelStageEvent;

/** The sea of the lord of the tide: black, still, and the moon lies on it. */
@EventBusSubscriber(modid = CTDMod.MODID, value = Dist.CLIENT)
final class TideWater {
    /** Where it lies over the ground, in blocks. */
    private static final float OVER = 0.014f;

    private static MoonSky sky;
    private static ShaderInstance shader;

    private TideWater() {
    }

    static void lieUnder(MoonSky above) {
        sky = above;
    }

    @SubscribeEvent
    static void onStage(RenderLevelStageEvent event) {
        if (event.getStage() != RenderLevelStageEvent.Stage.AFTER_CUTOUT_BLOCKS || shader == null || sky == null || !sky.isIn(Minecraft.getInstance().level)) {
            return;
        }
        Vec3 eye = event.getCamera().getPosition();
        Vec3 middle = Places.near(eye);
        float partialTick = event.getPartialTick().getGameTimeDeltaPartialTick(false);
        shader.safeGetUniform("Middle").set((float) (middle.x - eye.x), (float) (middle.z - eye.z));
        shader.safeGetUniform("Fury").set(sky.fury(partialTick));
        shader.safeGetUniform("Dark").set(WorldEffects.gloom(eye, partialTick));
        WaterSheet.lay(event, shader, (float) (middle.y + OVER - eye.y));
    }

    @EventBusSubscriber(modid = CTDMod.MODID, bus = EventBusSubscriber.Bus.MOD, value = Dist.CLIENT)
    static final class Registration {
        private Registration() {
        }

        @SubscribeEvent
        static void onShaders(RegisterShadersEvent event) throws IOException {
            event.registerShader(new ShaderInstance(event.getResourceProvider(), ResourceLocation.fromNamespaceAndPath(CTDMod.MODID, "tide_water"), DefaultVertexFormat.POSITION), loaded -> shader = loaded);
        }
    }
}
