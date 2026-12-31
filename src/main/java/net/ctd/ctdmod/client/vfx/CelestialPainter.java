package net.ctd.ctdmod.client.vfx;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import com.mojang.math.Axis;
import java.util.ArrayList;
import java.util.List;
import net.ctd.ctdmod.client.creature.PartPainter;
import net.minecraft.client.renderer.LightTexture;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.client.renderer.texture.TextureAtlas;
import net.minecraft.util.Mth;
import org.joml.Matrix4f;
import org.joml.Vector3f;

/**
 * Puts together the celestial figure made by {@code tools/models3d/celestial.py}: eight arms that leave the two joined hands one pair after
 * the other, a halo that blooms, silks that never rest.
 */
public final class CelestialPainter extends PartPainter {
    public static final String FOLDER = "celestial";
    private static final int LINKS = 11;
    public static final List<String> PARTS = parts();

    /** How high the middle of its face is, in blocks, at its size of 1. */
    static final float FACE = 98 * PIXEL;
    private static final float CHEST = 67;
    private static final float BONE = 17;
    private static final float LINK = 9.7f;
    private static final int PAIRS = 4;
    /** Of each pair, when it is open: the shoulder, then the ways of the arm, of the forearm and of the hand; for the side of x. */
    private static final float[][][] ARMS = {
        {{12, 17, 1}, {0.36f, -0.9f, 0.42f}, {-0.9f, 0.32f, 0.37f}, {-0.07f, 1, -0.05f}},
        {{12, 17, -2}, {0.95f, -0.35f, -0.1f}, {0.62f, -0.62f, 0.25f}, {0.5f, 0.8f, 0.3f}},
        {{12, 18, -3}, {1, 0.12f, -0.1f}, {0.55f, 0.85f, 0.1f}, {0.25f, 1, 0.1f}},
        {{11, 19, -4}, {0.68f, 0.78f, -0.1f}, {0.2f, 1, 0.1f}, {-0.1f, 1, 0.1f}}};
    /** How far each link of a scarf is from hanging, in degrees. */
    private static final float[] SCARF = {112, 118, 108, 86, 62, 38, 18, 4, 2, 20, 44};

    private final float time;
    private final float opens;
    private final Veiled.Veil veil;
    private float alpha = 1;

    /**
     * @param pose  at its feet, turned as it is, at its size
     * @param opens 0 its hands are joined and it has no other arm, 1 all are spread
     * @param veil  how much of it is seen, for the height of a point relative to the camera
     */
    CelestialPainter(PoseStack pose, MultiBufferSource buffers, float time, float opens, Veiled.Veil veil) {
        super(FOLDER, pose, buffers, LightTexture.FULL_BRIGHT, OverlayTexture.NO_OVERLAY);
        this.time = time;
        this.opens = opens;
        this.veil = veil;
    }

    private static List<String> parts() {
        List<String> parts = new ArrayList<>(List.of("chest", "waist", "robe", "head", "halo", "hair", "lotus", "upper", "fore", "sun", "moon", "hand_right",
            "hand_left", "veil_right", "veil_left", "drape0", "drape1", "drape2", "drape3"));
        for (int i = 0; i < LINKS; i++) {
            parts.add("scarf" + i);
        }
        return List.copyOf(parts);
    }

    @Override
    protected float ownLight() {
        return 0.4f;
    }

    @Override
    protected RenderType look() {
        return RenderType.entityTranslucent(TextureAtlas.LOCATION_BLOCKS);
    }

    @Override
    protected VertexConsumer through(VertexConsumer out) {
        float much = alpha;
        return new Veiled(out, y -> much * veil.at(y));
    }

    void draw() {
        float breath = Courbe.sin(1.5f * time);
        pose.scale(PIXEL, PIXEL, PIXEL);
        part("robe", 0, 57, 0);
        part("waist", 0, 56, 0);
        pose.translate(0, CHEST + 0.4f * breath, 0);
        part("chest", 0, 0, 0);
        halo();
        head(breath);
        for (int side = -1; side <= 1; side += 2) {
            scarf(side);
            for (int pair = 0; pair < PAIRS; pair++) {
                arm(side, pair);
            }
        }
    }

    private void turnZ(float degrees) {
        pose.mulPose(Axis.ZP.rotationDegrees(degrees));
    }

    private void halo() {
        float blooms = Courbe.lisse(1.6f * opens);
        if (blooms <= 0) {
            return;
        }
        pose.pushPose();
        pose.translate(0, 32, -9);
        turnZ(6 * time - 60 * (1 - blooms));
        pose.scale(blooms, blooms, 1);
        alpha = blooms;
        part("halo", 0, 0, 0);
        alpha = 1;
        pose.popPose();
    }

    private void head(float breath) {
        pose.pushPose();
        pose.translate(0, 24, 1);
        turnX(Mth.lerp(opens, 15, 5) + 0.7f * breath);
        part("head", 0, 0, 0);
        for (int side = -1; side <= 1; side += 2) {
            pose.pushPose();
            pose.translate(side * 5.5f, 13, -4);
            turnZ(side * (13 + 2 * Courbe.sin(1.3f * time + side)));
            turnX(6 + 2 * Courbe.sin(1.1f * time));
            part(side > 0 ? "veil_right" : "veil_left", 0, 0, 0);
            pose.popPose();
        }
        pose.translate(0, 11, -6.5f);
        turnX(6 + 2.5f * Courbe.sin(1.2f * time - 0.8f));
        part("hair", 0, 0, 0);
        pose.popPose();
    }

    /** A great curve on each side, that a wave runs along. */
    private void scarf(int side) {
        float x = side * 9;
        float y = 6;
        float z = -7;
        float back = side * 10 * Mth.DEG_TO_RAD;
        for (int i = 0; i < LINKS; i++) {
            float wave = (2 + 1.1f * i) * Courbe.sin(1.9f * time - 0.55f * i + (side > 0 ? 0 : 0.9f));
            float angle = side * (SCARF[i] * Mth.lerp(opens, 0.55f, 1) + wave);
            pose.pushPose();
            pose.translate(x, y, z);
            pose.mulPose(Axis.YP.rotation(back));
            turnZ(angle);
            part("scarf" + i, 0, 0, 0);
            pose.popPose();
            float out = LINK * Courbe.sin(angle * Mth.DEG_TO_RAD);
            x += out * Courbe.cos(back);
            z -= out * Courbe.sin(back);
            y -= LINK * Courbe.cos(angle * Mth.DEG_TO_RAD);
        }
    }

    /** How far a pair has left the joined hands. */
    private float spread(int pair) {
        return pair == 0 ? 1 : Courbe.lisse(2 * opens - 0.5f * (pair - 1));
    }

    private Vector3f way(int pair, int what, int side, float spread) {
        float[] from = ARMS[0][what];
        float[] to = ARMS[pair][what];
        return new Vector3f(side * Mth.lerp(spread, from[0], to[0]), Mth.lerp(spread, from[1], to[1]), Mth.lerp(spread, from[2], to[2]));
    }

    /** Makes what hangs point that way. */
    private void aim(Vector3f way) {
        way.normalize();
        turnZ((float) Mth.atan2(way.x, -way.y) * Mth.RAD_TO_DEG);
        turnX((float) Math.asin(-way.z) * Mth.RAD_TO_DEG);
    }

    private void bone(String name, Vector3f at, Vector3f way) {
        pose.pushPose();
        pose.translate(at.x, at.y, at.z);
        aim(way);
        part(name, 0, 0, 0);
        pose.popPose();
    }

    private void arm(int side, int pair) {
        float spread = spread(pair);
        if (spread <= 0) {
            return;
        }
        alpha = pair == 0 ? 1 : Courbe.lisse(4 * spread);
        float sways = pair == 0 ? 0 : 0.05f * Courbe.sin(1.5f * time - 0.7f * pair) * spread;
        Vector3f shoulder = way(pair, 0, side, spread);
        Vector3f way = way(pair, 1, side, spread).add(0, sways, 0);
        bone("upper", shoulder, way);
        Vector3f elbow = new Vector3f(shoulder).fma(BONE, way);
        way = way(pair, 2, side, spread).add(0, 1.6f * sways, 0);
        bone("fore", elbow, way);
        Vector3f wrist = new Vector3f(elbow).fma(BONE, way);
        drape(pair, side, elbow, wrist);

        pose.pushPose();
        pose.translate(wrist.x, wrist.y, wrist.z);
        aim(way(pair, 3, side, spread));
        // the joined hands show their side
        turnY(side * 90 * (pair == 0 ? 1 : 1 - spread));
        part(side > 0 ? "hand_right" : "hand_left", 0, 0, 0);
        float held = Courbe.lisse(2.5f * spread - 1.5f);
        if (pair > 1 && held > 0) {
            pose.translate(0, pair == 2 ? -11 : -10, 0);
            // what it holds stands up, whatever its hand does
            Vector3f at = pose.last().pose().transformPosition(new Vector3f());
            pose.popPose();
            pose.pushPose();
            at = pose.last().pose().invert(new Matrix4f()).transformPosition(at);
            pose.translate(at.x, at.y + 0.6f * Courbe.sin(1.8f * time + pair), at.z);
            pose.scale(held, held, held);
            if (pair == 3) {
                turnY(35 * time);
                part("lotus", 0, 0, 0);
            } else {
                part(side > 0 ? "sun" : "moon", 0, 0, 0);
            }
        }
        pose.popPose();
        alpha = 1;
    }

    /** The end of the sleeve: it hangs straight from the forearm, and is narrow when that one stands up. */
    private void drape(int pair, int side, Vector3f elbow, Vector3f wrist) {
        float x = elbow.x - wrist.x;
        float z = elbow.z - wrist.z;
        float flat = Mth.sqrt(x * x + z * z);
        float lies = Courbe.lisse((flat - 5) / 6);
        Vector3f at = new Vector3f(elbow).lerp(wrist, 0.2f + 0.8f * lies);
        pose.pushPose();
        pose.translate(at.x, at.y, at.z);
        turnY((float) Mth.atan2(-z, x) * Mth.RAD_TO_DEG);
        turnX(3 * Courbe.sin(1.7f * time - 0.6f * pair + side));
        // its top follows the forearm
        float slope = lies * (elbow.y - wrist.y) / Math.max(flat, 1);
        pose.last().pose().mul(new Matrix4f(Mth.clamp(flat / 7, 0.1f, 1), slope, 0, 0, 0.05f * Courbe.sin(1.4f * time - 0.8f * pair + side), 1, 0, 0, 0, 0, 1, 0, 0, 0, 0, 1));
        part("drape" + pair, 0, 0, 0);
        pose.popPose();
    }
}
