package net.ctd.ctdmod.client.vfx;

import org.joml.Vector3f;

import com.mojang.blaze3d.vertex.PoseStack;

import net.ctd.ctdmod.client.vfx.Aura.Effect;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.util.Mth;

/** A lotus of fire as tall as a house, whose petals open flat on the ground, close, and are blown away. */
public final class GiantLotus {
    private static final int PETALS = 8;
    private static final int ACROSS = 6;
    private static final int ALONG = 12;
    /** Angle of the petals from upright, at their root and then more towards their tip, in radians. */
    private static final float BUD = 0.62f;
    private static final float BUD_BEND = -1.25f;
    private static final float OPEN = 1.42f;
    private static final float OPEN_BEND = -0.62f;
    /** Sizes compared to the radius. */
    private static final float ROOT = 0.10f;
    private static final float WIDTH = 0.31f;
    /** How hollow a petal is, across. */
    private static final float HOLLOW = 0.42f;
    /** Nearer to the eyes than this, compared to its size, a light would cover the whole view. */
    private static final float BLINDING = 0.5f;
    /** Above the ground. */
    private static final float LIFT = 0.12f;

    private GiantLotus() {
    }

    /**
     * @param pose   at its centre, on the ground
     * @param radius of the open flower
     * @param open   0 (a bud) to 1
     * @param blown  how far the explosion has gone, 0 to 1
     * @param accent colour of its petals
     */
    public static void render(PoseStack pose, MultiBufferSource buffers, float radius, float open, float blown, int rgb, int accent, int seed) {
        float left = (1 - blown) * (1 - blown);
        float grown = Mth.clamp(open * 3, 0.25f, 1);
        flat(Effect.GLOW, pose, buffers, radius * (1.1f + 0.6f * blown), rgb, 0.55f * left, seed);
        for (int i = 0; i < PETALS; i++) {
            // two rows: one petal in two opens a little less
            petal(pose, buffers, i, radius * (blown > 0 ? 1 : Math.max(grown, 0.8f)), open * (i % 2 == 0 ? 1 : 0.80f), blown, accent, left, seed);
        }
        if (blown <= 0) {
            float heart = radius * Mth.lerp(open, 0.42f, 0.26f);
            facing(Effect.GLOW, pose, buffers, heart * 0.9f, heart * 1.7f, rgb, 0.45f, seed);
            for (int i = 0; i < 5; i++) {                                    // the stamens
                float angle = Mth.TWO_PI * i / 5 + 0.4f;
                float far = radius * 0.16f;
                Aura.draw(Effect.FIRE, pose, buffers, Mth.cos(angle) * far, heart * 0.55f, Mth.sin(angle) * far, heart * 0.6f, 0, accent, 0.75f, seed + i * 2);
            }
            return;
        }
        float spread = 1 - (1 - blown) * (1 - blown);
        flat(Effect.WAVE, pose, buffers, radius * (0.35f + 0.85f * spread), accent, left, seed);
        flat(Effect.WAVE, pose, buffers, radius * (0.2f + 0.65f * spread), rgb, left, seed + 1);
        facing(Effect.RAYS, pose, buffers, radius * 0.4f, radius * (0.8f + 1.1f * spread), accent, left, seed);
        facing(Effect.GLOW, pose, buffers, radius * 0.4f, radius * (0.9f + 1.1f * spread), rgb, left, seed);
        facing(Effect.SPARKS, pose, buffers, radius * 0.5f, radius * (0.6f + 0.8f * spread), accent, left, seed);
        for (int i = 0; i < 3; i++) {                                        // the pillar of fire that rises from its heart
            float size = radius * (0.75f - 0.13f * i) * (0.55f + 0.45f * spread);
            facing(Effect.FIRE, pose, buffers, size * 0.9f + radius * 0.25f * i * spread, size, i == 1 ? accent : rgb, Math.min(1, (1 - blown) * 1.8f), seed + 60 + i * 2);
        }
        int tongues = PETALS * 2;
        for (int i = 0; i < tongues; i++) {
            float angle = Mth.TWO_PI * (i + 0.5f) / tongues;
            float far = radius * (0.12f + 0.80f * spread) * (i % 2 == 0 ? 1 : 0.6f);
            float size = radius * 0.38f * (1 - 0.6f * blown);
            Aura.draw(Effect.FIRE, pose, buffers, Mth.cos(angle) * far, size * 0.8f, Mth.sin(angle) * far, size, 0, i % 2 == 0 ? rgb : accent,
                    Math.min(1, (1 - blown) * 1.6f), seed + i * 2);
        }
    }

    private static void petal(PoseStack pose, MultiBufferSource buffers, int index, float radius, float open, float blown, int rgb, float strength, int seed) {
        float angle = Mth.TWO_PI * index / PETALS;
        float cos = Mth.cos(angle);
        float sin = Mth.sin(angle);
        float length = radius * (1 - ROOT) * 1.08f;
        // the spine of the petal, bent more and more towards its tip
        float[] far = new float[ALONG + 1];
        float[] high = new float[ALONG + 1];
        float[] lean = new float[ALONG + 1];
        far[0] = radius * ROOT;
        high[0] = LIFT;
        for (int i = 0; i <= ALONG; i++) {
            float k = (float) i / ALONG;
            lean[i] = Mth.lerp(open, BUD, OPEN) + Mth.lerp(open, BUD_BEND, OPEN_BEND) * k * k + blown * 0.6f;
            if (i > 0) {
                far[i] = far[i - 1] + Mth.sin(lean[i]) * length / ALONG;
                high[i] = high[i - 1] + Mth.cos(lean[i]) * length / ALONG;
            }
        }
        float away = blown * radius * 0.45f;
        Aura.sheet(Effect.PETAL, pose, buffers, ACROSS, ALONG, (u, v, out) -> {
            int i = Math.round((v * 0.5f + 0.5f) * ALONG);
            float k = (float) i / ALONG;
            float width = radius * WIDTH * (float) Math.pow(Mth.sin(Mth.PI * (float) Math.pow(Mth.clamp(k, 0.02f, 0.995f), 0.8)), 0.7);
            float hollow = HOLLOW * width * u * u;                            // its edges rise towards the heart
            float r = far[i] - Mth.cos(lean[i]) * hollow + away;
            float y = high[i] + Mth.sin(lean[i]) * hollow + away * 0.5f;
            out.set(cos * r - sin * width * u, y, sin * r + cos * width * u);
            return strength;
        }, rgb, seed + index);
    }

    /** A light over its centre, that fades when the viewer stands in it. */
    private static void facing(Effect effect, PoseStack pose, MultiBufferSource buffers, float y, float size, int rgb, float strength, int seed) {
        float distance = pose.last().pose().transformPosition(new Vector3f(0, y, 0)).length();
        float seen = Mth.clamp(distance / (BLINDING * size) - 1, 0, 1);
        if (seen > 0) {
            Aura.draw(effect, pose, buffers, 0, y, 0, size, 0, rgb, strength * seen, seed);
        }
    }

    private static void flat(Effect effect, PoseStack pose, MultiBufferSource buffers, float size, int rgb, float strength, int seed) {
        Aura.drawFixed(effect, pose, buffers, new Vector3f(0, 0.07f, 0), new Vector3f(size, 0, 0), new Vector3f(0, 0, size), rgb, strength, seed);
    }
}
