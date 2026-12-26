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
 * The last harvest: a crescent moon rises over the field, the ground runs towards one place, and a giant scythe of light stands beyond it,
 * its blade over them all. Then it is swung over the field, once.
 */
final class HarvestMoon implements WorldEffect {
    private static final Map<Integer, HarvestMoon> RISEN = new HashMap<>();
    private static final int GOLD = 0xFFD890;
    /** The scythe itself, whiter. */
    private static final int PALE = 0xFFEFC8;
    /** Ticks: the scythe grows, is held, then goes back; the reap; what is left of it; and the longest the moon waits. */
    private static final float GROWS = 6;
    private static final float LEANS = 25;
    private static final float LEANT = 34;
    private static final float REAP = 6;
    private static final float LEFT = 12;
    private static final int WAITS = 100;
    /** Before the reap: beyond the field, its blade hanging over it. Of the foot of the shaft, in blocks from who calls it. */
    private static final Vector3f STANDS = new Vector3f(1.5f, -0.8f, 10);
    private static final float STANDING = 0.85f;
    /** Where the shaft goes then: to the right, and up, in degrees. */
    private static final float TURNED = -40;
    private static final float RAISED = 82;
    /** During the reap it hangs from above the field, so that its flat side is seen; it is carried from here to there. */
    private static final Vector3f HELD = new Vector3f(3.5f, 8.7f, 2.5f);
    private static final Vector3f CARRIED = new Vector3f(-2.5f, 8.7f, 2.5f);
    /** From the right to the left: the blade itself is well to the left of the shaft. */
    private static final float FROM = 115;
    private static final float TO = -42;
    private static final float READY = -30;
    private static final float LOW = -64;
    /** How much its point goes down, and how much of the turn its trail covers, in degrees. */
    private static final float DIP = 10;
    private static final float TRAIL = 85;
    private static final int STEPS = 48;
    /** Of the moon: how far, how high, how great, in blocks. */
    private static final float MOON_AWAY = 34;
    private static final float MOON_HIGH = 13;
    private static final float MOON_SIZE = 9;
    /** To the right of the field, in degrees: the scythe stands beside it. */
    private static final float MOON_ASIDE = 27;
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
        return Mth.lerp((float) Mth.smoothstep(Mth.clamp(since / REAP, 0, 1)), FROM, TO);
    }

    private static Vector3f hands(float since) {
        return new Vector3f(HELD).lerp(CARRIED, (float) Mth.smoothstep(Mth.clamp(since / REAP, 0, 1)));
    }

    /** How high the shaft goes then, in degrees: it falls first. */
    private static float height(float since) {
        return Mth.lerp((float) Mth.smoothstep(Mth.clamp(since / (REAP * 0.45f), 0, 1)), READY, LOW);
    }

    private Vector3f towards(float bearing) {
        float a = bearing * Mth.DEG_TO_RAD;
        return new Vector3f(heading).mul(Mth.cos(a)).fma(Mth.sin(a), right);
    }

    /** Where the point goes when the shaft is there: to the left. */
    private Vector3f ahead(float bearing) {
        float dip = DIP * Mth.DEG_TO_RAD;
        return towards(bearing - 90).mul(Mth.cos(dip)).add(0, -Mth.sin(dip), 0);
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
        Vector3f feet = fx.local(body.getPosition(partialTick));
        float grown = LightArt.ramp(time, 0, GROWS);
        if (reaps >= 0) {
            trail(light, feet, since, left);
        }
        // from where it stands to where it is swung
        float back = reaps >= 0 ? 1 : (float) Mth.smoothstep(Mth.clamp((time - LEANS) / (LEANT - LEANS), 0, 1));
        float bearing = reaps >= 0 ? bearing(since) : Mth.lerp(back, TURNED, FROM);
        float raised = reaps >= 0 ? height(since) : Mth.lerp(back, RAISED, READY);
        float great = size * (0.5f + 0.5f * grown) * Mth.lerp(back, STANDING, 1);
        SpectralScythe.draw(light, place(feet, reaps >= 0 ? hands(since) : new Vector3f(STANDS).lerp(HELD, back)), shaft(bearing, raised), ahead(bearing), great, PALE, grown * left * left);
        light.paint();
    }

    /** @param from to the right, up and ahead */
    private Vector3f place(Vector3f feet, Vector3f from) {
        return new Vector3f(feet).fma(from.x, right).add(0, from.y, 0).fma(from.z, heading);
    }

    private void moon(LightBrush light, float time, float left) {
        float up = LightArt.ramp(time, 0, 16);
        Vector3f place = body.position().subtract(Minecraft.getInstance().gameRenderer.getMainCamera().getPosition()).toVector3f()
                .fma(MOON_AWAY, towards(MOON_ASIDE)).add(0, MOON_HIGH * (0.35f + 0.65f * up), 0);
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

    /** What it has just gone through, then threads of it. */
    private void trail(LightBrush light, Vector3f feet, float since, float left) {
        float head = Math.min(since, REAP);
        float tail = head;
        while (tail > 0 && bearing(tail) - bearing(head) < TRAIL) {
            tail -= 0.05f;
        }
        tail = Math.max(0, tail);
        Vector3f[] outer = new Vector3f[STEPS + 1];
        Vector3f[] inner = new Vector3f[STEPS + 1];
        for (int i = 0; i <= STEPS; i++) {
            float when = Mth.lerp((float) i / STEPS, tail, head);
            float bearing = bearing(when);
            Vector3f out = shaft(bearing, height(when));
            Vector3f way = ahead(bearing);
            Vector3f foot = place(feet, hands(when));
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
