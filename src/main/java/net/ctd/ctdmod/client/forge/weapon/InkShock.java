package net.ctd.ctdmod.client.forge.weapon;

import net.ctd.ctdmod.client.fx.FxBrush;
import net.ctd.ctdmod.client.fx.WorldEffect;
import net.ctd.ctdmod.client.fx.WorldEffects;
import net.ctd.ctdmod.client.vfx.InkBrush;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.util.Mth;
import net.minecraft.util.RandomSource;
import net.minecraft.world.phys.Vec3;

import java.util.ArrayList;
import java.util.List;

/** The cut of the swords of Wudang: a wide stroke of black ink around who strikes, a white one that follows it, and the drops they throw. */
final class InkShock implements WorldEffect {
    /** Ticks: its whole life, and the time it takes to be drawn. */
    private static final int LENGTH = 15;
    private static final float DRAWN = 3.5f;
    /** How late the white one is, in ticks. */
    private static final float FOLLOWS = 1.2f;
    private static final int PARTS = 28;
    /** Its tail is thin, close to the edge; shares of the size. */
    private static final float TAIL = 0.90f;
    private static final float INNER = 0.56f;
    private static final float WITHIN = 0.74f;
    private static final float WITHIN_INNER = 0.52f;
    private static final float GROWS = 0.10f;
    /** How much its head rises out of its plane, as a share of the size: it is a wave, not a disc. */
    private static final float WAVE = 0.10f;
    private static final int DROPS = 9;
    private static final double FALLS = 0.035;
    /** The tail of a drop, in ticks of its way. */
    private static final double DRAWN_OUT = 2.6;
    private static final float SHAKE = 0.16f;
    private static final float SHAKEN = 4;

    private static final class Drop {
        private Vec3 at;
        private Vec3 speed;
        private final float born;
        private final float radius;
        private final float tone;

        private Drop(Vec3 at, Vec3 speed, float born, float radius, float tone) {
            this.at = at;
            this.speed = speed;
            this.born = born;
            this.radius = radius;
            this.tone = tone;
        }
    }

    private final Vec3 at;
    private final Vec3 way;
    private final Vec3 aside;
    private final Vec3 up;
    private final float size;
    private final float arc;
    private final int seed = RandomSource.create().nextInt(64);
    private final List<Drop> drops = new ArrayList<>();
    private int age;

    /** @param aside to which side its head is drawn, square to the way @param arc in radians */
    InkShock(Vec3 at, Vec3 way, Vec3 aside, float size, float arc) {
        this.at = at;
        this.way = way;
        this.aside = aside;
        this.up = way.cross(aside);
        this.size = size;
        this.arc = arc;
        RandomSource random = RandomSource.create(seed);
        for (int i = 0; i < DROPS; i++) {
            float k = random.nextFloat();
            Vec3 out = way(arc * (k - 0.5f));
            Vec3 along = way(arc * (k - 0.5f) + Mth.HALF_PI);
            drops.add(new Drop(at.add(out.scale(size * 0.92)), out.scale(0.10 + 0.14 * random.nextFloat()).add(along.scale(0.22)).add(0, 0.10 + 0.14 * random.nextFloat(), 0),
                    DRAWN * k, 0.035f + 0.13f * (float) Math.pow(random.nextFloat(), 2.5), i % 3 == 0 ? InkBrush.WHITE : InkBrush.BLACK));
        }
        WorldEffects.sound(at, SoundEvents.PLAYER_SPLASH_HIGH_SPEED, 0.35f, 1.5f);
        WorldEffects.sound(at, SoundEvents.TRIDENT_RIPTIDE_1.value(), 0.35f + 0.08f * size, 1.35f);
    }

    private Vec3 way(float angle) {
        return way.scale(Mth.cos(angle)).add(aside.scale(Mth.sin(angle)));
    }

    @Override
    public void tick() {
        for (Drop drop : drops) {
            if (age >= drop.born) {
                drop.at = drop.at.add(drop.speed);
                drop.speed = drop.speed.scale(0.94).subtract(0, FALLS, 0);
            }
        }
        age++;
    }

    @Override
    public boolean isOver() {
        return age >= LENGTH;
    }

    @Override
    public void render(FxBrush fx, float partialTick) {
        float time = age + partialTick;
        InkBrush ink = new InkBrush(fx);
        sheet(ink, time, 1, INNER, InkBrush.BLACK, seed);
        sheet(ink, time - FOLLOWS, WITHIN, WITHIN_INNER, InkBrush.WHITE, seed + 7);
        float left = 1 - Mth.clamp((time - LENGTH + 4) / 4, 0, 1);
        for (int i = 0; i < drops.size(); i++) {
            Drop drop = drops.get(i);
            if (time > drop.born) {
                ink.drop(drop.at.add(drop.speed.scale(partialTick)), drop.speed.scale(DRAWN_OUT), drop.radius * left, drop.tone, 1, seed + i);
            }
        }
        ink.paint();
    }

    private void sheet(InkBrush ink, float time, float outer, float inner, float tone, int seed) {
        float drawn = Mth.clamp(time / DRAWN, 0, 1);
        if (drawn <= 0) {
            return;
        }
        float gone = Mth.clamp((time - DRAWN) / (LENGTH - DRAWN), 0, 1);
        float grown = size * (1 + GROWS * (1 - (1 - gone) * (1 - gone)));
        Vec3[] in = new Vec3[PARTS + 1];
        Vec3[] out = new Vec3[PARTS + 1];
        for (int i = 0; i <= PARTS; i++) {
            float k = (float) i / PARTS;
            float angle = arc * (k * drawn - 0.5f);
            Vec3 there = way(angle);
            Vec3 rise = up.scale(WAVE * grown * Mth.sin(3 * angle) * k);
            out[i] = at.add(there.scale(grown * outer)).add(rise);
            in[i] = at.add(there.scale(grown * Mth.lerp(k, outer * TAIL, inner))).add(rise.scale(0.4));
        }
        ink.sheet(in, out, tone, gone, 1 - gone * gone * gone, seed);
    }

    @Override
    public float shake(float partialTick) {
        return SHAKE * Math.max(0, 1 - (age + partialTick) / SHAKEN);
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
