package net.ctd.ctdmod.client.skill;

import net.ctd.ctdmod.CTDMod;
import net.ctd.ctdmod.client.ui.RoundPainter;
import net.ctd.ctdmod.client.ui.UiSkin;
import net.ctd.ctdmod.network.StarDrainPayload.State;
import net.minecraft.client.DeltaTracker;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.Mth;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.client.event.RegisterGuiLayersEvent;
import net.neoforged.neoforge.client.gui.VanillaGuiLayers;

/** Seen from behind, the body hides the arm that blackens: an arc under the middle of the screen fills instead, and breaks when it is too much. */
@EventBusSubscriber(modid = CTDMod.MODID, value = Dist.CLIENT, bus = EventBusSubscriber.Bus.MOD)
final class StarDrainGauge {
    private static final int BACK = 0xD005050B;
    private static final int CALM = 0xFF85B7EB;
    private static final int LAST = 0xFFFF4A45;
    /** How full it is when it turns red. */
    private static final float SOON = 0.75f;
    /** In pixels of the interface. */
    private static final float RADIUS = 20;
    private static final float WIDTH = 2;
    private static final float EDGE = 1;
    /** Its two ends, in turns: it fills from the left one. */
    private static final float LEFT = 0.43f;
    private static final float RIGHT = 0.07f;
    /** Ticks it takes to go, in how many pieces it breaks, and how far they fly. */
    private static final float GOES = 5;
    private static final float BREAKS = 12;
    private static final int PIECES = 3;
    private static final float CRACK = 0.02f;
    private static final float FLIES = 7;

    private StarDrainGauge() {
    }

    @SubscribeEvent
    static void onLayers(RegisterGuiLayersEvent event) {
        event.registerAbove(VanillaGuiLayers.CROSSHAIR, ResourceLocation.fromNamespaceAndPath(CTDMod.MODID, "star_drain"), StarDrainGauge::render);
    }

    private static void render(GuiGraphics graphics, DeltaTracker delta) {
        Minecraft minecraft = Minecraft.getInstance();
        if (minecraft.player == null || minecraft.options.hideGui || minecraft.options.getCameraType().isFirstPerson()) {
            return;
        }
        StarDrainLight light = StarDrainLight.of(minecraft.player);
        if (light == null) {
            return;
        }
        float partialTick = delta.getGameTimeDeltaPartialTick(false);
        float gone = light.closedFor(partialTick);
        RoundPainter painter = new RoundPainter(graphics, graphics.guiWidth() / 2f, graphics.guiHeight() / 2f);
        if (light.state() == State.EXCESS) {
            broken(painter, gone / BREAKS);
        } else if (gone < GOES) {
            float full = light.blackness(partialTick);
            arc(painter, RADIUS, RIGHT, LEFT, Mth.lerp(full, LEFT, RIGHT), full < SOON ? CALM : LAST, 1 - gone / GOES);
        }
    }

    private static void broken(RoundPainter painter, float gone) {
        if (gone >= 1) {
            return;
        }
        float piece = (LEFT - RIGHT) / PIECES;
        for (int i = 0; i < PIECES; i++) {
            float from = RIGHT + i * piece + CRACK;
            arc(painter, RADIUS + FLIES * Mth.sqrt(gone), from, from + piece - 2 * CRACK, from, LAST, 1 - gone);
        }
    }

    /** @param filled where the light ends, from the left end */
    private static void arc(RoundPainter painter, float radius, float right, float left, float filled, int color, float shown) {
        painter.band(radius - WIDTH / 2 - EDGE, radius + WIDTH / 2 + EDGE, right, left, UiSkin.fade(BACK, shown), UiSkin.fade(BACK, shown));
        painter.band(radius - WIDTH / 2, radius + WIDTH / 2, filled, left, UiSkin.fade(color, shown), UiSkin.fade(color, shown));
    }
}
