package net.ctd.ctdmod.client.render.formation;

import org.joml.Vector3f;

import com.mojang.blaze3d.vertex.VertexConsumer;

import net.ctd.ctdmod.blockentity.formation.FormationAnimation;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.util.Mth;

/**
 * The dome over a formation. Its pictures show it from above: the top in the middle, the ground at the edge. They
 * come from {@code art/formations/shield_textures.py}.
 * <p>
 * A place of the dome is given by its descent, from 0 at the top to 1 on the ground, and its turn around the centre.
 */
final class FormationDome {
    private static final RenderType GLASS = CirclePainter.glow("dome_glass");
    private static final RenderType PLATES = CirclePainter.glow("dome_plates");
    private static final RenderType SEAL = CirclePainter.glow("dome_seal");
    private static final RenderType BREAKING = CirclePainter.glow("dome_breaking");

    /** The dome stands this far outside the circle of the runes. */
    private static final float OFFSET = 0.78f;
    /** Height of the dome, compared to the radius of its base. */
    private static final float HEIGHT_RATIO = 0.8f;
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

    private final CirclePainter painter;
    private final Vector3f camera;
    private final float base;
    private final float height;
    /** Descent of the upper edge, while the dome rises. */
    private final float edge;
    private final float hit;
    private final float shatter;

    /** @param camera its position from the centre of the formation */
    FormationDome(CirclePainter painter, FormationAnimation animation, Vector3f camera) {
        this.painter = painter;
        this.camera = camera;
        this.base = reach(animation.radius());
        this.height = height(animation.radius());
        this.edge = 1 - animation.dome(painter.partialTick());
        this.hit = animation.hit(painter.partialTick());
        this.shatter = animation.shatter(painter.partialTick());
    }

    /** How far the dome goes from the centre. */
    static float reach(int radius) {
        return radius * Mth.SQRT_OF_TWO + OFFSET;
    }

    static float height(int radius) {
        return reach(radius) * HEIGHT_RATIO;
    }

    void draw() {
        if (shatter < 1) {
            drawLayer(BREAKING, 0, this::addBreaking);
        } else if (edge < 1) {
            drawLayer(GLASS, edge, this::addGlass);
            drawLayer(PLATES, edge, (buffer, descent, turn) ->
                    addPicture(buffer, descent, turn, PLATES_ALPHA + PICTURE_WAVE * wave(descent)));
            drawLayer(SEAL, edge, (buffer, descent, turn) ->
                    addPicture(buffer, descent, turn, SEAL_ALPHA + PICTURE_WAVE * wave(descent)));
        }
    }

    /** Adds the point of a layer at a place of the dome. */
    private interface Layer {
        void add(VertexConsumer buffer, float descent, float turn);
    }

    private void drawLayer(RenderType type, float top, Layer layer) {
        VertexConsumer buffer = painter.buffers().getBuffer(type);
        for (int ring = 0; ring < RINGS; ring++) {
            float upper = Mth.lerp((float) ring / RINGS, top, 1);
            float lower = Mth.lerp((float) (ring + 1) / RINGS, top, 1);
            for (int side = 0; side < SIDES; side++) {
                float from = (float) side / SIDES;
                float to = (float) (side + 1) / SIDES;
                layer.add(buffer, upper, from);
                layer.add(buffer, lower, from);
                layer.add(buffer, lower, to);
                layer.add(buffer, upper, to);
            }
        }
    }

    private void addGlass(VertexConsumer buffer, float descent, float turn) {
        float wave = wave(descent);
        float rim = edge > 0 ? Math.max(0, 1 - (descent - edge) * RIM_SHARPNESS) : 0;
        float flash = Math.max(0, 1 - hit / FLASH_SHARE);
        float alpha = GLASS_FACE + GLASS_EDGE * (float) Math.pow(1 - facing(descent, turn), GLASS_EDGE_POWER)
                + GLASS_WAVE * wave + GLASS_FLASH * flash + rim;
        // The picture goes from blue at the top to white at the bottom
        add(buffer, descent, turn, 0.5f, Mth.clamp(wave + rim, 0.05f, 0.95f), alpha);
    }

    private void addPicture(VertexConsumer buffer, float descent, float turn, float alpha) {
        add(buffer, descent, turn, pictureU(descent, turn), pictureV(descent, turn), alpha);
    }

    private void addBreaking(VertexConsumer buffer, float descent, float turn) {
        int moments = BREAKING_COLUMNS * BREAKING_ROWS;
        int moment = Math.min((int) (shatter * moments), moments - 1);
        add(buffer, descent, turn, (moment % BREAKING_COLUMNS + pictureU(descent, turn)) / BREAKING_COLUMNS,
                (moment / BREAKING_COLUMNS + pictureV(descent, turn)) / BREAKING_ROWS, 1);
    }

    private static float pictureU(float descent, float turn) {
        return 0.5f + CirclePainter.x(descent, turn) * 0.498f;
    }

    private static float pictureV(float descent, float turn) {
        return 0.5f + CirclePainter.z(descent, turn) * 0.498f;
    }

    private void add(VertexConsumer buffer, float descent, float turn, float u, float v, float alpha) {
        float distance = base * Mth.sin(descent * Mth.HALF_PI);
        painter.point(buffer, CirclePainter.x(distance, turn), height * Mth.cos(descent * Mth.HALF_PI),
                CirclePainter.z(distance, turn), u, v, Math.min(alpha, 1));
    }

    /** Light of the wave going down from the top after a hit. */
    private float wave(float descent) {
        float near = Math.max(0, 1 - Math.abs(descent - hit) * WAVE_SHARPNESS);
        return near * near * (1 - hit * hit);
    }

    /** How much a place of the dome faces the camera, from 0 seen from the side to 1. */
    private float facing(float descent, float turn) {
        float sin = Mth.sin(descent * Mth.HALF_PI);
        float cos = Mth.cos(descent * Mth.HALF_PI);
        Vector3f normal = new Vector3f(CirclePainter.x(sin / base, turn), cos / height,
                CirclePainter.z(sin / base, turn)).normalize();
        Vector3f view = new Vector3f(camera).sub(CirclePainter.x(base * sin, turn), height * cos,
                CirclePainter.z(base * sin, turn)).normalize();
        return Math.min(1, Math.abs(normal.dot(view)));
    }
}
