package net.ctd.ctdmod.client.forge.weapon;

import java.util.ArrayList;
import java.util.List;

import org.joml.Matrix4f;
import org.joml.Vector3f;

import net.ctd.ctdmod.client.fx.FxBrush;
import net.ctd.ctdmod.client.fx.WorldEffect;
import net.ctd.ctdmod.client.fx.WorldEffects;
import net.ctd.ctdmod.combat.feat.RiftFeat;
import net.ctd.ctdmod.combat.feat.RiftWay;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.util.Mth;
import net.minecraft.util.RandomSource;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.phys.Vec3;

/** The ground that splits ahead of a blow: a black cleft that burns at its lips, and slabs that rise on both sides of it as it runs. See {@link RiftFeat}. */
public final class RiftShock implements WorldEffect {
    /** The light of the Peng, whatever the weapon. */
    static final int EMBER = 0xFF7A1E;
    /** Ticks it stays open once it is whole, and those to close. */
    private static final int STAY = 16;
    private static final int CLOSE = 10;
    /** Half of its width in the middle, in blocks, and how far it strays from its way. */
    private static final float HALF = 0.62f;
    private static final float ASTRAY = 0.26f;
    private static final float LIFT = 0.05f;
    /** How far behind its head the light stands up, in points. */
    private static final int BLAZE = 5;
    private static final float HIGH = 1.7f;
    private static final float SHAKE = 0.45f;

    private final Vec3 middle;
    private final List<Vec3> points = new ArrayList<>();
    private final Vec3 aside;
    private final float runs;
    private final int seed;
    private final Furrow stones;
    private int age;

    /** @param from before the feet of who strikes, where it starts @param way level, of length 1 */
    RiftShock(LivingEntity body, Vec3 from, Vec3 way, float length) {
        aside = new Vec3(way.z, 0, -way.x);
        RandomSource random = RandomSource.create();
        seed = random.nextInt(64);
        Vec3 at = from;
        for (double done = 0; at != null && done <= length; done += RiftWay.STEP) {
            points.add(at.add(aside.scale(done == 0 ? 0 : ASTRAY * (2 * random.nextFloat() - 1))));
            at = RiftWay.next(body.level(), body, at, way, RiftWay.STEP);
        }
        runs = (float) (points.size() * RiftWay.STEP) / RiftFeat.SPEED;
        middle = points.get(points.size() / 2);
        stones = new Furrow(body.level(), points.getFirst(), points.getLast(), Math.max(1, Math.round(runs)), false);
        WorldEffects.sound(middle, SoundEvents.MACE_SMASH_GROUND_HEAVY, 0.8f, 0.6f);
        WorldEffects.sound(middle, SoundEvents.RAVAGER_ATTACK, 0.7f, 0.6f);
    }

    @Override
    public void tick() {
        stones.tick();
        age++;
    }

    @Override
    public boolean isOver() {
        return age >= runs + STAY + CLOSE && stones.isOver();
    }

    @Override
    public void render(FxBrush fx, float partialTick) {
        stones.render(fx, partialTick);
        float time = age + partialTick;
        float closed = Mth.clamp((time - runs - STAY) / CLOSE, 0, 1);
        int head = Math.min(points.size() - 1, (int) (points.size() * time / runs));
        if (head < 2 || closed >= 1) {
            return;
        }
        Vector3f[] left = new Vector3f[head + 1];
        Vector3f[] right = new Vector3f[head + 1];
        float half = HALF * (1 - closed * closed);
        for (int i = 0; i <= head; i++) {
            Vector3f at = fx.local(points.get(i)).add(0, LIFT, 0);
            Vector3f off = aside.toVector3f().mul(half);
            left[i] = new Vector3f(at).sub(off);
            right[i] = at.add(off);
        }
        LightBrush light = new LightBrush(new Matrix4f());
        light.trail(LightBrush.Light.RIFT, left, right, EMBER, 1 - closed * closed, seed);
        for (int i = Math.max(1, head - BLAZE); i <= head && time < runs + BLAZE; i++) {        // the light that comes out where it has just opened
            float near = 1 - (head - i) / (float) BLAZE;
            float gone = Mth.clamp((time - runs) / BLAZE, 0, 1);
            Vector3f foot = fx.local(points.get(i));
            light.line(LightBrush.Light.SPARK, foot, new Vector3f(foot).add(0, HIGH * near + 0.3f, 0), 0.22f, EMBER, 0.85f * near * (1 - gone), i);
        }
        light.paint();
    }

    @Override
    public float shake(float partialTick) {
        return SHAKE * Math.max(0, 1 - (age + partialTick) / (runs + 4));
    }

    @Override
    public Vec3 center() {
        return middle;
    }

    @Override
    public double reach() {
        return 48;
    }
}
