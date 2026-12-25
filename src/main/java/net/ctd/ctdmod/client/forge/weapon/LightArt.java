package net.ctd.ctdmod.client.forge.weapon;

import static net.ctd.ctdmod.client.forge.weapon.LightBrush.v;
import static net.ctd.ctdmod.client.forge.weapon.Modele.alea;

import net.ctd.ctdmod.client.forge.weapon.LightBrush.Light;
import net.ctd.ctdmod.client.fx.FxBrush;
import net.ctd.ctdmod.client.fx.WorldEffects;
import net.ctd.ctdmod.forge.weapon.PowerPayload;
import net.minecraft.client.Minecraft;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.util.Mth;
import net.minecraft.world.phys.Vec3;
import org.joml.Matrix4f;
import org.joml.Vector3f;

/**
 * A power painted with light. All breathe the same way: the world goes dark and the light gathers, then comes a very short
 * strike, and later the climax, which shakes everything.
 */
abstract class LightArt extends PowerFx {
    static final float GROUND = 0.04f;
    static final float TICK = 1 / 20f;
    /** Time almost stops when the great blow lands, then catches up. */
    private static final float FREEZE = 0.12f;
    private static final float CAUGHT_UP = 0.45f;

    private final float[] pose = new float[5];
    /** Before and after the strike: lean, right arm, left arm, legs, wrist, in degrees. */
    private final float[][] stances;
    /** Seconds from the strike to the climax. It is that of the last hits on the server. */
    private final float climax;
    protected final int rgb;
    private Matrix4f frame = new Matrix4f();

    LightArt(PowerPayload payload, float[][] stances, float climax) {
        super(payload);
        this.stances = stances;
        this.climax = climax;
        this.rgb = WeaponLook.of(payload.code()).tint();
    }

    /** Paints it, {@code t} seconds after the strike (before it, {@code t} is negative). */
    abstract void paint(LightBrush b, float t);

    /** The sounds of its own, {@code t} ticks after the strike. */
    void sing(int t) {
    }

    /** Where the light gathers. */
    Vector3f heart() {
        return v(-0.35, 2.6, 0.2);
    }

    /** How tall the shaft of light over the heart becomes. */
    float pillar() {
        return 0;
    }

    float climax() {
        return climax;
    }

    /** Seconds since the strike; negative before. */
    private float since(float partialTick) {
        float t = seconds(partialTick) - strikeSeconds();
        float late = t - climax;
        return late <= 0 || late >= CAUGHT_UP ? t : climax + (late < FREEZE ? 0.2f * late : Mth.map(late, FREEZE, CAUGHT_UP, 0.2f * FREEZE, CAUGHT_UP));
    }

    void sound(SoundEvent sound, float volume, float pitch) {
        WorldEffects.sound(origin, sound, volume, pitch);
    }

    @Override
    float[] pose() {
        float t = since(Minecraft.getInstance().getTimer().getGameTimeDeltaPartialTick(false));
        float strike = ramp(t, -0.05f, 0.09f);
        for (int i = 0; i < pose.length; i++) {
            pose[i] = Mth.lerp(strike, stances[0][i], stances[1][i]);
        }
        return pose;
    }

    @Override
    public float shake(float partialTick) {
        float t = since(partialTick);
        float end = fade(t, climax, 0.8f);
        return Math.max(fade(t, 0, 0.35f) * 0.5f, end * end * 1.2f);
    }

    @Override
    public float flash(float partialTick) {
        float t = since(partialTick);
        return Math.max(fade(t, climax, 0.12f) * 0.06f, fade(t, 0, 0.06f) * 0.04f);
    }

    @Override
    public float gloom(float partialTick) {
        return 0.9f * dark(since(partialTick));
    }

    /** How dark the world is, 0 to 1. */
    float dark(float t) {
        return ramp(t, -strikeSeconds(), 0.55f) * (1 - ramp(t, climax + 0.35f, 0.8f));
    }

    @Override
    float zoom(float partialTick) {
        float t = since(partialTick);
        float gather = -9 * ramp(t, -strikeSeconds(), strikeSeconds()) * (1 - ramp(t, -0.02f, 0.06f));
        float hold = -7 * ramp(t, climax - 0.45f, 0.4f) * (1 - ramp(t, climax, 0.05f));
        return gather + hold + 14 * fade(t, 0, 0.45f) + 16 * fade(t, climax, 0.5f);
    }

    @Override
    public void tick() {
        age++;
        int t = age - Math.round(strikeSeconds() * 20);
        if (age == 1) {
            sound(SoundEvents.BEACON_POWER_SELECT, 1.2f, 0.5f);
            sound(SoundEvents.WARDEN_HEARTBEAT, 2, 0.8f);
        }
        if (t == 0) {
            sound(SoundEvents.TRIDENT_RIPTIDE_3.value(), 2, 0.7f);
            sound(SoundEvents.PLAYER_ATTACK_SWEEP, 2, 0.6f);
        }
        sing(t);
        if (t == Math.round(climax * 20)) {
            sound(SoundEvents.GENERIC_EXPLODE.value(), 3, 0.6f);
            sound(SoundEvents.LIGHTNING_BOLT_THUNDER, 2, 0.8f);
            sound(SoundEvents.MACE_SMASH_GROUND_HEAVY, 2, 0.7f);
        }
    }

    @Override
    public void render(FxBrush fx, float partialTick) {
        if (isOver()) {
            return;
        }
        follow(partialTick);
        Vec3 eye = fx.camera();
        frame = new Matrix4f().translate((float) (origin.x - eye.x), (float) (origin.y - eye.y), (float) (origin.z - eye.z))
                .rotateY(-yaw * Mth.DEG_TO_RAD);
        float t = since(partialTick);
        LightBrush night = new LightBrush(frame);
        night.night(rgb, 0.72f * dark(t));
        night.paint();
        LightBrush b = new LightBrush(frame);
        b.sigil(t, strikeSeconds(), rank, rgb);
        gather(b, t);
        paint(b, t);
        b.paint();
    }

    /** Before the strike: light is drawn in from everywhere to the heart, and the ground answers. */
    private void gather(LightBrush b, float t) {
        float k = 1 + t / strikeSeconds();
        if (k > 1.02f) {
            return;
        }
        Vector3f heart = heart();
        for (int i = 0; i < 70; i++) {
            float life = k * 2.2f + alea(i) - 0.6f * alea(i + 90);
            float at = life - (float) Math.floor(life);
            if (life < alea(i + 40) || k < 0.05f) {
                continue;
            }
            float r = (1 - at) * (1 - at) * alea(i + 7, 3, 6.5f);
            float w = i * 2.4f + at * 2.2f;
            Vector3f p = v(heart.x + r * Mth.cos(w), Mth.lerp(at, alea(i + 3, 0.1f, 4), heart.y), heart.z + r * Mth.sin(w));
            Vector3f q = v(heart.x + (r + 0.5f) * Mth.cos(w - 0.22f), p.y - 0.12f, heart.z + (r + 0.5f) * Mth.sin(w - 0.22f));
            b.line(Light.SPARK, q, p, 0.05f, rgb, Mth.sin(at * Mth.PI), i);
        }
        b.ground(Light.GROUND, 0, GROUND, 0, 1.5f + 3 * k, rgb, 0.75f * k, 5);
        for (int i = 0; i < 2; i++) {
            float ring = (k * 2 + i * 0.5f) % 1;
            b.ground(Light.SHOCK, 0, GROUND, 0, 5 * (1 - ring) + 0.4f, rgb, 0.5f * ring * k, 9 + i);
        }
        b.facing(Light.STAR, heart, 0.5f + 2.2f * k * k, 0, rgb, k * k, 3);
        if (pillar() > 0) {
            b.line(Light.PILLAR, v(heart.x, 0, heart.z), v(heart.x, 2 + pillar() * ramp(k, 0.1f, 0.8f), heart.z), 1.6f, rgb, 0.55f * k, 1);
        }
    }

    /** 0 before a moment, 1 after it, in the given time. */
    static float ramp(float t, float from, float length) {
        float k = Mth.clamp((t - from) / length, 0, 1);
        return k * k * (3 - 2 * k);
    }

    /** Fast at first, then slower and slower. */
    static float burst(float t, float length) {
        float k = 1 - Mth.clamp(t / length, 0, 1);
        return 1 - k * k * k;
    }

    /** 1 at a moment, then fading away; 0 before. */
    static float fade(float t, float from, float length) {
        return t < from ? 0 : Mth.clamp(1 - (t - from) / length, 0, 1);
    }

    /** 1 until a moment, then fading away. */
    static float leave(float t, float from, float length) {
        return Mth.clamp(1 - (t - from) / length, 0, 1);
    }

    /** Sparks thrown out of a point; they fall and die. */
    static void sparks(LightBrush b, Vector3f from, int count, float speed, float t, float life, int rgb, int seed) {
        if (t < 0 || t > life) {
            return;
        }
        for (int i = 0; i < count; i++) {
            float last = life * alea(i + seed, 0.45f, 1);
            if (t > last) {
                continue;
            }
            float w = i * 2.399f;
            float up = alea(i + seed + 11, -0.25f, 1);
            float flat = Mth.sqrt(1 - up * up);
            float v0 = speed * alea(i + seed + 23, 0.35f, 1);
            float gone = v0 * burst(t, life * 1.3f) * life * 0.45f;
            float before = v0 * burst(Math.max(0, t - 0.045f), life * 1.3f) * life * 0.45f;
            Vector3f dir = v(flat * Mth.cos(w), up, flat * Mth.sin(w));
            Vector3f head = new Vector3f(from).fma(gone, dir).sub(0, 2.6f * t * t, 0);
            Vector3f tail = new Vector3f(from).fma(before, dir).sub(0, 2.6f * t * t - 0.05f, 0);
            b.line(Light.SPARK, tail, head, 0.055f, rgb, 1.2f * (1 - t / last), i);
        }
    }

    /** Dust pushed away along the ground. */
    static void dust(LightBrush b, float x, float z, float radius, int count, float t, float life, int rgb, int seed) {
        float k = t / life;
        if (k < 0 || k >= 1) {
            return;
        }
        for (int i = 0; i < count; i++) {
            float w = Mth.TWO_PI * (i + alea(i + seed)) / count;
            float r = radius * (0.25f + 0.75f * burst(t, life)) * alea(i + seed + 5, 0.7f, 1);
            float size = radius * alea(i + seed + 9, 0.16f, 0.30f) * (0.6f + k);
            b.facing(Light.SMOKE, v(x + r * Mth.cos(w), 0.45f * size + k * 0.9f, z + r * Mth.sin(w)), size, 0, rgb, 0.55f * (1 - k) * Math.min(1, k * 9), i + seed);
        }
    }
}
