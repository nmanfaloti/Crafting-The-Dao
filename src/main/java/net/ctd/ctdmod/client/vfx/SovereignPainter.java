package net.ctd.ctdmod.client.vfx;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import com.mojang.math.Axis;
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
 * Puts together the Sovereign made by {@code tools/models3d/sovereign.py}. All that hangs from him (sleeves, silks, hair, tassets) is late
 * on his arms and his body: it follows the way he stood a moment ago.
 */
public final class SovereignPainter extends PartPainter {
    public static final String FOLDER = "sovereign";
    public static final List<String> PARTS = List.of("chest", "waist", "robe", "apron", "tasset", "upper", "sleeve", "palm", "finger", "claw", "head", "eyes",
            "plate0", "plate1", "plate2", "silk0", "silk1", "silk2", "hair0", "hair1", "drape_top", "drape_low", "lining_top", "lining_low");

    /** How tall he is without his crest, in blocks, at his size of 1. */
    static final float TALL = 100 * PIXEL;
    /** How long what hangs from him takes to follow, in seconds. */
    private static final float LATE = 0.16f;
    private static final int[] SILK_LINKS = {20, 19, 19};
    private static final float WRIST = 21;
    /** For each finger: where it is on the palm, how far it leans aside, its claw against the longest. */
    private static final float[][] FINGERS = {{-4.2f, -15, 0.8f}, {-1.5f, -5, 1}, {1.5f, 4, 1}, {4.2f, 13, 0.8f}};
    /** Of the plates of a shoulder, from the lowest: how high each is and how much it rises. */
    private static final float[][] PLATES = {{0, -20}, {4, -6}, {8, 12}};

    /**
     * How he holds himself.
     *
     * @param opens   his arms: 0 they hang, 1 they are spread
     * @param lifts   his hands before the blow, from 0 to 1
     * @param presses his hands over the world, from 0 to 1
     * @param closes  his arms around the player, from 0 to 1
     * @param nods    how much his head looks down, in degrees
     * @param leans   how much his body goes forwards, in degrees
     * @param sinks   under his own blow, in pixels
     * @param fingers how far his fingers are open, from 0 to 1
     */
    record Stance(float opens, float lifts, float presses, float closes, float nods, float leans, float sinks, float fingers) {
    }

    /** What he does at each moment, in seconds. */
    interface Moves {
        Stance at(float time);
    }

    private final Moves moves;
    private final float time;
    private final float front;
    private final float shown;
    private final float feet;
    private final float size;
    private Stance now;
    private Stance late;

    /**
     * @param pose  at his feet, turned as he is, at his size
     * @param front how high he has taken shape, in blocks from his feet
     * @param shown from 0 to 1
     */
    SovereignPainter(PoseStack pose, MultiBufferSource buffers, Moves moves, float time, float size, float front, float shown) {
        super(FOLDER, pose, buffers, LightTexture.FULL_BRIGHT, OverlayTexture.NO_OVERLAY);
        this.moves = moves;
        this.time = time;
        this.front = front;
        this.shown = shown;
        this.size = size;
        feet = pose.last().pose().m31();
    }

    @Override
    protected float ownLight() {
        return 0.45f;
    }

    @Override
    protected RenderType look() {
        return RenderType.entityTranslucent(TextureAtlas.LOCATION_BLOCKS);
    }

    @Override
    protected VertexConsumer through(VertexConsumer out) {
        return new Veiled(out, this::shownAt);
    }

    /** He takes shape from his feet to his crest; the hem of his robe is lost in smoke. */
    private float shownAt(float y) {
        float high = (y - feet) / size;
        return shown * Courbe.lisse((front - high) / 1.2f) * Courbe.lisse((high + 0.25f) / 0.6f);
    }

    /**
     * @param burns whether his eyes are lit
     * @return where they are, as the pose is
     */
    Vector3f draw(boolean burns) {
        now = moves.at(time);
        late = moves.at(time - LATE);
        float breath = Courbe.sin(1.7f * time);
        // how fast his body falls or rises: what hangs from him flies the other way
        float falls = (now.sinks - late.sinks) / LATE;
        pose.scale(PIXEL, PIXEL, PIXEL);

        pose.pushPose();
        pose.translate(0, 53 - now.sinks, 0);
        pose.pushPose();
        turnX(0.25f * now.leans);
        part("robe", 0, 0, 0);
        pose.pushPose();
        pose.translate(0, 1, 9.5f);
        turnX(-1.5f - 1.2f * Courbe.sin(1.3f * time) - swing(falls, 0.35f) - 0.5f * late.leans);
        part("apron", 0, 0, 0);
        pose.popPose();
        for (int side = -1; side <= 1; side += 2) {
            pose.pushPose();
            pose.translate(side * 10, 0, 0);
            turnY(side > 0 ? 0 : 180);
            turnZ(1.2f * Courbe.sin(1.5f * time + side) + swing(falls, 0.5f) + 5 * late.opens);
            part("tasset", 0, 0, 0);
            pose.popPose();
        }
        train(falls);
        pose.popPose();

        pose.translate(0, -1, 0);
        turnX(0.35f * now.leans);
        part("waist", 0, 0, 0);
        pose.translate(0, 11, 0);
        turnX(0.65f * now.leans - 4 * now.lifts + 0.6f * breath);
        pose.translate(0, 0.35f * breath, 0);
        part("chest", 0, 0, 0);
        for (int side = -1; side <= 1; side += 2) {
            shoulder(side, breath);
            arm(side, falls);
        }
        Vector3f eyes = head(burns, falls);
        pose.popPose();
        return eyes;
    }

    private void turnZ(float degrees) {
        pose.mulPose(Axis.ZP.rotationDegrees(degrees));
    }

    /** What a fall does to a cloth, in degrees. */
    private static float swing(float falls, float much) {
        return Mth.clamp(much * falls, -32, 32);
    }

    /** The long silks behind him, in three links each, that a wave goes through. */
    private void train(float falls) {
        for (int i = 0; i < 7; i++) {
            pose.pushPose();
            pose.translate(-15 + i * 5, 2, -9);
            turnY(-(i - 3) * 6);
            float angle = 17 + 4 * (i % 3) + 5 * late.opens + swing(falls, 0.7f) + 0.8f * late.leans;
            for (int link = 0; link < SILK_LINKS.length; link++) {
                turnX(angle + (3 + 3 * link) * Courbe.sin(1.6f * time - 0.9f * link + 1.3f * i));
                turnZ((1 + 2 * link) * Courbe.sin(1.1f * time - 0.7f * link + 2.1f * i));
                part("silk" + link, 0, 0, 0);
                pose.translate(0, -SILK_LINKS[link], 0);
                angle = link == 0 ? -4 + swing(falls, 0.4f) : 7;
            }
            pose.popPose();
        }
    }

    /** Its plates spread like feathers when he opens his arms, and clap under the blow. */
    private void shoulder(int side, float breath) {
        float spreads = 7 * now.opens + 12 * now.lifts - 9 * now.presses;
        for (int k = 0; k < PLATES.length; k++) {
            pose.pushPose();
            pose.translate(side * 13, 19 + PLATES[k][0], 0);
            turnY(side > 0 ? 0 : 180);
            turnZ(PLATES[k][1] + spreads * (0.5f + 0.5f * k) + (0.6f + 0.5f * k) * breath);
            part("plate" + k, 0, 0, 0);
            pose.popPose();
        }
    }

    private void arm(int side, float falls) {
        float open = now.opens * (1 - now.closes);
        pose.pushPose();
        Matrix4f body = new Matrix4f(pose.last().pose()).invert();
        pose.translate(side * 19, 18, 0);
        turnY(side * -38 * now.closes);
        turnZ(side * (14 + 52 * open + 20 * now.lifts - 6 * now.presses + 16 * now.closes + 1.2f * Courbe.sin(1.7f * time - 0.5f)));
        turnX(-6 - 12 * now.lifts - 20 * now.presses - 34 * now.closes);
        part("upper", 0, 0, 0);
        pose.translate(0, -21, 0);
        Vector3f elbow = body.transformPosition(pose.last().pose().transformPosition(new Vector3f()));
        turnZ(side * (4 + 26 * open + 12 * now.lifts - 10 * now.presses - 58 * now.closes));
        turnX(-14 - 14 * open - 26 * now.lifts + 4 * now.presses - 30 * now.closes);
        part("sleeve", 0, 0, 0);
        pose.translate(0, -WRIST, 0);
        Vector3f wrist = body.transformPosition(pose.last().pose().transformPosition(new Vector3f()));
        pose.translate(0, -1, 0);
        hand(side);
        pose.popPose();
        drapes(elbow, wrist, side, falls);
    }

    private void hand(int side) {
        // its back to the sky, its fingers up when it presses
        turnZ(side * (-4 - 22 * now.opens * (1 - now.closes)));
        turnX(-8 * now.opens + 26 * now.lifts - 46 * now.presses);
        part("palm", 0, 0, 0);
        for (int i = 0; i < FINGERS.length; i++) {
            float[] finger = FINGERS[i];
            // one after the other
            float opens = Mth.clamp(1.6f * now.fingers - 0.2f * i, 0, 1);
            float curls = Mth.lerp(opens, 52, 9) + 3 * Courbe.sin(1.9f * time + 1.4f * i + side);
            digit(finger[0], -7.5f, finger[1] * (0.35f + 0.9f * opens), curls, finger[2]);
        }
        digit(side * -5, -2, side * -(24 + 30 * now.fingers), 14 + 20 * (1 - now.fingers), 0.8f);
    }

    private void digit(float x, float y, float aside, float curls, float claw) {
        pose.pushPose();
        pose.translate(x, y, 0);
        turnZ(aside);
        turnX(-curls);
        part("finger", 0, 0, 0);
        pose.translate(0, -5.6f, 0);
        turnX(-0.9f * curls - 8);
        pose.scale(1, claw, 1);
        part("claw", 0, 0, 0);
        pose.popPose();
    }

    /** Three cloths under his forearm: they start along it and hang straight down, wherever it goes. */
    private void drapes(Vector3f elbow, Vector3f wrist, int side, float falls) {
        Vector3f along = new Vector3f(elbow).sub(wrist).div(20);
        float moved = (now.opens - late.opens) / LATE;
        float aside = -side * Mth.clamp(20 * moved, -26, 26);
        float up = swing(falls, 0.9f) + 14 * (now.lifts - late.lifts) / LATE * 0.2f;
        for (int k = 0; k < 3; k++) {
            String cloth = k == 1 ? "lining" : "drape";
            float wave = Courbe.sin(1.8f * time - 0.8f * k + side);
            pose.pushPose();
            pose.translate(wrist.x, wrist.y, wrist.z + 6 * (k - 1));
            pose.pushPose();
            turnZ(aside + 2 * wave);
            turnX((k - 1) * -5 - up * (k - 1.4f) * 0.7f + 3 * wave);
            pose.last().pose().mul(new Matrix4f(along.x, along.y, along.z, 0, 0, 1, 0, 0, 0, 0, 1, 0, 0, 0, 0, 1));
            part(cloth + "_top", 0, 0, 0);
            pose.translate(0, -18, 0);
            turnX((k - 1) * -6 - up * (k - 1.4f) * 0.6f + 6 * Courbe.sin(1.8f * time - 0.8f * k + side - 0.9f));
            part(cloth + "_low", 0, 0, 0);
            pose.popPose();
            pose.popPose();
        }
    }

    private Vector3f head(boolean burns, float falls) {
        pose.pushPose();
        pose.translate(0, 24, 3);
        turnX(now.nods + 0.8f * Courbe.sin(1.7f * time - 0.6f));
        part("head", 0, 0, 0);
        if (burns) {
            part("eyes", 0, 0, 0);
        }
        Vector3f eyes = pose.last().pose().transformPosition(new Vector3f(0, 9, 8));
        for (int i = 0; i < 5; i++) {
            pose.pushPose();
            pose.translate(-6 + i * 3, 10, -7);
            turnY(-(i - 2) * 9);
            // straight down, whatever his head does
            turnX(24 + 4 * (i % 2) - 0.8f * late.nods + swing(falls, 0.5f));
            for (int link = 0; link < 2; link++) {
                turnX((2 + 4 * link) * Courbe.sin(1.5f * time - 0.9f * link + i));
                turnZ((1 + 2 * link) * Courbe.sin(1.2f * time - 0.7f * link + 1.7f * i));
                part("hair" + link, 0, 0, 0);
                pose.translate(0, -20, 0);
            }
            pose.popPose();
        }
        pose.popPose();
        return eyes;
    }
}
