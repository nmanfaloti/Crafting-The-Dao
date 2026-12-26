package net.ctd.ctdmod.client.forge.weapon;

import static net.ctd.ctdmod.client.forge.weapon.LightBrush.v;

import java.util.HashMap;
import java.util.Map;

import org.joml.Matrix4f;
import org.joml.Vector3f;

import net.ctd.ctdmod.client.fx.FxBrush;
import net.ctd.ctdmod.client.fx.WorldEffect;
import net.ctd.ctdmod.client.fx.WorldEffects;
import net.ctd.ctdmod.network.InnerCorePayload;
import net.minecraft.client.Minecraft;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.util.Mth;
import net.minecraft.util.RandomSource;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.phys.Vec3;

/** A core of Qi in a body: thin veins climb from where the palm struck to the heart, that beats faster and faster until it bursts out of the back. */
public final class InnerCoreLight implements WorldEffect {
    private static final int WHITE = 0xDFFFF6;
    private static final int JADE = 0x46F0BE;
    /** Shares of the time the core has: when the veins are at the heart, and when it beats. */
    private static final float CLIMB = 0.7f;
    private static final float[] BEATS = {0.15f, 0.42f, 0.62f, 0.78f, 0.9f};
    /** Ticks a beat lasts. */
    private static final float BEAT = 4;
    private static final int VEINS = 7;
    private static final int KNOTS = 9;
    private static final float VEIN = 0.034f;
    /** How far around the body those that lose themselves go, in radians. */
    private static final float AROUND = 1.9f;
    private static final float RING = 0.045f;
    /** Heights, as shares of that of the body. */
    private static final float BELLY = 0.55f;
    private static final float HEART = 0.7f;
    /** How much nearer to the eyes all is drawn, in blocks: the arms before the chest do not hide it, a wall does. */
    private static final float THROUGH = 0.45f;
    private static final float NEAREST = 0.5f;
    private static final float TOUCH_WAVE = 0.7f;
    private static final float BURST_WAVE = 1.25f;
    /** Light on the screen of who has it in them, at each beat. */
    private static final float FELT = 0.14f;

    private static final Map<Long, InnerCoreLight> CORES = new HashMap<>();

    private final LivingEntity body;
    private final Vector3f way;
    private final int fuse;
    private int age;
    private boolean over;

    private InnerCoreLight(LivingEntity body, Vec3 way, int fuse) {
        this.body = body;
        this.way = way.toVector3f();
        this.fuse = fuse;
    }

    /** What the server tells of a core. */
    public static void show(InnerCorePayload told) {
        Minecraft minecraft = Minecraft.getInstance();
        CORES.values().removeIf(core -> core.over || core.body.level() != minecraft.level);
        long key = (long) told.target() << Integer.SIZE | told.caster() & 0xFFFFFFFFL;
        InnerCoreLight before = CORES.remove(key);
        if (before != null) {
            before.over = true;
        }
        if (minecraft.level == null || told.fuse() == InnerCorePayload.GONE) {
            return;
        }
        Vector3f way = told.way().toVector3f();
        if (told.fuse() == InnerCorePayload.BURST) {
            WorldEffects.add(new PalmWave(told.heart().add(told.way().scale(0.2)), way, BURST_WAVE, WHITE));
            WorldEffects.sound(told.heart(), SoundEvents.WIND_CHARGE_BURST.value(), 0.7f, 0.8f);
            WorldEffects.sound(told.heart(), SoundEvents.GENERIC_EXPLODE.value(), 0.55f, 1.6f);
        } else if (minecraft.level.getEntity(told.target()) instanceof LivingEntity body) {
            InnerCoreLight core = new InnerCoreLight(body, told.way(), told.fuse());
            CORES.put(key, core);
            WorldEffects.add(core);
            WorldEffects.sound(told.heart(), SoundEvents.WIND_CHARGE_BURST.value(), 0.5f, 1.1f);
            WorldEffects.add(new PalmWave(body.position().add(0, body.getBbHeight() * BELLY, 0).subtract(told.way().scale(body.getBbWidth() / 2)), way, TOUCH_WAVE, WHITE));
        }
    }

    @Override
    public void tick() {
        age++;
        for (int i = 0; i < BEATS.length; i++) {
            if (age == Math.round(BEATS[i] * fuse)) {
                WorldEffects.sound(center(), SoundEvents.WARDEN_HEARTBEAT, 1, 1 + 0.12f * i);
            }
        }
    }

    /** The server ends it; it may not be told, if they are far. */
    @Override
    public boolean isOver() {
        return over || body.isRemoved() || age > fuse + BEAT;
    }

    /** How strong the last beat still is, 0 to 1. */
    private float beat(float now) {
        float strongest = 0;
        for (float beat : BEATS) {
            float since = now - beat * fuse;
            strongest = since < 0 ? strongest : Math.max(strongest, 1 - since / BEAT);
        }
        return strongest;
    }

    private boolean isOwnBody() {
        Minecraft minecraft = Minecraft.getInstance();
        return body == minecraft.getCameraEntity() && minecraft.options.getCameraType().isFirstPerson();
    }

    @Override
    public void render(FxBrush fx, float partialTick) {
        if (isOwnBody() || body.isInvisible()) {
            return;
        }
        float now = age + partialTick;
        Vector3f place = fx.local(body.getPosition(partialTick));
        float tall = body.getBbHeight();
        float far = Math.max(0.01f, new Vector3f(place).add(0, tall * HEART, 0).length());
        Matrix4f frame = new Matrix4f().scale(Math.max(NEAREST, 1 - THROUGH / far)).translate(place)
                .rotateY(-body.getPreciseBodyRotation(partialTick) * Mth.DEG_TO_RAD);
        LightBrush light = new LightBrush(frame);
        // the palm, in the frame of the body
        Vector3f came = new Vector3f(way).negate().rotateY(body.getPreciseBodyRotation(partialTick) * Mth.DEG_TO_RAD);
        float half = body.getBbWidth() / 2;
        float climbed = Mth.clamp(now / (CLIMB * fuse), 0, 1);
        veins(light, came, half, tall, climbed);
        heart(light, new Matrix4f(frame).invert().transformPosition(new Vector3f()), half, tall, climbed, beat(now));
        light.paint();
    }

    private void veins(LightBrush light, Vector3f came, float half, float tall, float climbed) {
        RandomSource random = RandomSource.create(body.getId());
        Vector3f aside = new Vector3f(came).cross(0, 1, 0).normalize();
        for (int vein = 0; vein < VEINS; vein++) {
            boolean main = vein < 3;
            // the first ones go to the heart, the others lose themselves on the way
            float lean = main ? 0.1f * (vein - 1) : (random.nextFloat() - 0.5f) * 2;
            float top = main ? HEART : BELLY + (random.nextFloat() - 0.35f) * 0.4f;
            Vector3f[] knots = new Vector3f[KNOTS];
            for (int i = 0; i < KNOTS; i++) {
                float along = climbed * i / (KNOTS - 1);
                float shake = Mth.sin(along * 9 + vein * 2.1f) * 0.05f + Mth.sin(along * 23 + vein) * 0.018f;
                float wide = main ? lean * Mth.sin(along * Mth.PI) * 2 : lean * along;
                float turned = AROUND * wide;
                knots[i] = new Vector3f(came).mul(half * Mth.cos(turned)).fma(half * Mth.sin(turned) + shake * (main ? 1 - along : 1), aside)
                        .add(0, tall * Mth.lerp(along, BELLY, top), 0);
            }
            light.ribbon(LightBrush.Light.CUT, knots, k -> VEIN * (1.3f - 0.8f * k), main ? WHITE : JADE, k -> 0.6f + 0.4f * k, true, vein);
        }
    }

    private void heart(LightBrush light, Vector3f eye, float half, float tall, float climbed, float beat) {
        Vector3f at = v(0, tall * HEART, 0);
        float open = climbed * climbed;
        light.facing(LightBrush.Light.STAR, at, half * (0.35f + 0.55f * beat) * (0.3f + 0.7f * open), 0, WHITE, 0.25f + 0.75f * Math.max(open * 0.6f, beat), 5);
        if (beat > 0) {
            float size = half * (0.7f + 1.1f * (1 - beat));
            Vector3f right = new Vector3f(eye).sub(at).cross(0, 1, 0).normalize();
            Vector3f up = new Vector3f(right).cross(new Vector3f(eye).sub(at)).normalize();
            PalmWave.ring(light, at, right.mul(size), up.mul(size), RING, JADE, beat);
        }
    }

    @Override
    public float flash(float partialTick) {
        return isOwnBody() ? FELT * beat(age + partialTick) : 0;
    }

    @Override
    public Vec3 center() {
        return body.position().add(0, body.getBbHeight() * HEART, 0);
    }

    @Override
    public double reach() {
        return 40;
    }
}
