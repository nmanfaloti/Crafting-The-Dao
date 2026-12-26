package net.ctd.ctdmod.client.forge.weapon;

import java.util.HashMap;
import java.util.Map;

import org.joml.Matrix4f;
import org.joml.Vector3f;

import net.ctd.ctdmod.client.fx.FxBrush;
import net.ctd.ctdmod.client.fx.WorldEffect;
import net.ctd.ctdmod.client.fx.WorldEffects;
import net.minecraft.client.Minecraft;
import net.minecraft.core.BlockPos;
import net.minecraft.core.particles.BlockParticleOption;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.Vec3;

/**
 * The last harvest: a crescent moon rises over the field, the ground runs towards one place, and a giant scythe of light waits behind who
 * calls it, above their own. Then it goes over the field, once.
 */
final class HarvestMoon implements WorldEffect {
    private static final Map<Integer, HarvestMoon> RISEN = new HashMap<>();
    private static final int GOLD = 0xFFD890;
    /** Ticks: the scythe grows, then goes back behind them; the reap; what is left of it; and the longest the moon waits. */
    private static final float GROWS = 6;
    private static final float LEANS = 7;
    private static final float LEANT = 15;
    private static final float REAP = 5;
    private static final float LEFT = 15;
    private static final int WAITS = 100;
    /** Where the scythe starts, to the right, in degrees, and how high it is above the ground. */
    private static final float BEHIND = 145;
    private static final float RAISED = 82;
    private static final float READY = 24;
    private static final float LOW = 3;
    /** Where the shaft is, to the right, when the blade passes right ahead: it is far beside it. In degrees. */
    private static final float ASTRIDE = 38;
    /** How much higher it is then, and how much its point goes down, in degrees: flat, it would not be seen from its own height. */
    private static final float HILL = 22;
    private static final float DIP = 26;
    private static final float HANDS = 1.15f;
    private static final int STEPS = 34;
    /** Of the moon: how far, how high, how great, in blocks. */
    private static final float MOON_AWAY = 34;
    private static final float MOON_HIGH = 17;
    private static final float MOON_SIZE = 13;
    private static final int THREADS = 30;
    private static final int THREAD = 9;
    private static final float GLOOM = 0.7f;
    private static final int BLADES = 7;

    private final LivingEntity body;
    private final Vec3 at;
    private final float size;
    private final Vector3f heading;
    private final Vector3f right;
    private int age;
    /** When it reaps, in ticks; negative until then. */
    private int reaps = -1;

    private HarvestMoon(LivingEntity body, Vec3 at, float size) {
        this.body = body;
        this.at = at;
        this.size = size;
        float yaw = body.getYRot() * Mth.DEG_TO_RAD;
        heading = new Vector3f(-Mth.sin(yaw), 0, Mth.cos(yaw));
        right = new Vector3f(heading).cross(0, 1, 0);
    }

    /** @param at the middle of the field, on the ground, and {@code size} how far the scythe goes, in blocks */
    static HarvestMoon rise(LivingEntity body, Vec3 at, float size) {
        HarvestMoon moon = new HarvestMoon(body, at, size);
        RISEN.values().removeIf(HarvestMoon::isOver);
        RISEN.put(body.getId(), moon);
        WorldEffects.add(moon);
        WorldEffects.sound(at, SoundEvents.BEACON_ACTIVATE, 1, 0.6f);
        WorldEffects.sound(at, SoundEvents.AMETHYST_BLOCK_RESONATE, 1, 0.5f);
        return moon;
    }

    static void reap(LivingEntity body, Vec3 at, float size) {
        HarvestMoon moon = RISEN.remove(body.getId());
        if (moon == null || moon.isOver()) {
            moon = rise(body, at, size);
            RISEN.remove(body.getId());
        }
        moon.reaps = moon.age;
        WorldEffects.sound(at, SoundEvents.TRIDENT_RIPTIDE_3.value(), 1, 0.7f);
        WorldEffects.sound(at, SoundEvents.PLAYER_ATTACK_SWEEP, 1, 0.4f);
    }

    @Override
    public void tick() {
        age++;
        if (reaps < 0) {
            gather();
        } else if (age - reaps <= REAP) {
            mow();
        }
        if (reaps >= 0 && age - reaps == 2) {
            Vec3 from = body.position().add(0, HANDS, 0);
            WorldEffects.add(new CrescentShock(from, heading, new Vector3f(right).negate(), size * 1.15f, 210 * Mth.DEG_TO_RAD, GOLD));
        }
    }

    /** Grass and dust run to the middle. */
    private void gather() {
        BlockState ground = ground(at);
        for (int i = 0; i < BLADES && !ground.isAir(); i++) {
            float angle = body.getRandom().nextFloat() * Mth.TWO_PI;
            float far = size * 0.85f * Mth.sqrt(body.getRandom().nextFloat());
            body.level().addParticle(new BlockParticleOption(ParticleTypes.BLOCK, ground), at.x + Mth.cos(angle) * far, at.y + 0.15, at.z + Mth.sin(angle) * far,
                    -Mth.cos(angle) * 0.5, 0.12, -Mth.sin(angle) * 0.5);
        }
    }

    /** The field is cut where the blade passes. */
    private void mow() {
        for (int i = 0; i < 26; i++) {
            float bearing = bearing(age - reaps - body.getRandom().nextFloat());
            Vector3f way = towards(bearing);
            Vec3 place = body.position().add(new Vec3(way).scale(size * (0.45 + 0.6 * body.getRandom().nextFloat())));
            BlockState ground = ground(place);
            if (!ground.isAir()) {
                body.level().addParticle(new BlockParticleOption(ParticleTypes.BLOCK, ground), place.x, at.y + 0.2, place.z, 0.15 * way.x, 0.45, 0.15 * way.z);
            }
        }
    }

    private BlockState ground(Vec3 place) {
        return body.level().getBlockState(BlockPos.containing(place.x, at.y - 0.5, place.z));
    }

    @Override
    public boolean isOver() {
        return body.isRemoved() || (reaps < 0 ? age > WAITS : age - reaps > REAP + LEFT);
    }

    /** Where the shaft is this long after the reap began, in degrees to the right. */
    private static float bearing(float since) {
        return Mth.lerp((float) Mth.smoothstep(Mth.clamp(since / REAP, 0, 1)), BEHIND, -BEHIND);
    }

    private Vector3f towards(float bearing) {
        float a = bearing * Mth.DEG_TO_RAD;
        return new Vector3f(heading).mul(Mth.cos(a)).fma(Mth.sin(a), right);
    }

    /** Where the point goes when the shaft is there: to the left. */
    private Vector3f ahead(float bearing) {
        float dip = DIP * hill(bearing) * Mth.DEG_TO_RAD;
        return towards(bearing - 90).mul(Mth.cos(dip)).add(0, -Mth.sin(dip), 0);
    }

    /** 1 when the blade is right ahead, 0 at the sides and behind. */
    private static float hill(float bearing) {
        return Math.max(0, Mth.cos((bearing - ASTRIDE) * Mth.DEG_TO_RAD));
    }

    /** During the reap. */
    private static float height(float bearing) {
        return LOW + HILL * hill(bearing);
    }

    private Vector3f shaft(float bearing, float raised) {
        float up = raised * Mth.DEG_TO_RAD;
        return towards(bearing).mul(Mth.cos(up)).add(0, Mth.sin(up), 0);
    }

    @Override
    public void render(FxBrush fx, float partialTick) {
        float time = age + partialTick;
        float since = reaps < 0 ? 0 : time - reaps;
        float left = 1 - Mth.clamp((since - REAP) / LEFT, 0, 1);
        LightBrush light = new LightBrush(new Matrix4f());
        moon(light, time, left);
        if (reaps < 0 || since < REAP) {
            field(light, fx.local(at), time, 1 - since / REAP);
        }
        Vector3f foot = fx.local(body.getPosition(partialTick)).add(0, HANDS, 0);
        float grown = LightArt.ramp(time, 0, GROWS);
        float raised = Mth.lerp((float) Mth.smoothstep(Mth.clamp((time - LEANS) / (LEANT - LEANS), 0, 1)), RAISED, READY);
        if (reaps >= 0) {
            raised = Mth.lerp(Mth.clamp(since / (REAP * 0.4f), 0, 1), raised, height(bearing(since)));
            trail(light, foot, since, left);
        }
        float bearing = bearing(since);
        SpectralScythe.draw(light, foot, shaft(bearing, raised), ahead(bearing), size * (0.4f + 0.6f * grown), GOLD, grown * left * left);
        light.paint();
    }

    private void moon(LightBrush light, float time, float left) {
        float up = LightArt.ramp(time, 0, 16);
        Vector3f place = body.position().subtract(Minecraft.getInstance().gameRenderer.getMainCamera().getPosition()).toVector3f()
                .fma(MOON_AWAY, heading).add(0, MOON_HIGH * (0.35f + 0.65f * up), 0);
        light.facing(LightBrush.Light.MOON, place, MOON_SIZE, 0.5f, GOLD, up * left, 2);
    }

    /** Threads of light that wind towards the middle of the field, as grass that bends. */
    private void field(LightBrush light, Vector3f middle, float time, float shown) {
        float open = LightArt.ramp(time, 0, 5) * shown;
        for (int i = 0; i < THREADS; i++) {
            float gone = Mth.frac(time * 0.045f + i * 0.618f);
            float angle = i * 2.39996f;
            Vector3f[] thread = new Vector3f[THREAD];
            for (int n = 0; n < THREAD; n++) {
                float k = Math.min(1, gone + 0.22f * n / (THREAD - 1));
                float far = size * 0.9f * (1 - k) * (1 - 0.2f * k) + 0.4f;
                thread[n] = new Vector3f(middle).add(far * Mth.cos(angle + 1.5f * k), 0.07f + 0.25f * k * k, far * Mth.sin(angle + 1.5f * k));
            }
            float strength = open * Mth.sin(Mth.PI * Math.min(1, gone * 1.15f));
            light.ribbon(LightBrush.Light.CUT, thread, k -> 0.09f * (0.3f + 0.7f * k), GOLD, k -> strength, true, i);
        }
    }

    /** All that it has gone through, then threads of it. */
    private void trail(LightBrush light, Vector3f foot, float since, float left) {
        float head = Math.min(since, REAP);
        Vector3f[] outer = new Vector3f[STEPS + 1];
        Vector3f[] inner = new Vector3f[STEPS + 1];
        for (int i = 0; i <= STEPS; i++) {
            float bearing = bearing(head * i / STEPS);
            Vector3f out = shaft(bearing, height(bearing));
            Vector3f way = ahead(bearing);
            outer[i] = SpectralScythe.at(SpectralScythe.POINT, foot, out, way, size);
            inner[i] = SpectralScythe.at(SpectralScythe.INNER, foot, out, way, size);
        }
        light.trail(LightBrush.Light.VEIL, inner, outer, GOLD, left * left, 0);
        light.trail(LightBrush.Light.SLASH, inner, outer, GOLD, left, 1);
        Threads.draw(light, inner, outer, GOLD, left);
    }

    @Override
    public Vec3 center() {
        return at;
    }

    @Override
    public double reach() {
        return 64;
    }

    @Override
    public float shake(float partialTick) {
        float since = reaps < 0 ? -1 : age + partialTick - reaps;
        return since < 0 ? 0.05f * Math.min(1, age / 20f) : 0.8f * Math.max(0, 1 - since / 9);
    }

    @Override
    public float flash(float partialTick) {
        float since = reaps < 0 ? -1 : age + partialTick - reaps;
        return since < 1 ? 0 : 0.4f * Math.max(0, 1 - (since - 1) / 5);
    }

    @Override
    public float gloom(float partialTick) {
        float since = reaps < 0 ? 0 : age + partialTick - reaps;
        return GLOOM * Math.min(1, (age + partialTick) / 10) * Math.max(0, 1 - since / (REAP + LEFT));
    }
}
