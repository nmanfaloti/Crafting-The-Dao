package net.ctd.ctdmod.client.season.beast;

import com.mojang.blaze3d.vertex.PoseStack;
import javax.annotation.Nullable;
import net.ctd.ctdmod.client.creature.GroundMarks;
import net.ctd.ctdmod.client.fx.FxBrush;
import net.ctd.ctdmod.client.fx.WorldEffect;
import net.ctd.ctdmod.client.fx.WorldEffects;
import net.ctd.ctdmod.client.vfx.Aura.Effect;
import net.ctd.ctdmod.client.vfx.Relief;
import net.ctd.ctdmod.season.beast.BeastArtPayload;
import net.ctd.ctdmod.season.beast.BirdSettings;
import net.ctd.ctdmod.season.beast.VermilionBird;
import net.minecraft.client.Minecraft;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.client.renderer.LightTexture;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.util.Mth;
import net.minecraft.world.phys.Vec3;

/** The arts only the Vermilion Bird has: feathers that fall, rings of fire, ground that burns, and its birth out of its egg. */
public final class BirdArtEffect implements WorldEffect {
    private static final int RED = 0xE8401C;
    private static final int ORANGE = 0xFF7A2A;
    private static final int GOLD = 0xFFC552;
    private static final int WHITE = 0xFFF2C0;
    private static final int FADES = 14;
    /** A feather is seen for the last ticks of its fall, from this high. */
    private static final float FALLS = 9;
    private static final float FROM = 26;
    private static final float APART = 1.25f;
    private static final int BEATS = 26;

    private final BeastArtPayload told;
    private final ClientLevel level;
    private final Relief relief;
    private final float heading;
    private final float length;
    private final int seed;
    private int age;

    BirdArtEffect(BeastArtPayload told, ClientLevel level) {
        this.told = told;
        this.level = level;
        Vec3 way = told.to().subtract(told.from());
        heading = (float) Math.atan2(way.z, way.x);
        length = (float) way.length();
        seed = level.random.nextInt(200);
        relief = new Relief(level, told.from(), switch (told.art()) {
            case WAVE -> BirdSettings.WAVE_REACH + 1;
            case BURNING -> length + 1;
            case REBIRTH -> (float) BirdSettings.REBIRTH_RADIUS + 1;
            default -> (float) BirdSettings.FEATHER_RADIUS + 1;
        });
    }

    /** How close an egg is to its birth, from 0 to 1. */
    static float wakes(VermilionBird bird, float full, float partialTick) {
        return Mth.clamp((BeastBreathing.asEgg(bird) + partialTick) / full, 0, 1) * 0.5f + 0.5f * Mth.clamp((BeastBreathing.asEgg(bird) + partialTick - full) / full, 0, 1);
    }

    private boolean isBroken() {
        return told.art() == BeastArtPayload.Art.REBIRTH && age > 10 && age < told.before() - 6
                && !(level.getEntity(told.beast()) instanceof VermilionBird bird && bird.isEgg());
    }

    @Override
    public void tick() {
        age++;
        int since = age - told.before();
        switch (told.art()) {
            case FEATHER -> {
                if (since == 0) {
                    WorldEffects.sound(told.from(), SoundEvents.FIRECHARGE_USE, 1.2f, 0.8f);
                    WorldEffects.sound(told.from(), SoundEvents.TRIDENT_HIT_GROUND, 1.5f, 0.7f);
                    embers(10, 0.6, 0.25);
                }
            }
            case WAVE -> {
                if (since >= 0 && since % BirdSettings.WAVES_EVERY == 0 && since <= told.lasts() - (int) (BirdSettings.WAVE_REACH / BirdSettings.WAVE_SPEED)) {
                    WorldEffects.sound(told.from(), SoundEvents.ENDER_DRAGON_FLAP, 4, 0.6f);
                    WorldEffects.sound(told.from(), SoundEvents.BLAZE_SHOOT, 2, 0.6f);
                }
            }
            case BURNING -> {
                if (age % 15 == 1 && age < told.lasts()) {
                    WorldEffects.sound(told.from().lerp(told.to(), 0.6), SoundEvents.FIRE_AMBIENT, 3, 0.9f);
                }
                if (age < told.lasts()) {
                    Vec3 at = told.from().lerp(told.to(), level.random.nextDouble());
                    level.addParticle(ParticleTypes.FLAME, at.x + level.random.nextGaussian(), at.y + 0.3, at.z + level.random.nextGaussian(), 0, 0.06, 0);
                }
            }
            case REBIRTH -> {
                if (since < 0 && !isBroken()) {
                    int every = since > -80 ? 10 : since > -160 ? 16 : 24;
                    if (age % every == 0) {
                        WorldEffects.sound(told.from(), SoundEvents.WARDEN_HEARTBEAT, 4, 1.1f);
                    }
                } else if (since == 0) {
                    WorldEffects.sound(told.from(), SoundEvents.GENERIC_EXPLODE.value(), 4, 0.7f);
                    WorldEffects.sound(told.from(), SoundEvents.TOTEM_USE, 2, 0.6f);
                    embers(90, 3, 0.7);
                }
            }
            default -> {
            }
        }
    }

    private void embers(int count, double wide, double quick) {
        for (int i = 0; i < count; i++) {
            double angle = level.random.nextDouble() * Mth.TWO_PI;
            level.addParticle(i % 3 == 0 ? ParticleTypes.SMALL_FLAME : ParticleTypes.FLAME, told.from().x + Math.cos(angle) * wide * level.random.nextDouble(), told.from().y + 0.3,
                    told.from().z + Math.sin(angle) * wide * level.random.nextDouble(), Math.cos(angle) * quick * level.random.nextDouble(), quick * level.random.nextDouble(),
                    Math.sin(angle) * quick * level.random.nextDouble());
        }
    }

    @Override
    public boolean isOver() {
        return age > told.before() + told.lasts() + FADES || Minecraft.getInstance().level != level || isBroken();
    }

    @Override
    public Vec3 center() {
        return told.from();
    }

    @Override
    public double reach() {
        return 72;
    }

    @Override
    public float shake(float partialTick) {
        float since = age + partialTick - told.before();
        return since < 0 ? 0 : switch (told.art()) {
            case FEATHER -> 0.12f * Mth.clamp(1 - since / 7, 0, 1);
            case REBIRTH -> 0.8f * Mth.clamp(1 - since / 30, 0, 1);
            default -> 0;
        };
    }

    @Override
    public void render(FxBrush brush, float partialTick) {
        float now = age + partialTick;
        float since = now - told.before();
        PoseStack pose = brush.pose();
        Vec3 local = told.from().subtract(brush.camera());
        pose.pushPose();
        pose.translate(local.x, local.y, local.z);
        GroundMarks marks = new GroundMarks(pose, brush, relief, ORANGE, seed);
        float part = Mth.clamp(now / Math.max(1, told.before()), 0, 1);
        float seen = Math.min(1, now / 5) * (0.75f + 0.25f * Mth.sin(part * part * 40));
        switch (told.art()) {
            case FEATHER -> feather(brush, marks, since, part, seen);
            case WAVE -> rings(brush, marks, since, part, seen);
            case REBIRTH -> {
                if (since < 0) {
                    float radius = (float) BirdSettings.REBIRTH_RADIUS;
                    marks.ring(radius, seen);
                    marks.arc(0, Mth.TWO_PI, radius * part, 0.3f, 0.8f * seen);
                }
            }
            default -> {
            }
        }
        pose.popPose();
        switch (told.art()) {
            case FEATHER -> spot(brush, since, part);
            case WAVE -> rings(brush, null, since, part, seen);
            case BURNING -> burning(brush, now);
            case REBIRTH -> rebirth(brush, since, part);
            default -> {
            }
        }
    }

    private void feather(FxBrush brush, GroundMarks marks, float since, float part, float seen) {
        float radius = (float) BirdSettings.FEATHER_RADIUS;
        if (since < 0) {
            marks.ring(radius, seen);
            marks.ring(radius * part, 0.7f * seen);
        }
        if (since > -FALLS && since < told.lasts() + FADES) {
            float high = since < 0 ? FROM * -since / FALLS : -0.2f;
            float size = Mth.clamp((told.lasts() + FADES - since) / 10, 0, 1);
            new BirdPainter(brush.pose(), brush.buffers(), LightTexture.FULL_BRIGHT, OverlayTexture.NO_OVERLAY).quill(high, seed % 30 - 15, seed * 40, size);
        }
    }

    private void spot(FxBrush brush, float since, float part) {
        Vec3 foot = told.from().add(0, 0.1, 0);
        float radius = (float) BirdSettings.FEATHER_RADIUS;
        if (since < 0) {
            brush.flat(Effect.SWIRL, foot, radius, ORANGE, 0.7f * part, seed);
            if (since > -FALLS) {
                brush.beam(foot.add(0, FROM * -since / FALLS + 2, 0), 9, 0.5f, GOLD, 0.8f, seed);
            }
            return;
        }
        float left = Mth.clamp(1 - since / 12, 0, 1);
        float burns = Mth.clamp((told.lasts() + FADES - since) / 16, 0, 1);
        brush.flat(Effect.WAVE, foot, radius * (1.9f - 0.9f * left), GOLD, left, seed);
        brush.facing(Effect.GLOW, foot.add(0, 0.8, 0), 2.6f, ORANGE, 0.8f * left, seed);
        for (int i = 0; i < 3; i++) {
            double angle = seed + i * 2.1;
            brush.facing(Effect.FLAME, foot.add(0.7 * Math.cos(angle), 0.7 * burns, 0.7 * Math.sin(angle)), 0.8f * burns, i == 0 ? GOLD : ORANGE, burns, seed + i);
        }
        brush.facing(Effect.SPARKS, foot.add(0, 1.2, 0), 1.6f, WHITE, burns, seed + 5);
    }

    /** @param marks for the light on the ground, or null for the tongues of fire over it */
    private void rings(FxBrush brush, @Nullable GroundMarks marks, float since, float part, float seen) {
        if (since < 0 && marks != null) {
            marks.ring(2 + 1.5f * part, seen);
            marks.ring(2 + 3 * part, 0.7f * seen);
            marks.ring(2 + 4.5f * part, 0.4f * seen);
            return;
        }
        float grows = BirdSettings.WAVE_REACH / BirdSettings.WAVE_SPEED;
        for (int i = 0; i * BirdSettings.WAVES_EVERY <= told.lasts() - (int) grows; i++) {
            float old = since - i * BirdSettings.WAVES_EVERY;
            if (old <= 0 || old >= grows + 5) {
                continue;
            }
            float far = Math.min(old, grows) * BirdSettings.WAVE_SPEED;
            float strength = Math.min(1, old / 3) * Mth.clamp((grows + 5 - old) / 8, 0, 1);
            if (marks != null) {
                marks.arc(0, Mth.TWO_PI, far, 0.45f, strength);
                continue;
            }
            int tongues = Mth.ceil(Mth.TWO_PI * far / APART);
            for (int k = 0; k < tongues; k++) {
                float angle = Mth.TWO_PI * k / tongues + i;
                float size = 0.75f + 0.2f * Mth.sin(k * 2.4f + old * 0.6f);
                Vec3 at = told.from().add(Math.cos(angle) * far, relief.height(angle, far) + size * 0.85, Math.sin(angle) * far);
                brush.facing(Effect.FLAME, at, size, k % 3 == 0 ? GOLD : k % 3 == 1 ? ORANGE : RED, strength * relief.open(angle, far), seed + k);
            }
        }
    }

    private void burning(FxBrush brush, float now) {
        float left = Mth.clamp((told.lasts() - now) / 14, 0, 1);
        int along = Mth.ceil(length / 0.85f);
        for (int i = 0; i < along; i++) {
            float far = length * (i + 0.5f) / along;
            float born = Mth.clamp((now - i * 0.25f) / 5, 0, 1);
            for (int side = -1; side <= 1; side++) {
                float aside = side * 1.05f + 0.35f * Mth.sin(i * 2.7f + side);
                float x = Mth.cos(heading) * far - Mth.sin(heading) * aside;
                float z = Mth.sin(heading) * far + Mth.cos(heading) * aside;
                float angle = (float) Math.atan2(z, x);
                float away = Mth.sqrt(x * x + z * z);
                float size = (0.65f + 0.25f * Mth.sin(i * 1.9f + side * 3 + now * 0.1f)) * born * (0.3f + 0.7f * left);
                Vec3 at = told.from().add(x, relief.height(angle, away) + size * 0.85, z);
                brush.facing(Effect.FLAME, at, size, side == 0 ? GOLD : (i & 1) == 0 ? ORANGE : RED, left * relief.open(angle, away), seed + i * 3 + side);
            }
        }
    }

    private void rebirth(FxBrush brush, float since, float part) {
        Vec3 foot = told.from().add(0, 0.12, 0);
        Vec3 heart = told.from().add(0, 2, 0);
        if (since < 0) {
            float beats = 0.75f + 0.25f * Mth.sin(part * part * 160);
            brush.flat(Effect.SWIRL, foot, (float) BirdSettings.REBIRTH_RADIUS * 0.8f, ORANGE, 0.5f + 0.5f * part, seed);
            brush.facing(Effect.RAYS, heart, 3.2f + 4 * part, GOLD, (0.25f + 0.75f * part) * beats, seed + 1);
            brush.facing(Effect.GLOW, heart, 3.4f + 1.6f * part, ORANGE, (0.3f + 0.5f * part) * beats, seed + 2);
            brush.facing(Effect.SPARKS, heart.add(0, 0.6, 0), 3.6f, GOLD, 0.5f + 0.5f * part, seed + 3);
            brush.beam(foot, 8 + 30 * part, 0.4f + 0.8f * part, ORANGE, 0.25f + 0.5f * part, seed + 4);
            return;
        }
        float left = Mth.clamp(1 - since / BEATS, 0, 1);
        float calm = Mth.clamp((told.lasts() + FADES - since) / 24, 0, 1);
        brush.beam(foot, 60, 3.4f * (0.4f + 0.6f * left), GOLD, calm, seed);
        brush.beam(foot, 50, 1.5f, WHITE, left, seed + 1);
        for (int i = 0; i < 3; i++) {
            float grown = Mth.clamp((since - 3 * i) / 20, 0, 1);
            brush.flat(Effect.WAVE, foot.add(0, 0.5 * i, 0), 2 + (12 + 3 * i) * Mth.sin(grown * Mth.HALF_PI), i == 1 ? RED : GOLD, 1 - grown, seed + 2 + i);
        }
        brush.facing(Effect.BLAZE, heart.add(0, 1.5, 0), 5.5f * (1.2f - 0.4f * left), ORANGE, calm, seed & ~1);
        brush.facing(Effect.RAYS, heart.add(0, 1, 0), 10, GOLD, left, seed + 6);
        brush.facing(Effect.SPARKS, heart.add(0, 2, 0), 6, WHITE, calm, seed + 7);
    }
}
