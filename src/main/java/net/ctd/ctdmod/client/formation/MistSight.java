package net.ctd.ctdmod.client.formation;

import com.mojang.blaze3d.shaders.FogShape;

import net.ctd.ctdmod.CTDMod;
import net.ctd.ctdmod.formation.SightLimits;
import net.ctd.ctdmod.network.MistPayload;
import net.minecraft.client.Minecraft;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.util.Mth;
import net.minecraft.world.level.Level;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.client.event.ClientPlayerNetworkEvent;
import net.neoforged.neoforge.client.event.ClientTickEvent;
import net.neoforged.neoforge.client.event.ViewportEvent;

/** The mist that surrounds a player caught in a formation, see {@link MistPayload}. */
@EventBusSubscriber(modid = CTDMod.MODID, value = Dist.CLIENT)
public final class MistSight {
    /** Share of the way the mist comes or goes at each tick. */
    private static final float SPEED = 0.15f;
    private static final float ALMOST = 0.01f;
    /** The mist starts at this share of the sight. */
    private static final float START = 0.3f;
    private static final float RED = 0.80f;
    private static final float GREEN = 0.84f;
    private static final float BLUE = 0.88f;
    /** Share of its brightness the mist keeps in the dark. */
    private static final float DARKEST = 0.12f;

    private static final SightLimits LIMITS = new SightLimits();
    /** The last one, also while the mist goes away. */
    private static float sight;
    /** From 0 without mist to 1. */
    private static float thickness;
    private static float lastThickness;

    private MistSight() {
    }

    public static void handle(MistPayload payload, Level level) {
        LIMITS.set(payload.core(), payload.sight(), level.getGameTime() + payload.ticks());
    }

    @SubscribeEvent
    public static void onTick(ClientTickEvent.Post event) {
        Level level = Minecraft.getInstance().level;
        if (level == null) {
            return;
        }
        float shortest = LIMITS.at(level.getGameTime());
        float goal = Float.isFinite(shortest) ? 1 : 0;
        if (goal > 0) {
            sight = shortest;
        }
        lastThickness = thickness;
        thickness = Mth.lerp(SPEED, thickness, goal);
        if (Math.abs(goal - thickness) < ALMOST) {
            thickness = goal;
        }
    }

    private static float thicknessAt(double partialTick) {
        return Mth.lerp((float) partialTick, lastThickness, thickness);
    }

    @SubscribeEvent
    public static void onFog(ViewportEvent.RenderFog event) {
        float mist = thicknessAt(event.getPartialTick());
        if (mist <= 0) {
            return;
        }
        // Closer and closer: the last blocks matter as much as the first hundred
        float far = Math.min(event.getFarPlaneDistance(),
                sight * (float) Math.pow(Math.max(1, event.getFarPlaneDistance() / sight), 1 - mist));
        event.setFarPlaneDistance(far);
        event.setNearPlaneDistance(Math.min(event.getNearPlaneDistance(), far * START));
        event.setFogShape(FogShape.SPHERE);
        event.setCanceled(true);
    }

    @SubscribeEvent
    public static void onFogColor(ViewportEvent.ComputeFogColor event) {
        float mist = thicknessAt(event.getPartialTick());
        ClientLevel level = Minecraft.getInstance().level;
        if (mist <= 0 || level == null) {
            return;
        }
        float light = Mth.lerp(1 - level.getSkyDarken((float) event.getPartialTick()), 1, DARKEST);
        event.setRed(Mth.lerp(mist, event.getRed(), RED * light));
        event.setGreen(Mth.lerp(mist, event.getGreen(), GREEN * light));
        event.setBlue(Mth.lerp(mist, event.getBlue(), BLUE * light));
    }

    @SubscribeEvent
    public static void onLoggingOut(ClientPlayerNetworkEvent.LoggingOut event) {
        LIMITS.clear();
        thickness = 0;
        lastThickness = 0;
    }
}
