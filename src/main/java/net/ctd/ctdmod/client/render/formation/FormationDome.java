package net.ctd.ctdmod.client.render.formation;

import org.joml.Matrix4f;
import org.joml.Vector3f;

import com.mojang.blaze3d.vertex.VertexConsumer;

import net.ctd.ctdmod.blockentity.formation.FormationAnimation;
import net.ctd.ctdmod.formation.DomeShape;
import net.minecraft.client.renderer.LightTexture;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.util.FastColor;
import net.minecraft.util.Mth;

/**
 * The dome over a formation. Its pictures show it from above: the top in the middle, the ground at the edge. They
 * come from {@code art/formations/shield_textures.py}.
 * <p>
 * A place of the dome is given by its descent, from 0 at the top to 1 on the ground, and its turn around the centre.
 */
final class FormationDome {
    private static final RenderType GLASS = CirclePainter.glow("dome_glass");
    /** White, for the colours of the runes. */
    private static final RenderType TINTED_GLASS = CirclePainter.glow("dome_tinted_glass");
    private static final RenderType PLATES = CirclePainter.glow("dome_plates");
    private static final RenderType SEAL = CirclePainter.glow("dome_seal");
    private static final RenderType BREAKING = CirclePainter.glow("dome_breaking");

    private static final int WHITE = 0xFFFFFF;
    /** Colour of the glass picture, at its top. */
    private static final int GLASS_COLOR = 0x3480F2;
    // Share of the colour of the runes in those of the dome
    private static final float GLASS_TINT = 0.6f;
    private static final float PICTURE_TINT = 0.35f;

    private static final int SIDES = 48;
    private static final int RINGS = 20;

    // Opacity
    private static final float GLASS_FACE = 0.045f;
    private static final float GLASS_EDGE = 0.5f;
    private static final float GLASS_EDGE_POWER = 2.6f;
    private static final float GLASS_WAVE = 0.6f;
    private static final float GLASS_FLASH = 0.25f;
    private static final float PLATES_ALPHA = 0.35f;
    private static final float SEAL_ALPHA = 0.4f;
    /** Added to the plates and the seal where the wave passes. */
    private static final float PICTURE_WAVE = 2;

    /** How fast the light fades away from a wave and from the top of a rising dome. */
    private static final float WAVE_SHARPNESS = 4;
    private static final float RIM_SHARPNESS = 14;
    /** Share of a hit during which the whole dome lights up. */
    private static final float FLASH_SHARE = 0.3f;

    // Moments of the breaking, side by side in their picture
    private static final int BREAKING_COLUMNS = 4;
    private static final int BREAKING_ROWS = 2;

    /** From this distance on, as a share of its radius, the dome has half as many sides and rings. */
    private static final float FAR = 4;

    /** The way to each side, from the centre. */
    private static final float[] SIDE_X = new float[SIDES + 1];
    private static final float[] SIDE_Z = new float[SIDES + 1];

    static {
        for (int side = 0; side <= SIDES; side++) {
            SIDE_X[side] = CirclePainter.x(1, (float) side / SIDES);
            SIDE_Z[side] = CirclePainter.z(1, (float) side / SIDES);
        }
    }

    private final CirclePainter painter;
    private final Vector3f camera;
    private final float base;
    private final float height;
    /** Only one side and one ring out of this many are drawn. */
    private final int step;
    /** Descent of the upper edge, while the dome rises. */
    private final float edge;
    private final float hit;
    private final float shatter;
    /** Colour of the runes. Its alpha is how much of it to show. */
    private final int runeColor;

    /**
     * @param camera    its position from the centre of the formation
     * @param runeColor the mean colour of the runes added to it. Without alpha, the dome keeps its own colours
     */
    FormationDome(CirclePainter painter, FormationAnimation animation, Vector3f camera, int runeColor) {
        this.painter = painter;
        this.camera = camera;
        DomeShape shape = DomeShape.of(animation.radius());
        this.base = shape.reach();
        this.height = shape.height();
        this.step = camera.length() > FAR * base ? 2 : 1;
        this.edge = 1 - animation.dome(painter.partialTick());
        this.hit = animation.hit(painter.partialTick());
        this.shatter = animation.shatter(painter.partialTick());
        this.runeColor = runeColor;
    }

    void draw() {
        if (shatter < 1) {
            drawLayer(BREAKING, rings(0), this::breaking);
        } else if (edge < 1) {
            Ring[] rings = rings(edge);
            drawLayer(isTinted() ? TINTED_GLASS : GLASS, rings, this::glass);
            drawLayer(PLATES, rings, (ring, side) ->
                    picture(ring, side, PLATES_ALPHA + PICTURE_WAVE * wave(ring.descent)));
            drawLayer(SEAL, rings, (ring, side) ->
                    picture(ring, side, SEAL_ALPHA + PICTURE_WAVE * wave(ring.descent)));
        }
    }

    /**
     * Places of the dome at the same height, which its layers share.
     *
     * @param distance from the centre
     * @param places   of its sides on the screen
     */
    private record Ring(float descent, float distance, float y, Vector3f[] places) {
    }

    private Ring[] rings(float top) {
        Matrix4f pose = painter.poseStack().last().pose();
        Ring[] rings = new Ring[RINGS + 1];
        for (int i = 0; i <= RINGS; i += step) {
            float descent = Mth.lerp((float) i / RINGS, top, 1);
            float distance = base * Mth.sin(descent * Mth.HALF_PI);
            float y = height * Mth.cos(descent * Mth.HALF_PI);
            Vector3f[] places = new Vector3f[SIDES + 1];
            for (int side = 0; side <= SIDES; side += step) {
                places[side] = pose.transformPosition(distance * SIDE_X[side], y, distance * SIDE_Z[side],
                        new Vector3f());
            }
            rings[i] = new Ring(descent, distance, y, places);
        }
        return rings;
    }

    /** What a layer shows at a place of the dome. The colour has its alpha. */
    private record Look(float u, float v, int color) {
        Look(float u, float v, int color, float alpha) {
            this(u, v, FastColor.ARGB32.color(FastColor.as8BitChannel(Math.min(alpha, 1)), color));
        }
    }

    private interface Layer {
        Look at(Ring ring, int side);
    }

    private void drawLayer(RenderType type, Ring[] rings, Layer layer) {
        VertexConsumer buffer = painter.buffers().getBuffer(type);
        Vector3f normal = painter.poseStack().last().transformNormal(0, 1, 0, new Vector3f());
        // Up to four squares share a point: each one is computed only once
        Look[] upper = looks(layer, rings[0]);
        for (int i = step; i <= RINGS; i += step) {
            Look[] lower = looks(layer, rings[i]);
            for (int side = 0; side < SIDES; side += step) {
                add(buffer, rings[i - step].places[side], upper[side], normal);
                add(buffer, rings[i].places[side], lower[side], normal);
                add(buffer, rings[i].places[side + step], lower[side + step], normal);
                add(buffer, rings[i - step].places[side + step], upper[side + step], normal);
            }
            upper = lower;
        }
    }

    private Look[] looks(Layer layer, Ring ring) {
        Look[] looks = new Look[SIDES + 1];
        for (int side = 0; side <= SIDES; side += step) {
            looks[side] = layer.at(ring, side);
        }
        return looks;
    }

    private static void add(VertexConsumer buffer, Vector3f place, Look look, Vector3f normal) {
        buffer.addVertex(place.x, place.y, place.z, look.color, look.u, look.v, OverlayTexture.NO_OVERLAY,
                LightTexture.FULL_BRIGHT, normal.x, normal.y, normal.z);
    }

    private Look glass(Ring ring, int side) {
        float descent = ring.descent;
        float wave = wave(descent);
        float rim = edge > 0 ? Math.max(0, 1 - (descent - edge) * RIM_SHARPNESS) : 0;
        float flash = Math.max(0, 1 - hit / FLASH_SHARE);
        float alpha = GLASS_FACE + GLASS_EDGE * (float) Math.pow(1 - facing(ring, side), GLASS_EDGE_POWER)
                + GLASS_WAVE * wave + GLASS_FLASH * flash + rim;
        // The picture goes from blue at the top to white at the bottom
        float whiteness = Mth.clamp(wave + rim, 0.05f, 0.95f);
        int color = isTinted() ? FastColor.ARGB32.lerp(whiteness, tint(GLASS_COLOR, GLASS_TINT), WHITE) : WHITE;
        return new Look(0.5f, whiteness, color, alpha);
    }

    private Look picture(Ring ring, int side, float alpha) {
        return new Look(pictureU(ring, side), pictureV(ring, side), tint(WHITE, PICTURE_TINT), alpha);
    }

    private boolean isTinted() {
        return FastColor.ARGB32.alpha(runeColor) > 0;
    }

    /** Mixes a colour of the dome with the one of the runes. */
    private int tint(int color, float share) {
        return isTinted() ? FastColor.ARGB32.lerp(share * FastColor.ARGB32.alpha(runeColor) / 255, color, runeColor)
                : color;
    }

    private Look breaking(Ring ring, int side) {
        int moments = BREAKING_COLUMNS * BREAKING_ROWS;
        int moment = Math.min((int) (shatter * moments), moments - 1);
        return new Look((moment % BREAKING_COLUMNS + pictureU(ring, side)) / BREAKING_COLUMNS,
                (moment / BREAKING_COLUMNS + pictureV(ring, side)) / BREAKING_ROWS, WHITE, 1);
    }

    private static float pictureU(Ring ring, int side) {
        return 0.5f + ring.descent * SIDE_X[side] * 0.498f;
    }

    private static float pictureV(Ring ring, int side) {
        return 0.5f + ring.descent * SIDE_Z[side] * 0.498f;
    }

    /** Light of the wave going down from the top after a hit. */
    private float wave(float descent) {
        float near = Math.max(0, 1 - Math.abs(descent - hit) * WAVE_SHARPNESS);
        return near * near * (1 - hit * hit);
    }

    /** How much a place of the dome faces the camera, from 0 seen from the side to 1. */
    private float facing(Ring ring, int side) {
        float x = ring.distance * SIDE_X[side];
        float z = ring.distance * SIDE_Z[side];
        Vector3f normal = new Vector3f(x / (base * base), ring.y / (height * height), z / (base * base)).normalize();
        Vector3f view = new Vector3f(camera).sub(x, ring.y, z).normalize();
        return Math.min(1, Math.abs(normal.dot(view)));
    }
}
