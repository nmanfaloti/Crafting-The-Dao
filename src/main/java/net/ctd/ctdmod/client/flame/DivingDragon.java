package net.ctd.ctdmod.client.flame;

import java.util.ArrayList;
import java.util.List;

import org.joml.Vector3f;

import net.ctd.ctdmod.alchemy.AlchemyFlame;
import net.ctd.ctdmod.alchemy.flame.DragonStorm;
import net.ctd.ctdmod.client.alchemy.fx.Bolt;
import net.ctd.ctdmod.client.flame.field.StormPainter;
import net.ctd.ctdmod.client.fx.FxBrush;
import net.ctd.ctdmod.client.fx.WorldEffect;
import net.ctd.ctdmod.client.vfx.Aura.Effect;
import net.ctd.ctdmod.client.vfx.DragonBody;
import net.ctd.ctdmod.network.FlameFallPayload;
import net.minecraft.util.Mth;
import net.minecraft.util.RandomSource;
import net.minecraft.world.phys.Vec3;

/** A dragon of lightning that dives out of the clouds, goes through its prey and vanishes into the ground. */
final class DivingDragon implements WorldEffect {
    /** Ticks for its body to go into the ground, and for the lightning to die. */
    private static final int AFTER = 14;
    private static final float SCALE = 0.95f;
    /** Farther than this from the eye, a lighter model is enough. */
    private static final double FAR = 26;
    private static final int SAMPLES = 40;
    private static final int LEAPS = 3;

    private final FlameFallPayload fall;
    private final AlchemyFlame flame;
    private final float scale;
    /** Its way down: points, and the distance to each from the first. */
    private final Vec3[] way = new Vec3[SAMPLES + 1];
    private final float[] along = new float[SAMPLES + 1];
    private final Vector3f side;
    private final List<Bolt> bolts = new ArrayList<>();
    private int age;

    DivingDragon(FlameFallPayload fall, AlchemyFlame flame, DragonStorm storm) {
        this.fall = fall;
        this.flame = flame;
        this.scale = SCALE * fall.size();
        RandomSource random = RandomSource.create(fall.seed());
        double high = StormPainter.height(storm.radius() * fall.size()) + 2;
        double angle = random.nextDouble() * Mth.TWO_PI;
        Vec3 out = new Vec3(Math.cos(angle), 0, Math.sin(angle));
        Vec3 to = fall.to();
        Vec3 from = new Vec3(to.x, fall.from().y + high, to.z).add(out.scale(high * 0.55));
        Vec3 b = from.add(out.scale(high * 0.35)).add(0, -high * 0.35, 0);
        Vec3 c = to.add(out.scale(-high * 0.20)).add(0, high * 0.45, 0);
        for (int i = 0; i <= SAMPLES; i++) {
            double t = (double) i / SAMPLES;
            double s = 1 - t;
            way[i] = from.scale(s * s * s).add(b.scale(3 * s * s * t)).add(c.scale(3 * s * t * t)).add(to.scale(t * t * t));
            along[i] = i == 0 ? 0 : along[i - 1] + (float) way[i].distanceTo(way[i - 1]);
        }
        this.side = new Vector3f((float) -out.z, 0, (float) out.x);
        bolts.add(new Bolt(random, fall.ticks(), new Vec3(to.x + random.nextGaussian() * 2, fall.from().y + high - 2, to.z + random.nextGaussian() * 2), to, flame.color(), 0.30f * fall.size()));
        for (int i = 0; i < LEAPS; i++) {                                     // it leaps along the ground
            double a = random.nextDouble() * Mth.TWO_PI;
            Vec3 there = to.add(Math.cos(a) * storm.leap() * fall.size(), 0.3, Math.sin(a) * storm.leap() * fall.size());
            bolts.add(new Bolt(random, fall.ticks() + 1, to.add(0, 0.8, 0), there, flame.color(), 0.10f * fall.size()));
        }
    }

    /** The place this far along its way; beyond both ends it goes straight on. */
    private Vec3 place(float distance) {
        if (distance <= 0) {
            return way[0].add(way[0].subtract(way[1]).normalize().scale(-distance));
        }
        for (int i = 1; i <= SAMPLES; i++) {
            if (distance <= along[i]) {
                return way[i - 1].lerp(way[i], (distance - along[i - 1]) / Math.max(1e-4, along[i] - along[i - 1]));
            }
        }
        return way[SAMPLES].add(way[SAMPLES].subtract(way[SAMPLES - 1]).normalize().scale(distance - along[SAMPLES]));
    }

    @Override
    public void tick() {
        if (++age == fall.ticks()) {
            Impact.dust(fall.to(), 1.6f * fall.size());
        }
    }

    @Override
    public boolean isOver() {
        return age > fall.ticks() + AFTER;
    }

    @Override
    public void render(FxBrush brush, float partialTick) {
        float time = age + partialTick;
        float t = time / fall.ticks();
        float whole = along[SAMPLES];
        float snout = whole * (t < 1 ? t * t * 0.55f + t * 0.45f : 1 + 1.55f * (t - 1));                                   // it goes on into the ground at the same speed
        float shown = Math.min(1, time / 3) * Mth.clamp((fall.ticks() + AFTER - time) / 5, 0, 1);
        boolean far = brush.camera().distanceTo(fall.to()) > FAR;
        DragonBody.render(brush.pose(), brush.buffers(), behind -> brush.local(place(snout - behind)), side, scale, far, flame.color(), shown, fall.seed());
        bolts.forEach(bolt -> bolt.render(brush, time));
        if (t < 1) {
            brush.flat(Effect.WAVE, fall.to().add(0, 0.1, 0), 2.6f * fall.size() * (1.4f - 0.4f * t), flame.color(), 0.7f * t, fall.seed());
            return;
        }
        float blown = Mth.clamp((time - fall.ticks()) / AFTER, 0, 1);
        float left = (1 - blown) * (1 - blown);
        brush.flat(Effect.WAVE, fall.to().add(0, 0.12, 0), fall.size() * (1 + 7 * (1 - left)), FlamePainter.accent(flame), left, fall.seed());
        brush.facing(Effect.GLOW, fall.to().add(0, 1, 0), 5 * fall.size(), flame.color(), left * 0.9f, fall.seed());
        brush.facing(Effect.THREADS, fall.to().add(0, 1, 0), 3.2f * fall.size(), 0xFFFFFF, left, fall.seed());
        brush.facing(Effect.SPARKS, fall.to().add(0, 1, 0), 3 * fall.size(), flame.color(), left, fall.seed());
    }

    @Override
    public Vec3 center() {
        return fall.to();
    }

    @Override
    public double reach() {
        return FlameFallPayload.RADIUS;
    }

    @Override
    public float shake(float partialTick) {
        return Math.min(1, 0.6f * fall.size()) * Mth.clamp(1 - (age + partialTick - fall.ticks()) / 10, 0, 1) * (age >= fall.ticks() ? 1 : 0);
    }

    @Override
    public float flash(float partialTick) {
        return 0.16f * bolts.getFirst().light(age + partialTick);
    }
}
