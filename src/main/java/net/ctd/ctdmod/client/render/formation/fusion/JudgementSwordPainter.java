package net.ctd.ctdmod.client.render.formation.fusion;

import net.ctd.ctdmod.formation.fusion.JudgementSwordPower;
import net.minecraft.SharedConstants;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.util.Mth;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import org.joml.Vector3f;

/**
 * Draws a {@link JudgementSwordPower}: swords rise and melt together under a storm, and the giant one falls. The
 * pictures come from {@code art/formations/fusion_textures.py}.
 */
final class JudgementSwordPainter implements FusionPainter<JudgementSwordPower> {
    private static final RenderType SWORD = SceneCanvas.glow("judgement_sword");
    private static final RenderType MARK = SceneCanvas.glow("judgement_mark");
    private static final RenderType SHOCK = SceneCanvas.glow("judgement_shock");
    private static final RenderType CLOUD = SceneCanvas.glow("judgement_cloud");
    private static final RenderType BOLT = SceneCanvas.glow("bolt");
    private static final int CLOUD_COLOR = 0x8278D7;
    private static final int BOLT_COLOR = 0x78B4FF;
    private static final float LENGTH = 10.4f;
    private static final float WIDTH = 2.6f;
    /** How deep its point is in the ground. */
    private static final float DEPTH = 0.65f;
    /** Height of its point in the sky. */
    private static final float SKY = 9;
    private static final float CLOUD_HEIGHT = 13.5f;
    private static final float CLOUD_REACH = 8;
    private static final int CLOUDS = 15;
    private static final int SMALL_SWORDS = 12;
    private static final float SMALL_LENGTH = 2.4f;
    private static final int FALL_TICKS = 5;
    private static final int FADE_TICKS = 10;
    /** The lightnings change their way after this many ticks. */
    private static final int BOLT_TICKS = 3;
    private static final int BOLTS = 3;
    private static final int BOLT_BENDS = 8;
    private static final float BOLT_WIDTH = 0.32f;

    @Override
    public int ticks(JudgementSwordPower power, int act) {
        return fallTime(power) + power.stay() * SharedConstants.TICKS_PER_SECOND + FADE_TICKS;
    }

    private static int fallTime(JudgementSwordPower power) {
        return power.warning() * SharedConstants.TICKS_PER_SECOND;
    }

    @Override
    public AABB bounds(JudgementSwordPower power, Vec3 place, FusionPair pair) {
        double side = CLOUD_REACH + 3;
        return new AABB(place, place).inflate(side, 1, side).expandTowards(0, SKY + LENGTH, 0);
    }

    @Override
    public void draw(JudgementSwordPower power, SceneCanvas canvas) {
        int fall = fallTime(power);
        float left = canvas.fade(FADE_TICKS);
        drawClouds(canvas, canvas.part(0, fall / 2f) * (1 - canvas.part(fall + 10, fall + 40)));
        canvas.flat(MARK, 0.03f, power.reach() * Mth.lerp(canvas.part(0, 8), 1.5f, 1), canvas.age() / 90,
                SceneCanvas.WHITE, canvas.part(0, 8) * left);
        if (canvas.age() < fall) {
            drawSmallSwords(canvas, fall);
        } else {
            // It flares each time it strikes
            float beat = (canvas.age() - fall) % SharedConstants.TICKS_PER_SECOND / SharedConstants.TICKS_PER_SECOND;
            canvas.flat(SHOCK, 0.05f, power.reach() * canvas.part(fall - 1, fall + 4), 0, SceneCanvas.WHITE,
                    Mth.lerp(beat, 1, 0.35f) * left);
            drawBolts(canvas, power.reach(), left);
        }
        float down = canvas.part(fall - FALL_TICKS, fall);
        float bottom = Mth.lerp(down * down, SKY, -DEPTH);
        float alpha = canvas.part(fall * 0.5f, fall * 0.8f) * left;
        canvas.standing(SWORD, 0, 0, bottom, bottom + LENGTH, WIDTH, SceneCanvas.WHITE, alpha);
        canvas.standing(SWORD, 0, 0, bottom, bottom + LENGTH, WIDTH, SceneCanvas.WHITE, alpha * 0.35f);
    }

    private static void drawClouds(SceneCanvas canvas, float alpha) {
        for (int i = 0; i < CLOUDS; i++) {
            float turn = i * 2.4f + canvas.age() / 200;
            float far = CLOUD_REACH * ((float) i / CLOUDS * 0.8f + 0.1f);
            float bottom = CLOUD_HEIGHT + 0.5f * Mth.sin(i * 5) - 1.6f;
            canvas.standing(CLOUD, far * Mth.cos(turn), far * Mth.sin(turn), bottom, bottom + 3.2f, 6.4f, CLOUD_COLOR,
                    alpha * 0.9f);
        }
    }

    /** They wind up to the sky, where they melt into the giant one. */
    private static void drawSmallSwords(SceneCanvas canvas, int fall) {
        for (int i = 0; i < SMALL_SWORDS; i++) {
            float start = fall * 0.25f * i / SMALL_SWORDS;
            float way = canvas.part(start, start + fall * 0.55f);
            float turn = Mth.TWO_PI * i / SMALL_SWORDS + way * 2.5f;
            float far = 5.5f * (1 - way * way);
            float height = (SKY + 3) * way * way;
            // Upside down: they fly with their point first
            canvas.standing(SWORD, far * Mth.cos(turn), far * Mth.sin(turn), height + SMALL_LENGTH, height,
                    SMALL_LENGTH / 4, SceneCanvas.WHITE, Math.min(1, way * 6) * Math.min(1, (1 - way) * 5));
        }
    }

    private static void drawBolts(SceneCanvas canvas, float reach, float alpha) {
        int moment = (int) canvas.age() / BOLT_TICKS;
        for (int i = 0; i < BOLTS; i++) {
            int index = moment * BOLTS + i;
            float turn = canvas.chance(index) * Mth.TWO_PI;
            float far = reach * Mth.lerp(canvas.chance(index + 7), 0.5f, 1);
            Vector3f from = new Vector3f(0, 3.4f, 0);
            Vector3f to = new Vector3f(far * Mth.cos(turn), 0.1f, far * Mth.sin(turn));
            // The light around it, then its heart
            canvas.lightning(BOLT, from, to, BOLT_BENDS, 1.1f, BOLT_WIDTH, index, BOLT_COLOR, alpha * 0.5f);
            canvas.lightning(BOLT, from, to, BOLT_BENDS, 1.1f, BOLT_WIDTH / 3, index, SceneCanvas.WHITE, alpha);
        }
    }
}
