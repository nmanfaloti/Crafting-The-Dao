package net.ctd.ctdmod.client.render.formation.fusion;

import net.ctd.ctdmod.formation.fusion.ColossusPower;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.util.Mth;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import org.joml.Vector3f;

/**
 * Draws what the giant of a {@link ColossusPower} does. The giant itself is an entity. The pictures come from
 * {@code art/formations/storm_textures.py}.
 */
final class ColossusPainter implements FusionPainter<ColossusPower> {
    private static final RenderType SHOCK = SceneCanvas.glow("colossus_shock");
    private static final RenderType RAY = SceneCanvas.glow("colossus_ray");
    private static final int RAY_COLOR = 0xFFDC6E;
    private static final int SHOCK_TICKS = 24;
    private static final int RAY_TICKS = 14;
    private static final float RAY_WIDTH = 0.95f;
    /** Blocks covered by the picture. */
    private static final float RAY_LENGTH = 2;
    private static final float RAY_SPEED = 0.35f;

    @Override
    public int ticks(ColossusPower power, int act) {
        return act == ColossusPower.ACT_SHOCK ? SHOCK_TICKS : RAY_TICKS;
    }

    @Override
    public AABB bounds(ColossusPower power, Vec3 place, FusionPair pair) {
        return new AABB(place, place).inflate(power.rayRange());
    }

    @Override
    public void draw(ColossusPower power, SceneCanvas canvas) {
        switch (canvas.act().kind()) {
            case ColossusPower.ACT_SHOCK -> canvas.flat(SHOCK, 0.05f,
                    power.reach() * Mth.lerp(canvas.part(0, 5), 0.4f, 1), canvas.chance(0) * Mth.TWO_PI,
                    SceneCanvas.WHITE, canvas.fade(SHOCK_TICKS / 2f));
            case ColossusPower.ACT_RAY -> canvas.latest(ColossusPower.ACT_AIM)
                    .ifPresent(aim -> drawRay(canvas, canvas.at(aim.place())));
            default -> { // Only tells where a ray starts
            }
        }
    }

    private static void drawRay(SceneCanvas canvas, Vector3f from) {
        float length = from.length();
        Vector3f side = from.cross(canvas.eye(), new Vector3f())
                .normalize(RAY_WIDTH / 2 * Mth.lerp(canvas.part(0, 3), 0.3f, 1));
        float flow = -canvas.age() * RAY_SPEED;
        Vector3f to = new Vector3f();
        canvas.picture(RAY, from.sub(side, new Vector3f()), to.sub(side, new Vector3f()), to.add(side, new Vector3f()),
                from.add(side, new Vector3f()), flow, 0, flow + length / RAY_LENGTH, 1, RAY_COLOR,
                canvas.fade(RAY_TICKS / 2f));
    }
}
