package net.ctd.ctdmod.client.season.beast;

import com.mojang.blaze3d.platform.GlStateManager;
import com.mojang.blaze3d.systems.RenderSystem;
import net.ctd.ctdmod.CTDMod;
import net.ctd.ctdmod.season.beast.DivineBeast;
import net.minecraft.client.DeltaTracker;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.util.Mth;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.client.event.ClientTickEvent;
import net.neoforged.neoforge.client.event.RegisterGuiLayersEvent;

/** What one feels under the eyes of a divine beast: the edges of the view get dark, and one hears one's own heart. Gone once it bows or blesses. */
@EventBusSubscriber(modid = CTDMod.MODID, value = Dist.CLIENT)
public final class BeastDread {
    private static final ResourceLocation EDGES = ResourceLocation.withDefaultNamespace("textures/misc/vignette.png");
    /** From this many blocks, and at its most at this many. */
    private static final double FAR = 38;
    private static final double CLOSE = 9;
    /** Less in a fight, for the signs on the ground to be seen. */
    private static final float IN_FIGHT = 0.5f;
    private static final float DARKEST = 0.8f;
    private static final float EASES = 0.06f;
    /** Ticks from one beat to the next, from afar then close to it. */
    private static final float SLOW = 34;
    private static final float QUICK = 15;
    private static final float BEATS_FROM = 0.12f;

    private static float dread;
    private static float before;
    /** From 1 at a beat back to 0. */
    private static float beat;
    private static float next;

    private BeastDread() {
    }

    /** How much this one is to be feared from here, 0 to 1. */
    private static float of(DivineBeast beast, LocalPlayer player) {
        float close = (float) Mth.clamp((FAR - beast.distanceTo(player)) / (FAR - CLOSE), 0, 1);
        return switch (beast.mode()) {
            case WATCHES -> close;
            case FIGHTS -> Math.max(close, 0.4f) * IN_FIGHT;
            default -> 0;
        };
    }

    @SubscribeEvent
    static void onTick(ClientTickEvent.Post event) {
        Minecraft minecraft = Minecraft.getInstance();
        LocalPlayer player = minecraft.player;
        if (player == null || minecraft.level == null) {
            dread = 0;
            before = 0;
            return;
        }
        if (minecraft.isPaused()) {
            return;
        }
        float wanted = 0;
        for (DivineBeast beast : minecraft.level.getEntitiesOfClass(DivineBeast.class, player.getBoundingBox().inflate(FAR))) {
            wanted = Math.max(wanted, beast.isAlive() ? of(beast, player) : 0);
        }
        before = dread;
        dread += (wanted - dread) * EASES;
        beat *= 0.86f;
        next -= 1;
        if (dread > BEATS_FROM && next <= 0) {
            next = Mth.lerp(dread, SLOW, QUICK);
            beat = 1;
            player.playSound(SoundEvents.WARDEN_HEARTBEAT, 0.35f + 0.65f * dread, 0.8f + 0.2f * dread);
        }
    }

    private static void render(GuiGraphics graphics, DeltaTracker delta) {
        Minecraft minecraft = Minecraft.getInstance();
        float seen = Mth.lerp(delta.getGameTimeDeltaPartialTick(false), before, dread) * minecraft.options.screenEffectScale().get().floatValue();
        if (seen < 0.01f || !minecraft.options.getCameraType().isFirstPerson() && minecraft.options.hideGui) {
            return;
        }
        float dark = Math.min(1, seen * (DARKEST + 0.2f * beat));
        RenderSystem.disableDepthTest();
        RenderSystem.depthMask(false);
        RenderSystem.enableBlend();
        // this picture is bright where it takes light away; a little red stays
        RenderSystem.blendFuncSeparate(GlStateManager.SourceFactor.ZERO, GlStateManager.DestFactor.ONE_MINUS_SRC_COLOR, GlStateManager.SourceFactor.ONE, GlStateManager.DestFactor.ZERO);
        graphics.setColor(dark * 0.82f, dark, dark, 1);
        graphics.blit(EDGES, 0, 0, -90, 0, 0, graphics.guiWidth(), graphics.guiHeight(), graphics.guiWidth(), graphics.guiHeight());
        graphics.setColor(1, 1, 1, 1);
        RenderSystem.defaultBlendFunc();
        RenderSystem.disableBlend();
        RenderSystem.depthMask(true);
        RenderSystem.enableDepthTest();
    }

    @EventBusSubscriber(modid = CTDMod.MODID, value = Dist.CLIENT, bus = EventBusSubscriber.Bus.MOD)
    static final class Layer {
        private Layer() {
        }

        @SubscribeEvent
        static void onLayers(RegisterGuiLayersEvent event) {
            event.registerBelowAll(ResourceLocation.fromNamespaceAndPath(CTDMod.MODID, "beast_dread"), BeastDread::render);
        }
    }
}
