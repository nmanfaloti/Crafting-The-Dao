package net.ctd.ctdmod.client.season.beast;

import com.mojang.blaze3d.platform.GlStateManager;
import com.mojang.blaze3d.vertex.DefaultVertexFormat;
import java.io.IOException;
import java.util.Optional;
import net.ctd.ctdmod.CTDMod;
import net.ctd.ctdmod.client.season.SkyDome;
import net.ctd.ctdmod.season.beast.DragonVisits;
import net.minecraft.client.Minecraft;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.client.renderer.ShaderInstance;
import net.minecraft.core.BlockPos;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.util.Mth;
import net.minecraft.world.phys.Vec3;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.client.event.ClientTickEvent;
import net.neoforged.neoforge.client.event.RegisterShadersEvent;
import net.neoforged.neoforge.client.event.RenderLevelStageEvent;
import net.neoforged.neoforge.client.event.ViewportEvent;

/** The signs of the Azure Dragon: the sky turns to jade and its clouds wind around where it is, and its cry comes from there. */
@EventBusSubscriber(modid = CTDMod.MODID, value = Dist.CLIENT)
public final class AzureSky {
    private static final float COMES = 0.008f;
    private static final float TICKS = 20;
    private static final int LOOP = 72_000;
    /** Ticks after the first sign, then between two cries, and how close it is no longer heard as from afar. */
    private static final int FIRST_CRY = 50;
    private static final int CRIES = 500;
    private static final double CLOSE = 60;
    private static final double HEARD_FROM = 14;
    /** How high in the sky the eye of the clouds is, for one unit away. */
    private static final double HIGH = 0.55;

    private static ShaderInstance shader;
    private static float shown;
    private static float shownBefore;
    private static Vec3 toward = new Vec3(0, 1, 0);
    private static int cry = FIRST_CRY;

    private AzureSky() {
    }

    @SubscribeEvent
    static void onTick(ClientTickEvent.Post event) {
        Minecraft game = Minecraft.getInstance();
        ClientLevel level = game.level;
        if (level == null || game.player == null) {
            shown = 0;
            shownBefore = 0;
            DragonVisits.forget();
            return;
        }
        if (game.isPaused()) {
            return;
        }
        Optional<BlockPos> place = DragonVisits.place(level);
        shownBefore = shown;
        shown = Mth.clamp(shown + (place.isPresent() ? COMES : -COMES), 0, 1);
        if (place.isEmpty()) {
            cry = FIRST_CRY;
            return;
        }
        Vec3 eyes = game.player.getEyePosition();
        Vec3 way = place.get().getCenter().subtract(eyes).multiply(1, 0, 1);
        double far = way.length();
        Vec3 flat = far < 1 ? Vec3.ZERO : way.scale(Math.min(1, far / CLOSE) / far);        // over the head of who is under it
        toward = toward.lerp(flat.add(0, HIGH + 1 - Math.min(1, far / CLOSE), 0).normalize(), 0.05).normalize();
        if (--cry <= 0) {
            cry = CRIES + level.random.nextInt(CRIES);
            if (far > CLOSE) {
                Vec3 at = eyes.add(way.normalize().scale(HEARD_FROM));
                level.playLocalSound(at.x, at.y + 5, at.z, SoundEvents.ENDER_DRAGON_GROWL, SoundSource.WEATHER, 1.6f, 0.55f, false);
                level.playLocalSound(at.x, at.y + 5, at.z, SoundEvents.LIGHTNING_BOLT_THUNDER, SoundSource.WEATHER, 0.8f, 0.5f, false);
            }
        }
    }

    @SubscribeEvent
    static void onSky(RenderLevelStageEvent event) {
        if (event.getStage() != RenderLevelStageEvent.Stage.AFTER_SKY || shader == null || shown <= 0) {
            return;
        }
        float partialTick = event.getPartialTick().getGameTimeDeltaPartialTick(false);
        ClientLevel level = Minecraft.getInstance().level;
        shader.safeGetUniform("Seconds").set((level.getGameTime() % LOOP + partialTick) / TICKS);
        shader.safeGetUniform("Shown").set(Mth.lerp(partialTick, shownBefore, shown));
        shader.safeGetUniform("Day").set(Mth.clamp(level.getSkyDarken(partialTick) * 1.25f - 0.25f, 0, 1));
        shader.safeGetUniform("Toward").set((float) toward.x, (float) toward.y, (float) toward.z);
        SkyDome.draw(event.getModelViewMatrix(), shader, GlStateManager.DestFactor.ONE_MINUS_SRC_ALPHA);
    }

    /** The horizon takes the colour of the sky, as bright as it was. */
    @SubscribeEvent
    static void onFog(ViewportEvent.ComputeFogColor event) {
        if (shown > 0) {
            float bright = (event.getRed() + event.getGreen() + event.getBlue()) / 3;
            event.setRed(Mth.lerp(0.75f * shown, event.getRed(), bright * 0.52f));
            event.setGreen(Mth.lerp(0.75f * shown, event.getGreen(), bright * 1.12f));
            event.setBlue(Mth.lerp(0.75f * shown, event.getBlue(), bright * 1.06f));
        }
    }

    public static void register(RegisterShadersEvent event) {
        try {
            event.registerShader(new ShaderInstance(event.getResourceProvider(), ResourceLocation.fromNamespaceAndPath(CTDMod.MODID, "azure_sky"), DefaultVertexFormat.POSITION), loaded -> shader = loaded);
        } catch (IOException e) {
            throw new IllegalStateException("azure_sky", e);
        }
    }
}
