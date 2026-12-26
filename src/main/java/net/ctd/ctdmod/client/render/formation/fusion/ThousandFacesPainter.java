package net.ctd.ctdmod.client.render.formation.fusion;

import com.google.common.collect.MapMaker;
import net.ctd.ctdmod.formation.FormationRunner;
import net.ctd.ctdmod.formation.FormationShape;
import net.ctd.ctdmod.formation.fusion.EntityLook;
import net.ctd.ctdmod.formation.fusion.LastingScene;
import net.ctd.ctdmod.formation.fusion.MergedZones;
import net.ctd.ctdmod.formation.fusion.ThousandFacesPower;
import net.ctd.ctdmod.formation.trap.LabyrinthEffect;
import net.ctd.ctdmod.network.FusionScenePayload;
import net.minecraft.SharedConstants;
import net.minecraft.client.Minecraft;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.client.renderer.LevelRenderer;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.core.BlockPos;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import org.joml.Vector3f;

import java.util.Map;
import java.util.Optional;

/**
 * Draws a {@link ThousandFacesPower}: the low mist, and the false doubles running in the labyrinth. The pictures come
 * from {@code art/formations/faces_textures.py}.
 */
final class ThousandFacesPainter implements FusionPainter<ThousandFacesPower> {
    private static final RenderType CLOUD = SceneCanvas.glow("judgement_cloud");
    private static final RenderType STEPS = SceneCanvas.glow("faces_steps");
    private static final RenderType AURA = SceneCanvas.glow("faces_aura");
    private static final int CLOUD_COLOR = 0xC8C4EB;
    private static final int LILAC = 0xC4ACFF;
    private static final int CLOUDS = 8;
    private static final float CLOUD_ALPHA = 0.28f;
    private static final int FADE_TICKS = 20;
    /** The corridor where they run, from the middle to the edge. */
    private static final double RING = 0.55;
    private static final float SPEED = 0.22f;
    /** Pictures of a double: itself, and the pale ones behind it. Their distance is in ticks. */
    private static final int[] DYES = {0xC8C4ACFF, 0x58C4ACFF, 0x30C4ACFF};
    private static final int DELAY = 4;
    private static final int STEP_PAIRS = 5;
    private static final float STEP_LENGTH = 0.42f;
    private static final float STEP_WIDTH = 0.24f;
    /** Heights to look for the ground from the one before, the best first. */
    private static final int[] HEIGHTS = {0, 1, -1, 2, -2, 3, -3};

    /** The bodies of the doubles that are drawn now. */
    private final Map<FusionAct, Optional<Likeness>> bodies = new MapMaker().weakKeys().makeMap();

    @Override
    public int ticks(ThousandFacesPower power, int act) {
        return act == ThousandFacesPower.ACT_DOUBLE ? power.doubleSeconds() * SharedConstants.TICKS_PER_SECOND
                : LastingScene.TICKS;
    }

    @Override
    public boolean isRenewed() {
        return true;
    }

    @Override
    public int fadeTicks() {
        return FADE_TICKS;
    }

    @Override
    public AABB bounds(ThousandFacesPower power, Vec3 place, FusionPair pair) {
        return pair.zones().bounds().inflate(1);
    }

    @Override
    public void draw(ThousandFacesPower power, SceneCanvas canvas) {
        if (canvas.act().kind() == FusionScenePayload.START) {
            drawMist(canvas, canvas.pair().zones().first(), 0);
            drawMist(canvas, canvas.pair().zones().second(), CLOUDS);
        } else {
            bodies.computeIfAbsent(canvas.act(), ThousandFacesPainter::bodyFor)
                    .ifPresent(body -> drawDouble(canvas, body));
        }
    }

    private static void drawMist(SceneCanvas canvas, FormationShape zone, int first) {
        Vector3f middle = canvas.at(MergedZones.centerOf(zone));
        float alpha = CLOUD_ALPHA * canvas.part(0, FADE_TICKS) * canvas.fade(FADE_TICKS);
        for (int i = first; i < first + CLOUDS; i++) {
            float turn = Mth.TWO_PI * i / CLOUDS + canvas.age() / 400;
            float far = (float) zone.reach() * Mth.lerp(canvas.chance(i), 0.35f, 0.85f);
            float bottom = middle.y - 0.2f + 0.3f * canvas.chance(i + 50);
            canvas.standing(CLOUD, middle.x + far * Mth.cos(turn), middle.z + far * Mth.sin(turn), bottom,
                    bottom + 1.5f, 5, CLOUD_COLOR, alpha);
        }
    }

    // DOUBLES

    private static Optional<Likeness> bodyFor(FusionAct act) {
        ClientLevel level = Minecraft.getInstance().level;
        return level.getEntity(act.subject()) instanceof LivingEntity enemy
                ? Likeness.of(level, EntityLook.of(enemy)) : Optional.empty();
    }

    private static void drawDouble(SceneCanvas canvas, Likeness body) {
        FormationRunner labyrinth = canvas.pair().first().effect() instanceof LabyrinthEffect ? canvas.pair().first()
                : canvas.pair().second();
        FormationShape zone = labyrinth == canvas.pair().first() ? canvas.pair().zones().first()
                : canvas.pair().zones().second();
        Track track = new Track(zone, canvas.act().place(), canvas.chance(0) < 0.5f ? 1 : -1);
        float alpha = canvas.part(0, FADE_TICKS / 2f) * canvas.fade(FADE_TICKS);
        Level level = labyrinth.level();
        for (int i = DYES.length - 1; i >= 0; i--) {
            float age = canvas.age() - i * DELAY;
            if (age < 0) {
                continue;
            }
            Vec3 place = track.on(level, age);
            Vector3f from = canvas.at(place);
            float partial = Mth.frac(age);
            body.turn(place, track.yawAt(age), track.yawAt(age), 0, (int) age);
            body.walk(age * SPEED * 4, 1, partial);
            canvas.poseStack().pushPose();
            canvas.poseStack().translate(from.x, from.y, from.z);
            int dye = DYES[i];
            body.draw(canvas.poseStack(), new DyedBuffers(canvas.buffers(), fadedBy(dye, alpha)),
                    LevelRenderer.getLightColor(level, BlockPos.containing(place)), partial);
            canvas.poseStack().popPose();
            if (i == 0) {
                canvas.standing(AURA, from.x, from.z, from.y - 0.1f, from.y + 2.8f, 2.2f, LILAC, 0.35f * alpha);
            }
        }
        for (int i = 1; i <= STEP_PAIRS; i++) {
            float age = canvas.age() - i * 2 * STEP_LENGTH / SPEED;
            if (age > 0) {
                drawSteps(canvas, canvas.at(track.on(level, age)).add(0, 0.03f, 0), track.yawAt(age),
                        alpha * (1 - i / (STEP_PAIRS + 1f)));
            }
        }
    }

    private static int fadedBy(int color, float alpha) {
        return color & 0xFFFFFF | (int) ((color >>> 24) * alpha) << 24;
    }

    /** Their picture goes to the right. */
    private static void drawSteps(SceneCanvas canvas, Vector3f place, float yaw, float alpha) {
        float turn = yaw * Mth.DEG_TO_RAD;
        Vector3f ahead = new Vector3f(-Mth.sin(turn), 0, Mth.cos(turn)).mul(STEP_LENGTH);
        Vector3f side = new Vector3f(-ahead.z, 0, ahead.x).normalize(STEP_WIDTH);
        canvas.picture(STEPS, place.sub(ahead, new Vector3f()).sub(side), place.add(ahead, new Vector3f()).sub(side),
                place.add(ahead, new Vector3f()).add(side), place.sub(ahead, new Vector3f()).add(side), 0, 0, 1, 1,
                LILAC, alpha);
    }

    /**
     * A corridor all around the labyrinth.
     *
     * @param way 1 or -1
     */
    private record Track(FormationShape zone, Vec3 start, int way) {
        private double radius() {
            return zone.reach() * RING;
        }

        private double turnAt(float age) {
            Vec3 center = MergedZones.centerOf(zone);
            return Math.atan2(start.z - center.z, start.x - center.x) + way * age * SPEED / radius();
        }

        /** Its place, on the ground. */
        Vec3 on(Level level, float age) {
            double turn = turnAt(age);
            Vec3 place = MergedZones.centerOf(zone).add(radius() * Math.cos(turn), start.y - zone.core().getY(),
                    radius() * Math.sin(turn));
            BlockPos feet = BlockPos.containing(place);
            for (int height : HEIGHTS) {
                BlockPos tried = feet.above(height);
                if (level.getBlockState(tried).getCollisionShape(level, tried).isEmpty()
                        && !level.getBlockState(tried.below()).getCollisionShape(level, tried.below()).isEmpty()) {
                    return new Vec3(place.x, tried.getY(), place.z);
                }
            }
            return place;
        }

        float yawAt(float age) {
            double turn = turnAt(age);
            return (float) Math.toDegrees(Math.atan2(-way * -Math.sin(turn), way * Math.cos(turn)));
        }
    }
}
