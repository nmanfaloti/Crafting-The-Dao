package net.ctd.ctdmod.client.vfx;

import org.joml.Vector3f;

import com.mojang.blaze3d.vertex.PoseStack;

import net.ctd.ctdmod.client.vfx.Aura.Effect;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.util.Mth;

/** An explosion of fire on the ground: rings that run away, a pillar that rises, tongues thrown all round. */
public final class Blast {
    private static final int TONGUES = 16;
    private static final int PILLAR = 3;
    /** Nearer to the eyes than this, compared to its size, a light would cover the whole view. */
    private static final float BLINDING = 0.5f;
    /** Above the ground. */
    private static final float LIFT = 0.07f;

    private Blast() {
    }

    /**
     * @param pose  at its centre, on the ground
     * @param blown how far it has gone, 0 to 1
     */
    public static void render(PoseStack pose, MultiBufferSource buffers, float radius, float blown, int rgb, int accent, int seed) {
        float left = (1 - blown) * (1 - blown);
        float spread = 1 - left;
        flat(Effect.WAVE, pose, buffers, radius * (0.35f + 0.85f * spread), accent, left, seed);
        flat(Effect.WAVE, pose, buffers, radius * (0.2f + 0.65f * spread), rgb, left, seed + 1);
        facing(Effect.RAYS, pose, buffers, radius * 0.4f, radius * (0.8f + 1.1f * spread), accent, left, seed);
        facing(Effect.GLOW, pose, buffers, radius * 0.4f, radius * (0.9f + 1.1f * spread), rgb, left, seed);
        facing(Effect.SPARKS, pose, buffers, radius * 0.5f, radius * (0.6f + 0.8f * spread), accent, left, seed);
        for (int i = 0; i < PILLAR; i++) {
            float size = radius * (0.75f - 0.13f * i) * (0.55f + 0.45f * spread);
            facing(Effect.FIRE, pose, buffers, size * 0.9f + radius * 0.25f * i * spread, size, i == 1 ? accent : rgb, Math.min(1, (1 - blown) * 1.8f), seed + 60 + i * 2);
        }
        for (int i = 0; i < TONGUES; i++) {
            float angle = Mth.TWO_PI * (i + 0.5f) / TONGUES;
            float far = radius * (0.12f + 0.80f * spread) * (i % 2 == 0 ? 1 : 0.6f);
            float size = radius * 0.38f * (1 - 0.6f * blown);
            Aura.draw(Effect.FIRE, pose, buffers, Mth.cos(angle) * far, size * 0.8f, Mth.sin(angle) * far, size, 0, i % 2 == 0 ? rgb : accent,
                    Math.min(1, (1 - blown) * 1.6f), seed + i * 2);
        }
    }

    /** A light over the centre of the pose, that fades when the viewer stands in it. */
    public static void facing(Effect effect, PoseStack pose, MultiBufferSource buffers, float y, float size, int rgb, float strength, int seed) {
        float distance = pose.last().pose().transformPosition(new Vector3f(0, y, 0)).length();
        float seen = Mth.clamp(distance / (BLINDING * size) - 1, 0, 1);
        if (seen * strength > 0.004f) {
            Aura.draw(effect, pose, buffers, 0, y, 0, size, 0, rgb, strength * seen, seed);
        }
    }

    public static void flat(Effect effect, PoseStack pose, MultiBufferSource buffers, float size, int rgb, float strength, int seed) {
        flat(effect, pose, buffers, LIFT, size, rgb, strength, seed);
    }

    /** @param y height of the flat square above the pose */
    public static void flat(Effect effect, PoseStack pose, MultiBufferSource buffers, float y, float size, int rgb, float strength, int seed) {
        if (strength > 0.004f && size > 0) {
            Aura.drawFixed(effect, pose, buffers, new Vector3f(0, y, 0), new Vector3f(size, 0, 0), new Vector3f(0, 0, size), rgb, strength, seed);
        }
    }
}
