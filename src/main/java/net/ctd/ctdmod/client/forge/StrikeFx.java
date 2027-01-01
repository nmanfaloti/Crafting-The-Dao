package net.ctd.ctdmod.client.forge;

import java.util.ArrayList;
import java.util.List;

import net.ctd.ctdmod.client.forge.weapon.ForgeScene;
import net.ctd.ctdmod.client.fx.FxBrush;
import net.ctd.ctdmod.client.fx.WorldEffect;
import net.ctd.ctdmod.client.fx.WorldEffects;
import net.ctd.ctdmod.client.vfx.Aura.Effect;
import net.ctd.ctdmod.forge.ForgeFxPayload;
import net.ctd.ctdmod.forge.ForgingGame;
import net.ctd.ctdmod.forge.ForgingGame.Event;
import net.ctd.ctdmod.forge.ForgingGame.Stage;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.util.RandomSource;
import net.minecraft.world.phys.Vec3;

/** A gesture of the smith: the hammer hits, a metal melts, a point of Qi wakes, a dip succeeds; or the weapon is born. */
final class StrikeFx implements WorldEffect {
    private static final int SPIRIT = 0x7FE0FF;
    private static final int SOOT = 0x2A2024;
    private static final double GRAVITY = 0.03;
    private static final int LENGTH = 26;
    private static final int BIRTH_LENGTH = 50;

    private final ForgeFxPayload what;
    private final Vec3 metal;
    private final int color;
    private final List<Vec3> sparks;
    /** Ticks before it lands. */
    private final int fall;
    private int age;

    StrikeFx(ForgeFxPayload what) {
        this.what = what;
        this.fall = what.stage() == Stage.SHAPING ? SpiritAnvilRenderer.FALL : 1;
        this.metal = Vec3.atBottomCenterOf(what.pos()).add(0, what.stage() == Stage.SHAPING ? 0.95 : what.stage() == Stage.POURING ? 1 : 1.5, 0).add(ForgeScene.along(what));
        this.color = what.event() == Event.PERFECT ? SPIRIT : what.event() == Event.DONE ? what.color()
                : SpiritAnvilRenderer.mix(what.danger(), SpiritAnvilRenderer.HOT, SpiritAnvilRenderer.MAD);
        this.sparks = sparks(switch (what.event()) {
            case PERFECT -> 34;
            case GOOD -> 14;
            default -> 5;
        }, 0.17, 0.24);
    }

    /** Speeds of pieces thrown in every direction. */
    static List<Vec3> sparks(int count, double out, double up) {
        RandomSource random = RandomSource.create();
        List<Vec3> speeds = new ArrayList<>(count);
        for (int i = 0; i < count; i++) {
            double angle = random.nextDouble() * Math.PI * 2;
            double far = out * (0.35 + 0.65 * random.nextDouble());
            speeds.add(new Vec3(Math.cos(angle) * far, up * (0.4 + 0.6 * random.nextDouble()), Math.sin(angle) * far));
        }
        return speeds;
    }

    /** Draws a thrown piece and its tail. */
    static void drawSpark(FxBrush brush, Vec3 from, Vec3 speed, float time, float life, float width, int rgb, int seed) {
        float left = 1 - time / life;
        if (time <= 0 || left <= 0) {
            return;
        }
        List<Vec3> tail = new ArrayList<>(5);
        for (int i = 0; i < 5; i++) {
            double t = Math.max(0, time - 3 + 0.75 * i);
            tail.add(from.add(speed.x * t, speed.y * t - GRAVITY * t * t / 2, speed.z * t));
        }
        brush.ribbon(Effect.RIBBON, tail, along -> width * along, rgb, along -> along * Math.min(1, 2 * left), seed);
    }

    /** 1 at {@code at}, dying out over {@code length} ticks; 0 before. */
    static float hit(float t, float at, float length) {
        float x = (t - at) / length;
        return x < 0 || x > 1 ? 0 : (1 - x) * (1 - x);
    }

    @Override
    public void tick() {
        age++;
        if (what.event() == Event.DONE) {
            if (age == 1) {
                WorldEffects.sound(metal, SoundEvents.FIRE_EXTINGUISH, 0.8f, 1.2f);
                WorldEffects.sound(metal, SoundEvents.WARDEN_SONIC_CHARGE, 1, 1.5f);
            } else if (age == ForgeScene.REVEAL) {
                if (what.danger() >= ForgingGame.MASTERPIECE) {
                    WorldEffects.sound(metal, SoundEvents.UI_TOAST_CHALLENGE_COMPLETE, 1, 1);
                }
                WorldEffects.sound(metal, SoundEvents.GLASS_BREAK, 1, 0.6f);
                WorldEffects.sound(metal, SoundEvents.BEACON_ACTIVATE, 1, 1.4f);
                WorldEffects.sound(metal, SoundEvents.TRIDENT_RETURN, 1, 0.8f);
            }
        } else if (age == fall && what.stage() != Stage.SHAPING) {
            WorldEffects.sound(metal, what.event() == Event.MISS ? SoundEvents.FIRE_EXTINGUISH : switch (what.stage()) {
                case MELTING -> SoundEvents.LAVA_POP;
                case POURING -> SoundEvents.BUCKET_EMPTY_LAVA;
                case VEINS -> SoundEvents.AMETHYST_BLOCK_RESONATE;
                default -> SoundEvents.BUBBLE_COLUMN_UPWARDS_INSIDE;
            }, 1.4f, what.event() == Event.PERFECT ? 1.3f : 0.9f);
        } else if (age == fall) {
            WorldEffects.sound(metal, SoundEvents.ANVIL_LAND, 0.55f, what.event() == Event.MISS ? 0.7f : what.event() == Event.GOOD ? 1.25f : 1.5f);
            if (what.event() == Event.PERFECT) {
                WorldEffects.sound(metal, SoundEvents.AMETHYST_BLOCK_CHIME, 2, 1.1f);
            } else if (what.event() == Event.MISS) {
                WorldEffects.sound(metal, SoundEvents.FIRE_EXTINGUISH, 0.6f, 0.8f);
            }
        }
    }

    @Override
    public boolean isOver() {
        return age >= (what.event() == Event.DONE ? ForgeScene.REVEAL + BIRTH_LENGTH : LENGTH);
    }

    @Override
    public Vec3 center() {
        return metal;
    }

    @Override
    public double reach() {
        return ForgeFxPayload.RADIUS;
    }

    @Override
    public float shake(float partialTick) {
        return what.event() == Event.DONE ? 0 : (what.event() == Event.PERFECT ? 0.3f : 0.15f) * hit(age + partialTick, fall, 6);
    }

    @Override
    public void render(FxBrush brush, float partialTick) {
        float time = age + partialTick;
        if (what.event() == Event.DONE) {
            if (time > ForgeScene.REVEAL) {
                birth(brush, time - ForgeScene.REVEAL);
            }
            return;
        }
        time -= fall;
        if (time < 0) {
            return;
        }
        boolean perfect = what.event() == Event.PERFECT;
        boolean miss = what.event() == Event.MISS;
        brush.facing(Effect.GLOW, metal, perfect ? 1.5f : 0.9f, color, (miss ? 0.4f : 0.9f) * hit(time, 0, 9), 1);
        if (perfect) {
            brush.facing(Effect.RAYS, metal, 1.6f, color, hit(time, 0, 14), 2);
        }
        float wave = hit(time, 0, 12);
        brush.flat(Effect.WAVE, metal, (perfect ? 2.2f : 1.2f) * (1 - wave) + 0.2f, color, miss ? 0 : wave, 3);
        for (int i = 0; i < sparks.size(); i++) {
            drawSpark(brush, metal, sparks.get(i), time, 13 + i % 8, 0.035f, i % 3 == 0 ? 0xFFE9B0 : color, i);
        }
        for (int i = 0; miss && i < 3; i++) {
            brush.facing(Effect.MIST, metal.add(0.25 * (i - 1), 0.1 + 0.03 * time, 0), 0.3f + 0.02f * time, SOOT, 0.8f * hit(time, 0, 22), 4 + i);
        }
    }

    private void birth(FxBrush brush, float time) {
        float shown = Math.min(1, time / 5) * Math.min(1, (BIRTH_LENGTH - time) / 20);
        Vec3 foot = metal.add(0, -0.1, 0);
        brush.beam(foot, 7, 0.45f * shown, color, 0.8f * shown, 1);
        brush.facing(Effect.RAYS, metal.add(0, 0.5, 0), 2.4f, color, 0.7f * shown, 2);
        brush.facing(Effect.GLOW, metal.add(0, 0.4, 0), 1.8f, color, 0.8f * shown, 3);
        for (int i = 0; i < 2; i++) {
            float wave = hit(time, 6 * i, 22);
            brush.flat(Effect.WAVE, foot, 0.3f + 4 * (1 - wave), color, wave, 4 + i);
        }
        brush.facing(Effect.SPARKS, metal.add(0, 0.8, 0), 1.3f, color, shown, 6);
    }
}
