package net.ctd.ctdmod.client.forge.weapon;

import org.jetbrains.annotations.Nullable;
import org.joml.Matrix4f;
import org.joml.Vector2f;
import org.joml.Vector3f;

import net.ctd.ctdmod.client.combat.anim.CombatAnimation;
import net.ctd.ctdmod.client.combat.anim.CombatAnimations;
import net.ctd.ctdmod.client.fx.FxBrush;
import net.ctd.ctdmod.client.fx.WorldEffect;
import net.ctd.ctdmod.client.fx.WorldEffects;
import net.minecraft.util.Mth;
import net.minecraft.util.RandomSource;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.phys.Vec3;

/**
 * What a blade leaves on whoever it cuts, for an instant: a white gash that opens the way the blade went, bigger if the blow is a great one, and red
 * splinters thrown the same way. A blade that pierces leaves a burst, a fist a white shock.
 */
public final class SlashMark implements WorldEffect {
    private static final int WHITE = 0xFFFFFF;
    private static final int RED = 0xE01822;
    /** Ticks. */
    private static final int LENGTH = 7;
    /** Where the cuts are, as a share of the height of the body. */
    private static final float MIDDLE = 0.62f;
    private static final float HALF = 0.95f;
    private static final float WIDE = 0.075f;
    private static final float GREAT = 1.45f;
    private static final int SPLINTERS = 9;
    private static final float FLY = 1.15f;
    private static final float SPLINTER = 0.2f;
    /** How far aside of the gash the splinters fly, in radians. */
    private static final float SPREAD = 0.7f;
    /** Seen from its end, a gash is not shorter than this share of itself. */
    private static final float SHORTEST = 0.35f;
    private static final float PIERCED = 0.55f;
    private static final float SHOCK = 0.24f;

    private final Vec3 at;
    private final boolean strong;
    /** In the world, or nothing if the blade pierced. */
    @Nullable
    private final Vector3f cut;
    private final boolean fist;
    private final int seed;
    private int age;

    private SlashMark(Entity target, @Nullable Vector3f cut, boolean fist, boolean strong) {
        this.fist = fist;
        at = target.position().add(0, target.getBbHeight() * MIDDLE, 0);
        this.strong = strong;
        this.cut = cut;
        seed = RandomSource.create().nextInt();
    }

    /** @param movement {@code <style>/<movement>} of who strikes */
    public static void show(@Nullable Entity target, @Nullable Entity striker, String movement, boolean strong) {
        CombatAnimation animation = CombatAnimations.get(movement);
        if (target == null || striker == null || animation == null) {
            return;
        }
        if (animation.slashes() > 0 && striker instanceof LivingEntity body) {
            WorldEffects.add(new SlashesShock(target.position().add(0, target.getBbHeight() * MIDDLE, 0), animation.slashes(), BladeTrail.light(body)));
            return;
        }
        if (animation.isPaired()) {
            for (int side : animation.fists()) {
                WorldEffects.add(new SlashMark(target, across(striker, animation.cutWay(side)), false, strong));
            }
            return;
        }
        Vector2f way = animation.cutWay();
        WorldEffects.add(new SlashMark(target, across(striker, way), animation.fists().length > 0, strong));
    }

    /** From the eyes of who strikes to the world. */
    @Nullable
    private static Vector3f across(Entity striker, @Nullable Vector2f way) {
        float yaw = striker.getYHeadRot() * Mth.DEG_TO_RAD;
        return way == null ? null : new Vector3f(-Mth.cos(yaw) * way.x, way.y, -Mth.sin(yaw) * way.x);
    }

    @Override
    public void tick() {
        age++;
    }

    @Override
    public boolean isOver() {
        return age >= LENGTH;
    }

    @Override
    public void render(FxBrush fx, float partialTick) {
        float time = Math.min(1, (age + partialTick) / LENGTH);
        Vector3f middle = at.subtract(fx.camera()).toVector3f();
        if (middle.lengthSquared() < 0.05f) {
            return;
        }
        // nearer than the body it cuts
        middle.mul(1 - Math.min(0.5f, 0.5f / middle.length()));
        Vector3f right = new Vector3f(middle).negate().cross(new Vector3f(0, 1, 0)).normalize();
        Vector3f up = new Vector3f(right).cross(middle).normalize();
        float size = strong ? GREAT : 1;
        float open = 1 - (1 - Math.min(1, time * 3)) * (1 - Math.min(1, time * 3));
        float strength = 1 - time * time;
        LightBrush light = new LightBrush(new Matrix4f());
        RandomSource random = RandomSource.create(seed);
        if (fist) {
            light.facing(LightBrush.Light.SHOCK, middle, SHOCK * size * (0.35f + 0.65f * open), 0, WHITE, 0.5f * strength, 5);
            light.facing(LightBrush.Light.STAR, middle, 0.5f * PIERCED * size * (1 - time), 0, WHITE, strength, 5);
        } else if (cut == null) {
            light.facing(LightBrush.Light.STAR, middle, PIERCED * size * (0.6f + 0.4f * open), 0, WHITE, strength, 5);
            for (int i = 0; i < SPLINTERS; i++) {
                splinter(light, middle, around(right, up, Mth.TWO_PI * (i + random.nextFloat()) / SPLINTERS), size, open, time, random, i);
            }
        } else {
            // as the viewer sees it, from wherever they are
            Vector3f way = new Vector3f(right).mul(cut.dot(right)).fma(cut.dot(up), up);
            float seen = way.length();
            way = seen < 1e-3f ? new Vector3f(right) : way.div(seen);
            float half = HALF * size * Math.max(SHORTEST, seen);
            Vector3f from = new Vector3f(middle).fma(-half, way);
            light.line(LightBrush.Light.CUT, from, new Vector3f(from).fma(2 * half * open, way), WIDE * size * (1 - 0.8f * time), WHITE, strength, 5);
            float angle = (float) Math.atan2(way.dot(up), way.dot(right));
            for (int i = 0; i < SPLINTERS; i++) {
                splinter(light, middle, around(right, up, angle + SPREAD * (random.nextFloat() * 2 - 1)), size, open, time, random, i);
            }
        }
        light.paint();
    }

    private static void splinter(LightBrush light, Vector3f middle, Vector3f way, float size, float open, float time, RandomSource random, int seed) {
        Vector3f tip = new Vector3f(middle).fma(size * FLY * (0.35f + 0.65f * random.nextFloat()) * open, way);
        light.line(LightBrush.Light.CUT, new Vector3f(tip).fma(-SPLINTER * size * (1 - time), way), tip, WIDE * 0.45f, RED, 1 - time * time, seed);
    }

    private static Vector3f around(Vector3f right, Vector3f up, float angle) {
        return new Vector3f(right).mul(Mth.cos(angle)).fma(Mth.sin(angle), up);
    }

    @Override
    public Vec3 center() {
        return at;
    }

    @Override
    public double reach() {
        return 48;
    }
}
