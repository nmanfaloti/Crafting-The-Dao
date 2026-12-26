package net.ctd.ctdmod.client.render.formation.fusion;

import net.ctd.ctdmod.client.vfx.BlackHoleLens;
import net.ctd.ctdmod.client.vfx.LateBuffers;
import net.ctd.ctdmod.formation.fusion.BlackStarPower;
import net.minecraft.SharedConstants;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.util.Mth;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import org.joml.Vector3f;

/**
 * Draws a {@link BlackStarPower}: a black sphere that bends the world and pulls the light, then bursts. The pictures
 * come from {@code art/formations/fusion_textures.py}.
 */
final class BlackStarPainter implements FusionPainter<BlackStarPower> {
    private static final RenderType PULL = SceneCanvas.glow("star_pull");
    private static final RenderType DISC = SceneCanvas.glow("star_disc");
    private static final RenderType SHOCK = SceneCanvas.glow("judgement_shock");
    private static final RenderType LIGHT = SceneCanvas.glow("bolt");
    private static final int COLOR = 0xB084FF;
    private static final int LIGHT_COLOR = 0xFFBEEB;
    private static final float RADIUS = 1.28f;
    private static final float PULL_RADIUS = 7;
    private static final float DISC_RADIUS = 3.6f;
    private static final int GROW_TICKS = 12;
    private static final int SHRINK_TICKS = 5;
    private static final int BURST_TICKS = 14;
    private static final int STREAKS = 26;
    private static final int STREAK_TICKS = 24;
    private static final int BURST_BOLTS = 9;

    @Override
    public int ticks(BlackStarPower power, int act) {
        return burstTime(power) + BURST_TICKS;
    }

    private static int burstTime(BlackStarPower power) {
        return power.pull() * SharedConstants.TICKS_PER_SECOND;
    }

    @Override
    public AABB bounds(BlackStarPower power, Vec3 place, FusionPair pair) {
        return new AABB(place, place).inflate(PULL_RADIUS);
    }

    @Override
    public void draw(BlackStarPower power, SceneCanvas canvas) {
        int burst = burstTime(power);
        float ground = 0.06f - power.height();
        if (canvas.age() >= burst) {
            drawBurst(canvas, canvas.part(burst, burst + BURST_TICKS), ground);
            return;
        }
        float open = canvas.part(0, GROW_TICKS);
        float size = open * (1 - canvas.part(burst - SHRINK_TICKS, burst));
        canvas.flat(PULL, ground, PULL_RADIUS * open, canvas.age() / 18, SceneCanvas.WHITE, open);
        canvas.flat(DISC, 0, DISC_RADIUS * size, canvas.age() / 7, SceneCanvas.WHITE, size);
        drawStreaks(canvas, open);
        BlackHoleLens.render(canvas.poseStack(), LateBuffers.get(), RADIUS * size, COLOR, open);
    }

    /** Light falling into it from all around. */
    private static void drawStreaks(SceneCanvas canvas, float alpha) {
        for (int i = 0; i < STREAKS; i++) {
            float life = Mth.frac(canvas.age() / STREAK_TICKS + canvas.chance(i));
            float turn = Mth.TWO_PI * canvas.chance(i + 100);
            float up = Mth.lerp(canvas.chance(i + 200), -0.7f, 0.7f);
            Vector3f way = new Vector3f(Mth.cos(turn), up, Mth.sin(turn)).normalize();
            float far = Mth.lerp(life * life, PULL_RADIUS, RADIUS);
            canvas.line(LIGHT, way.mul(far, new Vector3f()), way.mul(far + 0.8f, new Vector3f()), 0.12f, LIGHT_COLOR,
                    alpha * Mth.sin(life * Mth.PI));
        }
    }

    private static void drawBurst(SceneCanvas canvas, float progress, float ground) {
        float left = 1 - progress;
        float far = PULL_RADIUS * Mth.sqrt(progress);
        canvas.flat(SHOCK, ground, far, 0, LIGHT_COLOR, left);
        canvas.flat(DISC, 0, far, progress, SceneCanvas.WHITE, left);
        for (int i = 0; i < BURST_BOLTS; i++) {
            float turn = Mth.TWO_PI * (i + canvas.chance(i)) / BURST_BOLTS;
            float up = Mth.lerp(canvas.chance(i + 50), -0.6f, 0.6f);
            canvas.lightning(LIGHT, new Vector3f(), new Vector3f(Mth.cos(turn), up, Mth.sin(turn)).normalize(far), 6,
                    1, 0.25f, i, COLOR, left);
        }
    }
}
