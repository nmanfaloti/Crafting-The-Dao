package net.ctd.ctdmod.client.render.formation.rift;

import org.joml.Vector3f;

import com.mojang.blaze3d.platform.NativeImage;

import net.ctd.ctdmod.formation.teleportation.RiftView;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.DimensionSpecialEffects;
import net.minecraft.client.renderer.LightTexture;
import net.minecraft.client.renderer.texture.DynamicTexture;
import net.minecraft.util.Mth;
import net.minecraft.world.level.biome.Biome;
import net.minecraft.world.level.dimension.DimensionType;
import net.minecraft.world.phys.Vec3;

/** Colours of the sky, of the mist and of the light on the other side of a rift, at the present hour there. */
final class RiftSky {
    private static final Vec3 MIST = new Vec3(0.50, 0.26, 0.85);
    private static final double MIST_IN_FOG = 0.22;
    private static final double MIST_IN_SKY = 0.12;
    /** The sky is not fully black at night. */
    private static final double NIGHT = 0.06;
    private static final int LIGHT_LEVELS = 16;

    private final DimensionType dimension;
    private final DimensionSpecialEffects effects;
    private final Biome biome;
    private DynamicTexture light;
    private long lightTime = Long.MIN_VALUE;

    RiftSky(RiftView view) {
        dimension = view.dimension().value();
        effects = DimensionSpecialEffects.forType(dimension);
        biome = view.biome(RiftView.RADIUS, RiftView.DEPTH, RiftView.RADIUS).value();
    }

    /** How bright the day is, from 0 to 1. */
    private float daylight() {
        float turn = dimension.timeOfDay(Minecraft.getInstance().level.getDayTime());
        return Mth.clamp(Mth.cos(turn * Mth.TWO_PI) * 2 + 0.5f, 0, 1);
    }

    /** Colour of what is far away. */
    Vec3 mist() {
        double bright = dimension.hasSkyLight() ? Mth.lerp(daylight(), NIGHT, 1) : 1;
        return effects.getBrightnessDependentFogColor(Vec3.fromRGB24(biome.getFogColor()), daylight())
                .lerp(MIST.scale(bright), MIST_IN_FOG);
    }

    /** Colour of the top of the sky. */
    Vec3 zenith() {
        if (!dimension.hasSkyLight()) {
            return mist();
        }
        double bright = Mth.lerp(daylight(), NIGHT, 1);
        return Vec3.fromRGB24(biome.getSkyColor()).lerp(MIST, MIST_IN_SKY).scale(bright);
    }

    /** Whether it is the sky of the secret rooms, which is a picture and has no mist. */
    boolean isStarry() {
        return effects instanceof GrainSky;
    }

    /** Whether the light of the game cannot be used, as it is the one of another dimension. */
    boolean needsOwnLight() {
        return Minecraft.getInstance().level.dimensionType() != dimension;
    }

    /** Picture giving the colour of each light level there, like the one of {@link LightTexture}. */
    int lightTexture() {
        long time = Minecraft.getInstance().level.getGameTime();
        if (light == null) {
            light = new DynamicTexture(LIGHT_LEVELS, LIGHT_LEVELS, false);
            light.setFilter(true, false);
        }
        if (time != lightTime) {
            lightTime = time;
            paintLight(light.getPixels());
            light.upload();
        }
        return light.getId();
    }

    /** The formula of {@link LightTexture#updateLightTexture}, without the effects of potions and storms. */
    private void paintLight(NativeImage pixels) {
        float day = daylight() * 0.8f + 0.2f;
        float gamma = Minecraft.getInstance().options.gamma().get().floatValue();
        Vector3f skyColor = new Vector3f(day, day, 1).lerp(new Vector3f(1), 0.35f);
        for (int sky = 0; sky < LIGHT_LEVELS; sky++) {
            float skyLight = LightTexture.getBrightness(dimension, sky) * (day * 0.95f + 0.05f);
            for (int block = 0; block < LIGHT_LEVELS; block++) {
                float lamp = LightTexture.getBrightness(dimension, block) * 1.5f;
                Vector3f color = new Vector3f(lamp, lamp * ((lamp * 0.6f + 0.4f) * 0.6f + 0.4f),
                        lamp * (lamp * lamp * 0.6f + 0.4f));
                if (effects.forceBrightLightmap()) {
                    color.lerp(new Vector3f(0.99f, 1.12f, 1), 0.25f);
                } else {
                    color.add(new Vector3f(skyColor).mul(skyLight)).lerp(new Vector3f(0.75f), 0.04f);
                }
                clamp(color);
                color.lerp(new Vector3f(brighten(color.x), brighten(color.y), brighten(color.z)), gamma);
                clamp(color.lerp(new Vector3f(0.75f), 0.04f)).mul(255);
                pixels.setPixelRGBA(block, sky,
                        0xFF000000 | (int) color.z << 16 | (int) color.y << 8 | (int) color.x);
            }
        }
    }

    private static float brighten(float color) {
        float dark = 1 - color;
        return 1 - dark * dark * dark * dark;
    }

    private static Vector3f clamp(Vector3f color) {
        return color.max(new Vector3f(0)).min(new Vector3f(1));
    }

    void close() {
        if (light != null) {
            light.close();
            light = null;
        }
    }
}
