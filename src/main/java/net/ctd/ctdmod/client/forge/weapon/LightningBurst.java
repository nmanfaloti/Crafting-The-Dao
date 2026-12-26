package net.ctd.ctdmod.client.forge.weapon;

import org.jetbrains.annotations.Nullable;
import org.joml.Matrix4f;
import org.joml.Vector3f;

import net.ctd.ctdmod.client.fx.FxBrush;
import net.ctd.ctdmod.client.fx.WorldEffect;
import net.ctd.ctdmod.client.fx.WorldEffects;
import net.ctd.ctdmod.network.LightningImagePayload;
import net.minecraft.client.Minecraft;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.util.Mth;
import net.minecraft.util.RandomSource;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.phys.Vec3;

/** The end of an image: it flies apart in lightning, that goes to who struck it and stays on them; or it only fades in a few threads. */
public final class LightningBurst implements WorldEffect {
    /** Ticks the lightning flies apart. */
    private static final float LENGTH = 7;
    private static final int LINES = 18;
    private static final int TO_STRIKER = 3;
    /** Of the image, in blocks. */
    private static final float HALF = 0.3f;
    private static final float TALL = 1.8f;
    private static final float HEART = 0.95f;

    private final Vec3 feet;
    @Nullable
    private final LivingEntity striker;
    private final int stun;
    private final int seed;
    private int age;

    private LightningBurst(Vec3 feet, @Nullable LivingEntity striker, int stun) {
        this.feet = feet;
        this.striker = striker;
        this.stun = stun;
        seed = feet.hashCode();
    }

    public static void show(LightningImagePayload told) {
        Minecraft minecraft = Minecraft.getInstance();
        if (minecraft.level == null) {
            return;
        }
        boolean struck = told.striker() != LightningImagePayload.NOBODY;
        LivingEntity striker = struck && minecraft.level.getEntity(told.striker()) instanceof LivingEntity living ? living : null;
        WorldEffects.add(new LightningBurst(told.at(), striker, struck ? told.stun() : 0));
        if (struck) {
            WorldEffects.sound(told.at(), SoundEvents.LIGHTNING_BOLT_IMPACT, 0.9f, 1.4f);
        }
        WorldEffects.sound(told.at(), SoundEvents.ILLUSIONER_MIRROR_MOVE, 0.5f, 1.9f);
    }

    @Override
    public void tick() {
        age++;
    }

    @Override
    public boolean isOver() {
        return age >= Math.max(LENGTH, stun);
    }

    @Override
    public void render(FxBrush fx, float partialTick) {
        float now = age + partialTick;
        float left = Mth.clamp(1 - now / LENGTH, 0, 1);
        int shape = Bolts.shape(seed, now);
        LightBrush light = new LightBrush(new Matrix4f());
        Vector3f foot = fx.local(feet);
        if (stun == 0) {
            Bolts.threads(light, foot, HALF, TALL, 7, left, shape);
        } else if (left > 0) {
            fly(light, new Vector3f(foot).add(0, HEART, 0), 1 - left * left, left, shape);
        }
        if (striker != null && !striker.isRemoved() && now < stun) {
            Vector3f at = fx.local(striker.getPosition(partialTick));
            Bolts.threads(light, at, striker.getBbWidth() / 2, striker.getBbHeight(), 9, 1, shape + 1);
            for (int i = 0; i < TO_STRIKER && left > 0; i++) {
                Bolts.draw(light, Bolts.line(new Vector3f(foot).add(0, HEART, 0), new Vector3f(at).add(0, striker.getBbHeight() * (0.3f + 0.2f * i), 0), 0.12f, shape + 40 + i), 0.16f, left);
            }
        }
        light.paint();
    }

    private void fly(LightBrush light, Vector3f heart, float open, float left, int shape) {
        light.facing(LightBrush.Light.STAR, heart, 1.1f * left, 0, 0xB070FF, left, 5);
        RandomSource random = RandomSource.create(seed);
        for (int i = 0; i < LINES; i++) {
            Vector3f way = Bolts.any(random).normalize();
            float far = 0.75f + 0.6f * random.nextFloat();
            Bolts.draw(light, Bolts.line(new Vector3f(heart).fma(0.1f + 0.6f * far * open, way), new Vector3f(heart).fma(far * (0.5f + 0.5f * open), way), 0.1f, shape + i), 0.11f, left);
        }
    }

    @Override
    public Vec3 center() {
        return feet.add(0, HEART, 0);
    }

    @Override
    public double reach() {
        return 48;
    }
}
