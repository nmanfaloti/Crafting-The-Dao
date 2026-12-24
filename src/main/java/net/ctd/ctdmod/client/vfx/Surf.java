package net.ctd.ctdmod.client.vfx;

import com.mojang.blaze3d.vertex.PoseStack;

import net.ctd.ctdmod.client.vfx.Aura.Effect;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.util.Mth;

/** A round wave of burning water that runs away over the ground, its crest curling forwards. */
public final class Surf {
    /** The ring is made of this many pieces, each the mirror of the next so that they join. */
    private static final int PIECES = 8;
    private static final int ACROSS = 8;
    private static final int UP = 9;
    /** From its foot to its crest, compared to its height. */
    private static final float DEPTH = 0.95f;
    private static final float CURL = 0.55f;
    /** Where the crest begins to fall, along the wave. */
    private static final float CREST = 0.72f;
    private static final int SPRAY = 22;

    private Surf() {
    }

    /**
     * @param pose   at the centre
     * @param reach  distance of the crest from the centre
     * @param height in blocks
     */
    public static void render(PoseStack pose, MultiBufferSource buffers, Relief relief, float reach, float height, int rgb, float strength, int seed) {
        if (height < 0.05f || strength < 0.01f) {
            return;
        }
        for (int piece = 0; piece < PIECES; piece++) {
            wall(pose, buffers, relief, reach - height * 0.45f, height * 0.62f, piece, rgb, strength * 0.75f, seed + 9);    // the swell behind
            wall(pose, buffers, relief, reach, height, piece, rgb, strength, seed);
        }
        for (int i = 0; i < SPRAY; i++) {
            float angle = Mth.TWO_PI * (i + 0.37f * (seed % 3)) / SPRAY;
            float far = reach + height * 0.15f;
            float left = relief.open(angle, far) * strength;
            Aura.draw(Effect.SPARKS, pose, buffers, Mth.cos(angle) * far, relief.height(angle, far) + height * 0.95f, Mth.sin(angle) * far,
                    height * 0.55f, 0, rgb, left * 0.8f, seed + i);
        }
    }

    private static void wall(PoseStack pose, MultiBufferSource buffers, Relief relief, float reach, float height, int piece, int rgb, float strength, int seed) {
        float mirror = piece % 2 == 0 ? 1 : -1;
        Aura.sheet(Effect.SURF, pose, buffers, ACROSS, UP, (u, v, out) -> {
            float angle = Mth.TWO_PI * (piece + 0.5f + 0.5f * u * mirror) / PIECES;
            float up = v * 0.5f + 0.5f;
            float falls = Mth.clamp((up - CREST) / (1 - CREST), 0, 1);
            float far = Math.max(0.05f, reach - DEPTH * height * (1 - up) * (1 - up) + CURL * height * up * up * up);
            float high = height * (Mth.sin(Mth.HALF_PI * Math.min(1, up / CREST)) - 0.22f * falls * falls);
            float left = relief.open(angle, far);
            out.set(Mth.cos(angle) * far, relief.height(angle, far) + high * (0.35f + 0.65f * left), Mth.sin(angle) * far);
            return strength * left;
        }, rgb, seed);
    }
}
