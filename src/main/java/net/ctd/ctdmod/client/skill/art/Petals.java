package net.ctd.ctdmod.client.skill.art;

import java.util.ArrayList;
import java.util.List;

import org.joml.Vector3f;

import net.ctd.ctdmod.client.forge.weapon.LightBrush;
import net.ctd.ctdmod.client.fx.FxBrush;
import net.ctd.ctdmod.skill.art.ArtColor;
import net.minecraft.util.Mth;
import net.minecraft.util.RandomSource;
import net.minecraft.world.phys.Vec3;

/** Petals of light, or any other small thing, that an art leaves in the air: they are flung, then drift down as they turn over. */
public final class Petals {
    /** What is left of their speed after each tick, and how fast they come to fall, in blocks per tick. */
    private static final double DRAG = 0.86;
    private static final double FALLS = 0.004;
    private static final float SPINS = 0.35f;
    private static final float SMALL = 0.07f;
    private static final float LARGE = 0.15f;
    private static final float SHORT = 14;
    private static final float LONG = 34;
    /** Share of its life a petal takes to fade. */
    private static final float FADES = 0.4f;

    /** Nearer to the eyes than this, in blocks, one is seen through. */
    private static final float NEAR = 3;

    private static final class Petal {
        private Vec3 at;
        private Vec3 before;
        private Vec3 speed;
        private final float size;
        private final float life;
        private final float phase;
        private final boolean bright;
        private int age;

        private Petal(Vec3 at, Vec3 speed, RandomSource random) {
            this.at = at;
            before = at;
            this.speed = speed;
            size = Mth.lerp(random.nextFloat(), SMALL, LARGE);
            life = Mth.lerp(random.nextFloat(), SHORT, LONG);
            phase = random.nextFloat() * Mth.TWO_PI;
            bright = random.nextBoolean();
        }
    }

    private final List<Petal> all = new ArrayList<>();
    private final RandomSource random = RandomSource.create();
    private final ArtColor color;
    private final LightBrush.Light light;

    public Petals(ArtColor color, LightBrush.Light light) {
        this.light = light;
        this.color = color;
    }

    /** @param way where they are flung on the whole @param spread how much each goes its own way, in blocks per tick */
    public void fling(Vec3 at, Vec3 way, double spread) {
        all.add(new Petal(at, way.add((random.nextDouble() - 0.5) * 2 * spread, random.nextDouble() * spread, (random.nextDouble() - 0.5) * 2 * spread), random));
    }

    public void burst(Vec3 at, int count, double spread) {
        for (int i = 0; i < count; i++) {
            fling(at, Vec3.ZERO, spread);
        }
    }

    /** From 0 to 1, at random. */
    public double draw() {
        return random.nextDouble();
    }

    public void tick() {
        for (Petal petal : all) {
            petal.age++;
            petal.before = petal.at;
            petal.speed = petal.speed.scale(DRAG).add(0, -FALLS, 0);
            petal.at = petal.at.add(petal.speed);
        }
        all.removeIf(petal -> petal.age >= petal.life);
    }

    public boolean isEmpty() {
        return all.isEmpty();
    }

    public void draw(FxBrush fx, LightBrush brush, float partialTick) {
        for (Petal petal : all) {
            float time = petal.age + partialTick;
            float shown = Mth.clamp((1 - time / petal.life) / FADES, 0, 1);
            Vector3f at = fx.local(petal.before.lerp(petal.at, partialTick));
            float turn = petal.phase + SPINS * time;
            Vector3f along = new Vector3f(Mth.cos(turn), 0.6f * Mth.sin(1.7f * turn), Mth.sin(turn)).normalize(petal.size);
            Vector3f across = new Vector3f(along).cross(Mth.sin(petal.phase), 1.2f, Mth.cos(petal.phase)).normalize(petal.size * 0.9f);
            brush.quad(light, at, across, along, petal.bright ? color.bright() : color.deep(), shown * brush.away(at, NEAR), 0);
        }
    }
}
