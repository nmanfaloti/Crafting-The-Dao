package net.ctd.ctdmod.client.forge.weapon;

import org.joml.Matrix4f;
import org.joml.Vector3f;

import net.ctd.ctdmod.client.fx.FxBrush;
import net.ctd.ctdmod.client.fx.WorldEffect;
import net.ctd.ctdmod.client.fx.WorldEffects;
import net.ctd.ctdmod.client.vfx.LightningTint;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.util.Mth;
import net.minecraft.util.RandomSource;
import net.minecraft.world.phys.Vec3;

/** The cut of the swords of the Taoists: a thin edge of gold, and the stars it leaves where it passed, that lightning ties one to the next. */
final class StarArcShock implements WorldEffect {
    /** Ticks: its whole life, the time to be drawn, and that of the edge. */
    private static final float LENGTH = 15;
    private static final float DRAWN = 3;
    private static final float EDGE = 7;
    private static final int PARTS = 26;
    /** How far apart two stars are on it, in blocks. */
    private static final float APART = 1.35f;
    private static final int FEWEST = 4;
    /** Shares of the size: how thick the edge is where it ends, and how much a star strays from it. */
    private static final float THICK = 0.30f;
    private static final float STRAYS = 0.16f;
    private static final float STAR = 0.42f;
    private static final float WIRE = 0.07f;
    private static final float SHAKE = 0.12f;

    private final Vec3 at;
    private final Vector3f way;
    private final Vector3f aside;
    private final Vector3f up;
    private final float size;
    private final float arc;
    private final int stars;
    private final int seed = RandomSource.create().nextInt(1 << 12);
    private int age;

    /** @param aside to which side its head is drawn, square to the way @param arc in radians */
    StarArcShock(Vec3 at, Vector3f way, Vector3f aside, float size, float arc) {
        this.at = at;
        this.way = way;
        this.aside = aside;
        up = new Vector3f(way).cross(aside);
        this.size = size;
        this.arc = arc;
        stars = Math.max(FEWEST, Math.round(size * arc / APART));
        WorldEffects.sound(at, SoundEvents.AMETHYST_BLOCK_CHIME, 0.9f, 1.3f + 0.3f * (seed % 3));
        WorldEffects.sound(at, SoundEvents.TRIDENT_THROW.value(), 0.35f + 0.08f * size, 1.5f);
    }

    /** @param k 0 at its tail, 1 at its head */
    private Vector3f on(float k, float far) {
        float angle = arc * (k - 0.5f);
        return new Vector3f(way).mul(Mth.cos(angle)).fma(Mth.sin(angle), aside).mul(far);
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
        float time = age + partialTick;
        Vector3f heart = fx.local(at);
        LightBrush light = new LightBrush(new Matrix4f());
        float drawn = Mth.clamp(time / DRAWN, 0, 1);
        float edge = Mth.clamp(1 - (time - DRAWN) / (EDGE - DRAWN), 0, 1);
        if (drawn > 0 && edge > 0) {
            Vector3f[] in = new Vector3f[PARTS + 1];
            Vector3f[] out = new Vector3f[PARTS + 1];
            for (int i = 0; i <= PARTS; i++) {
                float k = (float) i / PARTS * drawn;
                out[i] = on(k, size).add(heart);
                in[i] = on(k, size * (1 - THICK * k * k)).add(heart);
            }
            light.trail(LightBrush.Light.SLASH, in, out, LightningTint.GOLD, edge, seed);
            light.ribbon(LightBrush.Light.CUT, out, k -> 0.05f + 0.05f * k, LightningTint.PALE, k -> edge, true, seed);
        }
        float left = Mth.clamp((LENGTH - time) / (LENGTH - EDGE), 0, 1);
        RandomSource random = RandomSource.create(seed);
        Vector3f before = null;
        int shape = Bolts.shape(seed, time);
        for (int i = 0; i < stars; i++) {
            float k = (i + 0.5f) / stars;
            Vector3f star = on(k, size * (1 - STRAYS * random.nextFloat())).fma(size * STRAYS * (random.nextFloat() - 0.5f), up).add(heart);
            float since = time - DRAWN * k;
            float shown = since <= 0 ? 0 : left * light.away(star, 1.6f);
            float flash = Math.max(0, 1 - since / 5);
            light.facing(LightBrush.Light.STAR, star, STAR * (0.7f + 0.9f * flash + 0.3f * random.nextFloat()), i, LightningTint.PALE, shown, seed + i);
            if (before != null && shown > 0) {
                Bolts.draw(light, Bolts.line(before, star, 0.10f, shape + i), WIRE, LightningTint.GOLD, LightningTint.WHITE, shown);
            }
            before = star;
        }
        light.paint();
    }

    @Override
    public float shake(float partialTick) {
        return SHAKE * Math.max(0, 1 - (age + partialTick) / 4);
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
