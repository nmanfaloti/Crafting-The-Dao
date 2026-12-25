package net.ctd.ctdmod.client.forge.weapon;

import static net.ctd.ctdmod.client.forge.weapon.LightBrush.v;
import static net.ctd.ctdmod.client.forge.weapon.Modele.alea;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.math.Axis;
import java.util.function.Function;
import javax.annotation.Nullable;
import net.ctd.ctdmod.client.forge.weapon.LightBrush.Along;
import net.ctd.ctdmod.client.forge.weapon.LightBrush.Light;
import net.ctd.ctdmod.client.fx.FxBrush;
import net.ctd.ctdmod.client.fx.WorldEffects;
import net.ctd.ctdmod.forge.weapon.Power;
import net.ctd.ctdmod.forge.weapon.PowerPayload;
import net.ctd.ctdmod.forge.weapon.WeaponKind;
import net.ctd.ctdmod.forge.weapon.WeaponPowers;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.LightTexture;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.entity.EntityRenderer;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.phys.Vec3;
import org.joml.Matrix4f;
import org.joml.Vector3f;

/**
 * The powers of the three highest ranks, painted with light. All breathe the same way: the world goes dark and the light
 * gathers, then comes a very short strike, and later the climax, which shakes everything.
 */
abstract class LightArt extends PowerFx {
    /** The lowest of the three ranks. */
    static final int FIRST = 3;
    /** Half width of the neck of a dragon, and length of its body, as sculpted. */
    private static final float NECK = 0.44f;
    private static final float BODY = 14;
    static final float GROUND = 0.04f;
    static final float TICK = 1 / 20f;
    /** Time almost stops when the great blow lands, then catches up. */
    private static final float FREEZE = 0.12f;
    private static final float CAUGHT_UP = 0.45f;

    private final float[] pose = new float[5];
    /** For each rank, before and after the strike: lean, right arm, left arm, legs, wrist, in degrees. */
    private final float[][][] stances;
    /** For each rank, seconds from the strike to the climax. They are those of the hits on the server. */
    private final float climax;
    protected final int rgb;
    private Matrix4f frame = new Matrix4f();

    LightArt(PowerPayload payload, float[][][] stances, float... climaxes) {
        super(payload);
        this.stances = stances;
        this.climax = climaxes[Math.max(0, rank - FIRST)];
        this.rgb = WeaponMeshes.tint(payload.code());
    }

    /** Whether a power is painted with light; the others are drawn as sketches. */
    static boolean paints(int code) {
        return code % 6 >= FIRST || code == HeavenlyArt.METEORS || code == HeavenlyArt.SOULS;
    }

    static LightArt of(PowerPayload payload) {
        if (payload.code() % 6 < FIRST) {
            return new HeavenlyArt(payload);
        }
        return switch (WeaponKind.values()[payload.code() / 6]) {
            case SWORD -> new SwordArt(payload);
            case SPEAR -> new SpearArt(payload);
            case SABRE -> new SabreArt(payload);
            case AXE -> new AxeArt(payload);
            case BOW -> new BowArt(payload);
            case GAUNTLETS -> new GauntletsArt(payload);
            case DAGGER -> new DaggerArt(payload);
            case FAN -> new FanArt(payload);
            case SCYTHE -> new ScytheArt(payload);
        };
    }

    /** Paints it, {@code t} seconds after the strike (before it, {@code t} is negative). */
    abstract void paint(LightBrush b, float t);

    /** A power that harms nobody much: no thunder, hardly any shaking. */
    boolean gentle() {
        return false;
    }

    /** The sounds of its own, {@code t} ticks after the strike. */
    void sing(int t) {
    }

    /** Draws the shapes the caster leaves in places. */
    void doubles(FxBrush fx, float t, float partialTick) {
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
        float[][] stance = stances[Math.max(0, rank - FIRST)];
        float strike = ramp(t, -0.05f, 0.09f);
        for (int i = 0; i < pose.length; i++) {
            pose[i] = Mth.lerp(strike, stance[0][i], stance[1][i]);
        }
        return pose;
    }

    @Override
    public float shake(float partialTick) {
        float t = since(partialTick);
        float end = fade(t, climax, 0.8f);
        return (gentle() ? 0.15f : 1) * Math.max(fade(t, 0, 0.35f) * 0.5f, end * end * 1.2f);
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
        float hold = climax < 1 ? 0 : -7 * ramp(t, climax - 0.45f, 0.4f) * (1 - ramp(t, climax, 0.05f));
        return gather + hold + 14 * fade(t, 0, 0.45f) + 16 * fade(t, climax, 0.5f);
    }

    @Override
    public void tick() {
        age++;
        int t = age - Math.round(strikeSeconds() * 20);
        if (age == 1) {
            sound(SoundEvents.BEACON_POWER_SELECT, 1.2f, rank == 5 ? 0.5f : 0.8f);
            sound(SoundEvents.WARDEN_HEARTBEAT, 2, 0.8f);
        }
        if (t == 0) {
            sound(SoundEvents.TRIDENT_RIPTIDE_3.value(), 2, rank == 4 ? 1.3f : 0.7f);
            sound(SoundEvents.PLAYER_ATTACK_SWEEP, 2, 0.6f);
        }
        sing(t);
        if (t == Math.round(climax * 20) && !gentle()) {
            sound(SoundEvents.GENERIC_EXPLODE.value(), 3, rank == 4 ? 1.4f : 0.6f);
            sound(SoundEvents.LIGHTNING_BOLT_THUNDER, 2, rank == 4 ? 1.8f : 0.8f);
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
        doubles(fx, t, partialTick);
        LightBrush b = new LightBrush(frame);
        b.sigil(t, strikeSeconds(), rank, rgb);
        gather(b, t);
        paint(b, t);
        b.paint();
    }

    /** A giant shape of light, placed in the frame of the caster. */
    void spirit(int model, Matrix4f place, int rgb, float strength) {
        WeaponMeshes.spirit(model, framed(place), rgb, strength);
    }

    /** A weapon lying along {@code way}, flat to the one who looks from behind the caster, its point at {@code tip}. */
    static Matrix4f aimed(Vector3f tip, Vector3f way, float length, float size) {
        Vector3f y = new Vector3f(way).normalize();
        Vector3f z = v(0, 0, -1).fma(y.z, y);
        if (z.lengthSquared() < 1e-3f) {
            z.set(0, 1, 0);
        }
        z.normalize();
        Vector3f x = new Vector3f(y).cross(z);
        Vector3f at = new Vector3f(tip).fma(-length * size, y);
        return new Matrix4f(x.x * size, x.y * size, x.z * size, 0, y.x * size, y.y * size, y.z * size, 0, z.x * size, z.y * size, z.z * size, 0, at.x, at.y, at.z, 1);
    }

    /** Draws the caster, as they stand, at another place; not right in front of the eye. */
    void shape(FxBrush fx, float x, float z, float turn, float partialTick) {
        Minecraft minecraft = Minecraft.getInstance();
        Vec3 at = origin.add(new Vec3(x, 0, z).yRot(-yaw * Mth.DEG_TO_RAD)).subtract(fx.camera());
        if (at.lengthSqr() < 12 || !(minecraft.level.getEntity(caster) instanceof LivingEntity body)) {
            return;
        }
        PoseStack pose = fx.pose();
        MultiBufferSource.BufferSource buffers = minecraft.renderBuffers().bufferSource();
        EntityRenderer<? super LivingEntity> renderer = minecraft.getEntityRenderDispatcher().getRenderer(body);
        pose.pushPose();
        pose.translate(at.x, at.y, at.z);
        pose.mulPose(Axis.YP.rotationDegrees(Mth.rotLerp(partialTick, body.yBodyRotO, body.yBodyRot) - yaw - turn));
        renderer.render(body, yaw + turn, partialTick, pose, buffers, LightTexture.FULL_BRIGHT);
        pose.popPose();
        buffers.endBatch();
    }

    /** The shapes of the caster stay at the places their shadow went through, until the climax. */
    void shadows(FxBrush fx, float t, float partialTick) {
        if (t <= 0 || t >= climax) {
            return;
        }
        float[] s = steps();
        int last = s.length / 2 - 1;
        boolean gone = gone(3);                                                   // the caster has joined the last place
        for (int i = gone ? 0 : 1; i <= (gone ? last - 1 : last) && t > i * stepSeconds(); i++) {
            shape(fx, s[2 * i], s[2 * i + 1], i % 2 == 0 ? 50 : -50, partialTick);
        }
    }

    /** Places the caster goes through: x, z, x, z... */
    float[] steps() {
        return WeaponPowers.of(code).steps();
    }

    static float stepSeconds() {
        return Power.STEP_TICKS * TICK;
    }

    /** Whether the caster has left the place of the strike. */
    boolean gone(double distance) {
        LivingEntity body = Minecraft.getInstance().level.getEntity(caster) instanceof LivingEntity living ? living : null;
        return body != null && body.position().distanceToSqr(origin) > distance * distance;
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
            b.line(Light.PILLAR, v(heart.x, 0, heart.z), v(heart.x, 2 + pillar() * ramp(k, 0.1f, 0.8f), heart.z), rank == 5 ? 1.6f : 0.8f, rgb, 0.55f * k, 1);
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

    /** What a great blow does where it lands: a flare, waves, burning cracks, sparks and dust. */
    static void impact(LightBrush b, Vector3f at, float radius, float u, int rgb, int second, int dust, int seed) {
        if (u < 0) {
            return;
        }
        float blast = burst(u, 0.55f);
        b.ground(Light.GROUND, at.x, GROUND, at.z, radius * 0.75f, second, 0.9f * leave(u, 0.7f, 1.1f) * Math.min(1, u * 14), seed);
        for (int i = 0; i < 9; i++) {
            float w = i * 0.7f + 0.4f * alea(i + seed);
            b.ray(Light.CUT, at.x, GROUND + 0.02f, at.z, w, 0.3f, radius * alea(i + seed + 4, 0.55f, 1) * burst(u, 0.2f), 0.45f, rgb, leave(u, 0.3f, 0.8f), i);
        }
        dust(b, at.x, at.z, radius * 0.75f, 24, u, 1.25f, dust, seed);
        // not right on the caster, it would hide them
        b.facing(Light.STAR, v(at.x, at.y + (at.z < 2 ? 5 : 1), at.z), radius * (0.4f + 0.6f * blast), 0, rgb, fade(u, 0, 0.5f), seed);
        b.ground(Light.SHOCK, at.x, GROUND + 0.05f, at.z, radius * 1.25f * blast, rgb, fade(u, 0, 0.65f), seed);
        b.ground(Light.SHOCK, at.x, GROUND + 0.05f, at.z, radius * 0.75f * burst(u, 0.85f), second, fade(u, 0, 0.95f), seed + 3);
        sparks(b, v(at.x, at.y + 0.8, at.z), 120, 2.2f * radius, u, 1.15f, rgb, seed);
    }

    /** From the frame of the caster to the camera. */
    Matrix4f framed(Matrix4f place) {
        return new Matrix4f(frame).mul(place);
    }

    /** Something sculpted, placed in the frame of the caster. */
    void sculpture(Sculpture model, Matrix4f place, int rgb, int second, float shown, float heat) {
        WeaponMeshes.sculpture(model, framed(place), rgb, second, shown, heat);
    }

    /**
     * A dragon on its way; its head is at {@code head} on the path, and its body follows, at most {@code length} behind.
     *
     * @param width half of its body, in blocks
     */
    void dragon(LightBrush b, Function<Float, Vector3f> path, float head, float length, float width, int rgb, int second, float strength, int seed) {
        float tail = Math.max(0, head - length);
        Vector3f[] way = new Vector3f[97];
        for (int i = 0; i < way.length; i++) {
            way[i] = path.apply(Mth.lerp(i / 96f, head, tail));
        }
        dragon(b, way, null, null, width, rgb, second, head - tail < 0.01f ? 0 : strength, seed);
    }

    /** @param way what it follows, its head first; @param ahead and @param up where the head looks, or null to look along the way */
    void dragon(LightBrush b, Vector3f[] way, @Nullable Vector3f ahead, @Nullable Vector3f up, float width, int rgb, int second, float shown, int seed) {
        dragon(frame, age * TICK, b, way, ahead, up, width, rgb, second, shown, seed);
    }

    /** @param frame of the points, seen from the camera, @param seconds the time its whiskers move with */
    static void dragon(Matrix4f frame, float seconds, LightBrush b, Vector3f[] way, @Nullable Vector3f ahead, @Nullable Vector3f up, float width, int rgb, int second,
                       float shown, int seed) {
        float[] gone = new float[way.length];
        for (int i = 1; i < way.length; i++) {
            gone[i] = gone[i - 1] + way[i].distance(way[i - 1]);
        }
        float thickness = width / NECK;
        float length = Math.min(gone[way.length - 1], 1.25f * BODY * thickness);
        thickness *= Mth.clamp(length / (0.6f * BODY * thickness), 0.05f, 1);     // it grows as it comes out
        Vector3f[] places = new Vector3f[WeaponMeshes.KNOTS];
        for (int i = 0, at = 1; i < places.length; i++) {
            float want = length * i / (places.length - 1);
            while (at < way.length - 1 && gone[at] < want) {
                at++;
            }
            float step = gone[at] - gone[at - 1];
            places[i] = new Vector3f(way[at - 1]).lerp(way[at], step < 1e-4f ? 0 : Mth.clamp((want - gone[at - 1]) / step, 0, 1));
        }
        Vector3f[] backs = new Vector3f[places.length];
        Vector3f back = up == null ? new Vector3f(0, 1, 0) : new Vector3f(up);
        for (int i = 0; i < places.length; i++) {                                 // the back turns as little as it can from one place to the next
            Vector3f along = new Vector3f(places[Math.max(0, i - 1)]).sub(places[Math.min(places.length - 1, i + 1)]);
            along.normalize(along.lengthSquared() < 1e-8f ? 0 : 1);
            back.fma(-back.dot(along), along);
            if (back.lengthSquared() < 1e-3f) {
                back.set(0, 0, 1).fma(-along.z, along);
            }
            backs[i] = new Vector3f(back.normalize());
            back.lerp(new Vector3f(0, 1, 0), 0.12f);
        }
        Vector3f front = ahead != null ? new Vector3f(ahead) : new Vector3f(places[0]).sub(places[1]);
        if (front.lengthSquared() < 1e-8f) {
            front.set(0, 0, 1);
        }
        front.normalize();
        Vector3f top = new Vector3f(backs[0]).fma(-backs[0].dot(front), front).normalize();
        Vector3f side = new Vector3f(top).cross(front);
        float s = thickness;
        WeaponMeshes.sculpture(Sculpture.DRAGON, new Matrix4f(frame).mul(new Matrix4f(side.x * s, side.y * s, side.z * s, 0, top.x * s, top.y * s, top.z * s, 0,
                front.x * s, front.y * s, front.z * s, 0, places[0].x, places[0].y, places[0].z, 1)), rgb, second, shown, 0);
        WeaponMeshes.serpent(frame, places, backs, thickness, rgb, second, shown);
        if (shown < 0.01f) {
            return;
        }
        for (int eye = -1; eye <= 1; eye += 2) {
            Vector3f at = new Vector3f(places[0]).fma(0.42f * s, front).fma(0.32f * s, top).fma(0.32f * eye * s, side);
            b.facing(Light.STAR, at, 0.7f * s, 0, second, 0.8f * shown, seed);
        }
        for (int whisker = -1; whisker <= 1; whisker += 2) {                      // two long whiskers float behind the muzzle
            Vector3f[] p = new Vector3f[14];
            for (int i = 0; i < p.length; i++) {
                float k = i / 13f;
                float wave = Mth.sin(5 * k - 5 * seconds + whisker + seed);
                p[i] = new Vector3f(places[0]).fma((1.25f - 3.2f * k * k) * s, front).fma(whisker * (0.2f + 1.3f * k) * s, side).fma((0.12f + 0.35f * k * wave) * s, top);
            }
            b.ribbon(Light.PILLAR, p, k -> 0.09f * s * (1.1f - k), second, k -> 0.9f * shown * (1 - k), true, seed);
        }
        for (int i = 0; i < 40; i++) {                                            // it leaves embers
            Vector3f at = places[i * 7 % places.length];
            float life = Mth.frac(seconds * 1.3f + alea(i + seed));
            Vector3f p = new Vector3f(at).add(alea(i, -1.2f, 1.2f) * width, (alea(i + 5, -0.8f, 1) + 1.6f * life) * width, alea(i + 9, -1.2f, 1.2f) * width);
            b.line(Light.SPARK, new Vector3f(p).sub(0, 0.3f, 0), p, 0.06f, i % 2 == 0 ? rgb : second, shown * Mth.sin(life * Mth.PI), i);
        }
    }

    /** A lotus lying on the ground, more or less open. */
    static void lotus(LightBrush b, Vector3f at, float radius, float open, int rgb, int second, float strength) {
        if (radius < 0.05f) {
            return;
        }
        for (int ring = 0; ring < 3; ring++) {
            int petals = 10 - 2 * ring;
            float r = radius * (1 - 0.27f * ring);
            float rise = Mth.lerp(open, 1.35f, 0.12f + 0.42f * ring);
            for (int i = 0; i < petals; i++) {
                float w = (i + 0.5f * ring) * Mth.TWO_PI / petals;
                Vector3f way = v(Mth.cos(w) * Mth.cos(rise), Mth.sin(rise), Mth.sin(w) * Mth.cos(rise)).mul(r / 2);
                Vector3f side = v(-Mth.sin(w), 0, Mth.cos(w)).mul(0.36f * r);
                Vector3f middle = new Vector3f(at).fma(1.1f, way);
                float seen = b.away(middle, 2.8f);
                b.quad(Light.PETAL, middle, side, way, ring == 2 ? second : rgb, 0.85f * strength * seen * seen, i);
            }
        }
        b.facing(Light.STAR, new Vector3f(at).add(0, 0.18f * radius, 0), 0.7f * radius, 0, second, 0.8f * strength, 1);
    }

    /** Leaves, petals or embers carried round and up by the wind. */
    static void whirl(LightBrush b, Light light, float x, float z, float radius, float height, int count, float t, float size, int rgb, int second, float strength) {
        for (int i = 0; i < count; i++) {
            float at = (t * alea(i, 0.25f, 0.5f) + alea(i + 60)) % 1;
            float w = i * 2.399f + t * alea(i + 20, 1.2f, 2.6f);
            float r = radius * alea(i + 40, 0.25f, 1) * (0.7f + 0.3f * at);
            Vector3f p = v(x + r * Mth.cos(w), 0.2 + height * at, z + r * Mth.sin(w));
            float s = size * alea(i + 5, 0.6f, 1.3f);
            Vector3f q = new Vector3f(p).add(s * Mth.cos(w + 1.9f + i), s * 0.8f * Mth.sin(t * 3 + i), s * Mth.sin(w + 1.9f + i));
            b.line(light, p, q, 0.42f * s, i % 3 == 0 ? second : rgb, strength * Mth.sin(at * Mth.PI), i);
        }
    }
}
