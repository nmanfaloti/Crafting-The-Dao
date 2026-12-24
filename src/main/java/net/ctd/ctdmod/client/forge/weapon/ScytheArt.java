package net.ctd.ctdmod.client.forge.weapon;

import static net.ctd.ctdmod.client.forge.weapon.LightBrush.v;
import static net.ctd.ctdmod.client.forge.weapon.Modele.alea;

import java.util.List;
import net.ctd.ctdmod.client.forge.weapon.LightBrush.Light;
import net.ctd.ctdmod.forge.weapon.PowerPayload;
import net.minecraft.client.Minecraft;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import org.joml.Matrix4f;
import org.joml.Vector3f;

/** The powers of the three highest scythes. */
final class ScytheArt extends LightArt {
    private static final float TIME_RESUMES = 20 * TICK;
    private static final float THREADS_CUT = 22 * TICK;
    private static final float LAST_HARVEST = 20 * TICK;
    /** Where the souls are bound, ahead of the caster, and how far around; those of the power. */
    private static final float SOULS_AHEAD = 6.5f;
    private static final float SOULS_REACH = 6;
    /** Blocks for one unit of the sculpture, which is a little more than four high. */
    private static final float REAPER_SIZE = 3.2f;

    /** Lean, right arm, left arm, legs, wrist. */
    private static final float[][][] STANCES = {
        // scythe held far behind; then a full turn
        {{18, -50, 70, 34, 0}, {14, 90, -60, 40, 60}},
        // scythe planted, hand open; then pulled back
        {{-4, 80, 90, 8, 0}, {-16, 30, 130, 24, 0}},
        // scythe over the shoulder; then mown low
        {{-14, 160, 110, 24, -20}, {38, 70, 30, 46, 40}}};
    private List<LivingEntity> souls = List.of();

    ScytheArt(PowerPayload payload) {
        super(payload, STANCES, TIME_RESUMES, THREADS_CUT, LAST_HARVEST);
    }

    @Override
    Vector3f heart() {
        return rank == 5 ? v(-0.5, 2.4, 0) : v(-0.4, 1.7, 0.3);
    }

    @Override
    float pillar() {
        return 0;
    }

    @Override
    float[] pose() {
        float[] pose = super.pose();
        if (rank == 5) {                                                          // the reaper and the caster mow together
            float t = seconds(0) - strikeSeconds();
            pose[1] = Mth.lerp(ramp(t, 0.1f, 0.4f), pose[1], 150);
            pose[1] = Mth.lerp(ramp(t, LAST_HARVEST - 0.14f, 0.12f), pose[1], 70);
        }
        return pose;
    }

    @Override
    void sing(int t) {
        if (rank == 3 && t >= 0 && t < 20 && t % 4 == 0) {
            sound(SoundEvents.NOTE_BLOCK_HAT.value(), 3, t % 8 == 0 ? 0.6f : 0.8f);
        }
        if (rank == 4 && (t == 0 || t == 6 || t == 14)) {
            sound(SoundEvents.SOUL_ESCAPE.value(), 4, 0.7f + 0.02f * t);
            sound(SoundEvents.CHAIN_PLACE, 2, 0.6f);
            Vec3 middle = origin.add(new Vec3(0, 0, SOULS_AHEAD).yRot(-yaw * Mth.DEG_TO_RAD));
            souls = Minecraft.getInstance().level.getEntitiesOfClass(LivingEntity.class, new AABB(middle, middle).inflate(SOULS_REACH, 8, SOULS_REACH),
                    body -> body.getId() != caster && body.isAlive() && body.position().subtract(middle).horizontalDistance() < SOULS_REACH);
        }
        if (rank == 5 && t == -14) {
            sound(SoundEvents.WITHER_SPAWN, 1, 0.6f);
        }
    }

    @Override
    void paint(LightBrush b, float t) {
        switch (rank) {
            case 3 -> stoppedTime(b, t);
            case 4 -> threads(b, t);
            default -> harvest(b, t);
        }
    }

    /** Divine: one round of the scythe stops the hour; when it goes on, what it went through falls. */
    private void stoppedTime(LightBrush b, float t) {
        int pale = 0xFFF0C8;
        float born = ramp(t, -0.9f, 0.85f);
        float u = t - TIME_RESUMES;
        float out = leave(u, 0.45f, 0.7f);
        float r = 9 * born;
        b.ground(Light.SHOCK, 0, GROUND + 0.02f, 0, 1.18f * r, rgb, 0.9f * born * out, 1);
        b.ground(Light.SHOCK, 0, GROUND + 0.02f, 0, 0.75f * r, pale, 0.6f * born * out, 2);
        for (int i = 0; i < 60; i++) {                                            // the dial
            boolean hour = i % 5 == 0;
            b.ray(Light.CUT, 0, GROUND + 0.04f, 0, i * 0.10472f, hour ? 0.80f * r : 0.90f * r, 0.98f * r, hour ? 0.34f : 0.14f, hour ? pale : rgb, born * out, i);
        }
        // the hands run, stop dead at the strike, then run back
        float hour = t < 0 ? 5 * t : u < 0 ? 0.05f * Mth.sin(t * 60) * fade(t, 0, 0.3f) : 14 * u;
        b.ray(Light.CUT, 0, GROUND + 0.05f, 0, hour, -1, 0.72f * r, 0.7f, pale, born * out, 3);
        b.ray(Light.CUT, 0, GROUND + 0.05f, 0, hour / 12 + 2.1f, -0.6f, 0.45f * r, 0.9f, rgb, born * out, 4);
        for (int i = 0; i < 3; i++) {                                             // rings of the hours in the air
            float w = 0.4f * i + (u < 0 && t > 0 ? 0 : 0.8f * t);
            float ring = (4 + 2.4f * i) * born;
            b.quad(Light.SHOCK, v(0, 2.4, 0), v(ring * Mth.cos(w), 0.25 * ring, ring * Mth.sin(w)), v(-ring * Mth.sin(w), 0.25 * ring, ring * Mth.cos(w)), i % 2 == 0 ? rgb : pale, 0.55f * born * out, i);
        }
        if (t < 0) {
            return;
        }
        float swept = burst(t, 0.22f);
        for (int i = 0; i < 3; i++) {                                             // the round
            b.sweep(v(0, 1 + 0.25 * i, 0), v(0, 0.02, 1), v(1, 0.04, 0), 5.5f, 8.6f + 0.4f * i, 0, 6.1f * swept, i == 1 ? pale : rgb, 0.10f + 0.90f * leave(t, 0.15f, 0.25f), i);
            if (u > 0) {
                break;
            }
        }
        float hold = leave(u, 0, 0.08f);
        for (int i = 0; i < 60; i++) {                                            // everything hangs, still
            float w = i * 2.399f;
            float at = alea(i, 1.5f, 9);
            Vector3f p = v(at * Mth.cos(w), alea(i + 4, 0.2f, 5), at * Mth.sin(w));
            b.facing(Light.STAR, p, 0.24f, 0.8f, i % 3 == 0 ? pale : rgb, hold * swept, i);
        }
        for (int i = 0; i < 12 && u >= 0; i++) {                                  // the cut arrives, late, everywhere
            float w = i * 0.524f;
            float x = 5.5f * Mth.sin(w);
            float z = 5.5f * Mth.cos(w);
            Vector3f half = v(Mth.cos(w), alea(i, -0.9f, 0.9f), -Mth.sin(w)).normalize(4.6f * burst(u, 0.08f));
            b.line(Light.CUT, v(x, 1.4, z).sub(half), v(x, 1.4, z).add(half), 1.1f * fade(u, 0, 0.55f) + 0.05f, i % 2 == 0 ? pale : rgb, leave(u, 0.06f, 0.5f), i);
        }
        impact(b, v(0, 0.3, 0), 11, u, pale, 0xFF8A2A, 0xC9A06A, 191);
    }

    /** Immortal: a thread goes from soul to soul; what one suffers, all do. */
    private void threads(LightBrush b, float t) {
        int pale = 0xF0EEFF;
        int blue = 0x7C8CFF;
        float u = t - THREADS_CUT;
        float on = ramp(t, 0, 0.25f) * leave(u, 0.02f, 0.25f);
        Vector3f knot = v(0, 5.6 + 0.2 * Mth.sin(t * 3), SOULS_AHEAD);
        b.facing(Light.MOON, new Vector3f(knot).add(0, 0, 0.5f), 2 * ramp(t, -0.8f, 0.8f), 0.3f, pale, ramp(t, -0.8f, 0.6f) * leave(u, 0.15f, 0.4f), 1);
        b.ground(Light.GROUND, 0, GROUND, SOULS_AHEAD, 7, blue, 0.8f * ramp(t, -0.4f, 0.6f) * leave(u, 0.6f, 0.7f), 2);
        b.ground(Light.SHOCK, 0, GROUND + 0.02f, SOULS_AHEAD, 7, rgb, 0.8f * on, 3);
        if (t < 0) {
            return;
        }
        b.line(Light.PILLAR, v(-0.4, 1.7, 0.3), knot, 0.2f, rgb, on, 4);
        Vector3f before = null;
        Vector3f first = null;
        int n = Math.min(12, souls.size());
        for (int i = 0; i < n; i++) {
            LivingEntity body = souls.get(i);
            Vec3 place = body.position().subtract(origin).yRot(yaw * Mth.DEG_TO_RAD);
            Vector3f heart = v(place.x, place.y + 0.6 * body.getBbHeight(), place.z);
            thread(b, heart, knot, t, i, on, pale);
            if (before != null) {
                thread(b, before, heart, t, i + 20, on, rgb);
            } else {
                first = heart;
            }
            before = heart;
            for (int beat = 0; beat < 3; beat++) {                                // the pain runs through the threads
                float late = t - (6 + 8 * beat) * TICK;
                b.facing(Light.STAR, heart, beat == 2 ? 3.4f : 2.2f, i, pale, fade(late, 0, 0.35f), i);
                b.facing(Light.STAR, new Vector3f(knot).lerp(heart, Mth.clamp(late / 0.15f + 1, 0, 1)), 0.9f, 0, pale, late < -0.15f || late > 0 ? 0 : 1, i);
                sparks(b, heart, 14, 7, late, 0.6f, rgb, i * 7 + beat);
            }
            // the soul is drawn out of the body
            float drawn = ramp(t, 0.3f, 0.8f);
            b.line(Light.SMOKE, heart, new Vector3f(heart).add(0, 1.4f + 1.4f * drawn, 0), 0.75f, 0xA8B0FF, 0.8f * drawn * leave(u, 0, 0.3f), i);
            b.facing(Light.STAR, new Vector3f(heart).add(0, 1.2f + 1.3f * drawn, 0), 0.8f, 0, pale, drawn * leave(u, 0, 0.3f), i);
        }
        if (n > 2) {
            thread(b, before, first, t, 50, on, rgb);
        }
        for (int i = 0; i < 24; i++) {                                            // lost souls turn around
            float w = i * 0.785f + t * 1.6f;
            float r = 4.5f + 1.5f * Mth.sin(i * 1.7f);
            float y = 1 + 4.5f * alea(i);
            Vector3f p = v(r * Mth.cos(w), y, SOULS_AHEAD + r * Mth.sin(w));
            b.line(Light.SPARK, v(r * Mth.cos(w - 0.35f), y - 0.3, SOULS_AHEAD + r * Mth.sin(w - 0.35f)), p, 0.16f, i % 2 == 0 ? rgb : blue, 0.8f * on, i);
        }
        if (u >= 0) {                                                             // one stroke cuts them all
            b.sweep(v(0, 3.2, SOULS_AHEAD - 5), v(-1, 0.12, 0.1), v(0, 0.1, 1), 4, 8.5f, -0.2f, -0.2f + 3.6f * burst(u, 0.14f), pale, leave(u, 0.06f, 0.4f), 5);
            b.sweep(v(0, 2.4, SOULS_AHEAD - 5), v(1, 0.2, 0.1), v(0, -0.05, 1), 4, 7.8f, -0.2f, -0.2f + 3.6f * burst(u, 0.18f), rgb, leave(u, 0.06f, 0.45f), 6);
        }
        impact(b, v(0, 0.4, SOULS_AHEAD), 7.5f, u, pale, blue, 0xA0A8DC, 201);
    }

    private static void thread(LightBrush b, Vector3f from, Vector3f to, float t, int seed, float strength, int rgb) {
        Vector3f[] p = new Vector3f[11];
        for (int i = 0; i < p.length; i++) {
            float k = i / 10f;
            float loose = 0.25f * Mth.sin(k * Mth.PI);
            p[i] = new Vector3f(from).lerp(to, k).add(loose * Mth.sin(t * 7 + k * 9 + seed), loose * Mth.cos(t * 6 + k * 8 + seed), 0);
        }
        b.ribbon(Light.PILLAR, p, k -> 0.22f, rgb, k -> strength, true, seed);
    }

    /** From the frame of the Reaper to the one of the caster: they face each other, the enemies between them. */
    private static final Matrix4f FACING = new Matrix4f().translate(0, 0, 13).rotateY(Mth.PI);

    private static Vector3f facing(Vector3f p) {
        return FACING.transformPosition(p);
    }

    /** Primordial: the Reaper stands up behind the enemies, as tall as a house, and mows with the caster. */
    private void harvest(LightBrush b, float t) {
        int pale = 0xE0C8FF;
        float born = ramp(t, -0.95f, 0.85f);
        float u = t - LAST_HARVEST;
        float mow = Mth.clamp((t - LAST_HARVEST + 0.22f) / 0.30f, 0, 1);
        float shown = born * leave(u, 0.55f, 0.6f);
        float lean = ramp(t, LAST_HARVEST - 0.25f, 0.3f);
        // its scythe is held in both hands: the whole of it turns to mow, blade ahead of the stroke
        float turn = Mth.lerp(mow * mow * (3 - 2 * mow), 0.40f + 0.25f * ramp(t, LAST_HARVEST - 0.6f, 0.35f), -1.25f);
        Matrix4f reaper = new Matrix4f(FACING).translate(0, 9.9f - 0.9f * lean + 0.15f * Mth.sin(1.6f * t), -4.5f + 1.6f * lean)
                .rotateX(0.10f + 0.16f * lean).rotateY(turn).scale(REAPER_SIZE);
        sculpture(Sculpture.REAPER, reaper, rgb, pale, shown, 0);
        // at rest its blade hangs down; it turns around the shaft to go ahead of the stroke
        if (shown > 0.5f) {
            WeaponMeshes.drawWeapon(8 * 6 + 5, framed(new Matrix4f(reaper).translate(0.55f, -1.02f, 1.27f).rotateX(1.35f * (1 - ramp(t, LAST_HARVEST - 0.45f, 0.25f)))
                    .mul(new Matrix4f(0, 0, 1, 0, 1, 0, 0, 0, 0, 1, 0, 0, 0, 0, 0, 1)).scale(2.5f)), 1);
        }
        b.facing(Light.ECLIPSE, facing(v(0, 11.5, -8)), 9 * born, 0, rgb, 0.8f * shown, 6);
        for (int side = -1; side <= 1; side += 2) {
            b.facing(Light.STAR, reaper.transformPosition(v(0.14 * side, 0.14, 0.42)), 1.9f, 0, 0xFF6AE0, shown, side + 2);
        }
        for (int i = 0; i < 14; i++) {                                            // the smoke it comes out of
            float w = i * 0.449f + 0.4f * t;
            b.facing(Light.SMOKE, facing(v(4.6 * Mth.cos(w), 0.8, -4.5 + 3 * Mth.sin(w))), 2.2f, i, 0x4A2A80, 0.6f * shown, i);
        }
        for (int i = 0; i < 4 && mow > 0; i++) {                                  // the stroke
            float r = 13.5f + 1.2f * i;
            b.sweep(v(0, 1.3 + 0.35 * i, 0), v(1, 0.1, 0), v(0, 0, 1), r * 0.62f, r, -0.2f, Mth.lerp(mow, -0.2f, 3.4f), i % 2 == 0 ? rgb : pale, leave(u, 0.08f, 0.45f), i);
        }
        if (t < 0) {
            return;
        }
        b.ground(Light.GROUND, 0, GROUND, 7, 12, rgb, 0.8f * ramp(t, 0, 0.6f) * leave(u, 0.7f, 0.8f), 7);
        for (int i = 0; i < 60; i++) {                                            // wheat of souls, waiting, then mown
            float at = alea(i, -1.3f, 1.3f);
            float r = alea(i + 9, 4, 15);
            float grown = ramp(t, 0.012f * i, 0.4f);
            float cut = u - 0.02f + 0.05f * at;
            Vector3f foot = v(r * Mth.sin(at), 0, r * Mth.cos(at));
            float h = 1.7f * grown * alea(i + 5, 0.7f, 1.3f);
            float flown = Math.max(0, cut);
            b.line(Light.PETAL, new Vector3f(foot).add(0, 3.5f * burst(flown, 0.9f), 0), new Vector3f(foot).add(0.2f * Mth.sin(t * 3 + i) - 1.6f * flown, h + 4.5f * burst(flown, 0.9f), 0), 0.2f, i % 3 == 0 ? pale : rgb, grown * leave(cut, 0.3f, 0.8f), i);
        }
        if (u >= 0) {
            for (int i = 0; i < 11; i++) {
                float at = Mth.lerp(i / 10f, 1.3f, -1.3f);
                float late = u - 0.015f * i;
                b.line(Light.PILLAR, v(9 * Mth.sin(at), 0, 9 * Mth.cos(at)), v(9 * Mth.sin(at), 9 * burst(late, 0.25f), 9 * Mth.cos(at)), 1.1f, i % 2 == 0 ? pale : rgb, late < 0 ? 0 : leave(late, 0.02f, 0.7f), i);
            }
        }
        impact(b, v(0, 0.5, 8), 13, u, pale, rgb, 0x8A70B8, 211);
    }
}
