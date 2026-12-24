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
        Blast.flat(Effect.GLOW, pose, buffers, radius * (1.1f + 0.6f * blown), rgb, 0.55f * left, seed);
        for (int i = 0; i < PETALS; i++) {
            // two rows: one petal in two opens a little less
            petal(pose, buffers, i, radius * (blown > 0 ? 1 : Math.max(grown, 0.8f)), open * (i % 2 == 0 ? 1 : 0.80f), blown, accent, left, seed);
        }
        if (blown <= 0) {
            float heart = radius * Mth.lerp(open, 0.42f, 0.26f);
            Blast.facing(Effect.GLOW, pose, buffers, heart * 0.9f, heart * 1.7f, rgb, 0.45f, seed);
            for (int i = 0; i < 5; i++) {                                    // the stamens
                float angle = Mth.TWO_PI * i / 5 + 0.4f;
                float far = radius * 0.16f;
                Aura.draw(Effect.FIRE, pose, buffers, Mth.cos(angle) * far, heart * 0.55f, Mth.sin(angle) * far, heart * 0.6f, 0, accent, 0.75f, seed + i * 2);
            }
            return;
        }
        Blast.render(pose, buffers, radius, blown, rgb, accent, seed);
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
}
