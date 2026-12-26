package net.ctd.ctdmod.client.forge.weapon;

import org.joml.Matrix4f;
import org.joml.Vector3f;

import net.ctd.ctdmod.client.combat.anim.CombatAnimator;
import net.ctd.ctdmod.client.fx.FxBrush;
import net.ctd.ctdmod.client.fx.WorldEffect;
import net.ctd.ctdmod.client.fx.WorldEffects;
import net.ctd.ctdmod.client.skill.LikenessKeeper;
import net.ctd.ctdmod.network.LightningLeapPayload;
import net.minecraft.client.Camera;
import net.minecraft.client.Minecraft;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.util.Mth;
import net.minecraft.util.RandomSource;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.phys.Vec3;

/** Someone is lightning from one place to another: a bolt, the ground burnt where they left and where they land, and threads that still run on them. */
public final class LightningLeap implements WorldEffect {
    /** Ticks: the bolt, the threads on the bodies, the glow of the ground, and the ground. */
    private static final float BOLT = 6;
    private static final float THREADS = 9;
    private static final float GLOW = 8;
    private static final int BURNT = 60;
    private static final float FADES = 20;
    /** Of the bolt, in blocks. */
    private static final float WIDE = 0.34f;
    private static final int ARMS = 4;
    /** Its height, as a share of that of the body. */
    private static final float HEART = 0.5f;
    private static final float GROUND = 0.02f;
    private static final float MARK = 0.85f;
    /** For who leaps: lines at the sides of their view, for this many ticks. */
    private static final int STREAKS = 13;
    private static final float STREAK = 4;
    /** How near to the eye they are: nothing must come before them. */
    private static final float NEAR = 0.3f;
    private static final float SHAKE = 0.35f;

    private final LivingEntity body;
    private final LightningLeapPayload told;
    private boolean taken;
    private int age;

    private LightningLeap(LivingEntity body, LightningLeapPayload told) {
        this.body = body;
        this.told = told;
    }

    public static void show(LightningLeapPayload told) {
        Minecraft minecraft = Minecraft.getInstance();
        if (minecraft.level != null && minecraft.level.getEntity(told.caster()) instanceof LivingEntity body) {
            LikenessKeeper.hide(body, told.ticks() + 1);
            WorldEffects.add(new LightningLeap(body, told));
            WorldEffects.sound(told.to(), SoundEvents.LIGHTNING_BOLT_IMPACT, 0.5f, 1.8f);
            WorldEffects.sound(told.from(), SoundEvents.ILLUSIONER_MIRROR_MOVE, 0.6f, 1.6f);
        }
    }

    /** The others do not slide from one place to the other: they are there. */
    @Override
    public void tick() {
        if (age <= told.ticks() && body != Minecraft.getInstance().player && !body.isRemoved()) {
            Vec3 to = told.to();
            body.lerpTo(to.x, to.y, to.z, body.getYRot(), body.getXRot(), 1);
            body.moveTo(to.x, to.y, to.z, body.getYRot(), body.getXRot());
        }
        age++;
    }

    @Override
    public boolean isOver() {
        return age >= BURNT;
    }

    private static float left(float now, float length) {
        return Mth.clamp(1 - now / length, 0, 1);
    }

    @Override
    public void render(FxBrush fx, float partialTick) {
        if (!taken) {
            taken = true;
            LikenessKeeper.take(body, told.image(), partialTick);
        }
        float now = age + partialTick;
        LightBrush light = new LightBrush(new Matrix4f());
        Vector3f from = fx.local(told.from());
        Vector3f to = fx.local(told.to());
        float whole = left(now - (BURNT - FADES), FADES);
        float glow = left(now, GLOW);
        Bolts.burnt(light, new Vector3f(from).add(0, GROUND, 0), MARK, glow, whole, told.image());
        Bolts.burnt(light, new Vector3f(to).add(0, GROUND, 0), MARK, glow, whole, -told.image());
        boolean own = CombatAnimator.isOnlyHands(body);
        float half = body.getBbWidth() / 2;
        float tall = body.getBbHeight();
        if (now < THREADS) {
            Bolts.threads(light, from, half, tall, 6, left(now, THREADS), Bolts.shape(told.image(), now));
            if (!own && now > told.ticks()) {
                Bolts.threads(light, fx.local(body.getPosition(partialTick)), half, tall, 6, left(now, THREADS), Bolts.shape(-told.image(), now));
            }
        }
        if (own) {
            streaks(light, left(now, STREAK));
        } else {
            bolt(light, from.add(0, tall * HEART, 0), to.add(0, tall * HEART, 0), now);
        }
        light.paint();
    }

    private void bolt(LightBrush light, Vector3f from, Vector3f to, float now) {
        float strength = left(now, BOLT);
        if (strength <= 0) {
            return;
        }
        int seed = Bolts.shape(told.image(), now);
        Vector3f[] line = Bolts.line(from, to, 0.07f, seed);
        Bolts.draw(light, line, WIDE * strength, strength);
        RandomSource random = RandomSource.create(seed);
        Vector3f way = new Vector3f(to).sub(from);
        for (int i = 0; i < ARMS; i++) {
            Vector3f root = line[1 + random.nextInt(line.length - 2)];
            Vector3f tip = new Vector3f(root).fma(0.15f, way).fma(0.12f * way.length(), Bolts.any(random));
            Bolts.draw(light, Bolts.line(new Vector3f(root), tip, 0.12f, seed + i + 1), WIDE * 0.45f, strength);
        }
        if (now < told.ticks() + 1) {
            light.facing(LightBrush.Light.STAR, to, 0.9f, 0, 0xB070FF, strength, 5);
        }
    }

    /** Lines that come from the middle of the view and pass by: the middle itself stays clear. */
    private void streaks(LightBrush light, float strength) {
        if (strength <= 0) {
            return;
        }
        Camera camera = Minecraft.getInstance().gameRenderer.getMainCamera();
        Vector3f ahead = camera.getLookVector();
        RandomSource random = RandomSource.create(told.image());
        for (int i = 0; i < STREAKS; i++) {
            float turn = Mth.TWO_PI * (i + 0.7f * random.nextFloat()) / STREAKS;
            Vector3f aside = new Vector3f(camera.getLeftVector()).mul(1.75f * Mth.cos(turn)).fma(Mth.sin(turn), camera.getUpVector());
            float in = 0.62f + 0.22f * random.nextFloat() + 0.3f * (1 - strength);
            Bolts.draw(light, Bolts.line(new Vector3f(ahead).mul(1.35f).fma(in, aside).mul(NEAR), new Vector3f(ahead).fma(1.4f, aside).mul(NEAR), 0.05f, told.image() + i),
                    0.045f * NEAR, strength);
        }
    }

    @Override
    public float shake(float partialTick) {
        return SHAKE * left(age + partialTick, STREAK);
    }

    @Override
    public Vec3 center() {
        return told.from().lerp(told.to(), 0.5);
    }

    @Override
    public double reach() {
        return 64;
    }
}
