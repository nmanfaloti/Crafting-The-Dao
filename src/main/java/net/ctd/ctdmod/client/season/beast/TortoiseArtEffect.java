package net.ctd.ctdmod.client.season.beast;

import com.mojang.blaze3d.vertex.PoseStack;
import java.util.List;
import java.util.stream.IntStream;
import net.ctd.ctdmod.client.creature.GroundMarks;
import net.ctd.ctdmod.client.fx.FxBrush;
import net.ctd.ctdmod.client.fx.WorldEffect;
import net.ctd.ctdmod.client.fx.WorldEffects;
import net.ctd.ctdmod.client.vfx.Aura;
import net.ctd.ctdmod.client.vfx.Aura.Effect;
import net.ctd.ctdmod.client.vfx.Relief;
import net.ctd.ctdmod.season.beast.BeastArtPayload;
import net.ctd.ctdmod.season.beast.BlackTortoise;
import net.ctd.ctdmod.season.beast.TortoiseFight;
import net.ctd.ctdmod.season.beast.TortoiseSettings;
import net.minecraft.client.Minecraft;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.client.renderer.LightTexture;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.core.particles.BlockParticleOption;
import net.minecraft.core.particles.ParticleOptions;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.util.Mth;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.phys.Vec3;

/** The arts of the Black Tortoise: ice in rings, a breath that sweeps the ground, a tide with two ways through it, and its serpent. */
public final class TortoiseArtEffect implements WorldEffect {
    private static final int RIME = 0x7FE6FF;
    private static final int WHITE = 0xF2FCFF;
    private static final int DEEP = 0x2F7FD0;
    private static final int GOLD = 0xFFD98A;
    private static final int FADES = 14;
    /** Spikes of ice in each ring, and how far from its middle. */
    private static final int[] SPIRES = {8, 11, 14};
    private static final float[] FAR = {8.6f, 12.5f, 17.5f};
    private static final float STANDS = 26;
    /** Pieces of the wave. */
    private static final int WAVE = 10;

    private final BeastArtPayload told;
    private final ClientLevel level;
    private final Relief relief;
    private final float heading;
    private final float side;
    private final int seed;
    private int age;

    TortoiseArtEffect(BeastArtPayload told, ClientLevel level) {
        this.told = told;
        this.level = level;
        Vec3 way = told.to().subtract(told.from());
        heading = (float) Math.atan2(way.z, way.x);
        side = way.y > 0 ? 1 : -1;
        seed = level.random.nextInt(200);
        relief = new Relief(level, told.from(), switch (told.art()) {
            case STOMP -> TortoiseSettings.RINGS[TortoiseSettings.RINGS.length - 1] + 1;
            case SWEEP -> TortoiseSettings.SWEEP_REACH + 1;
            case TIDE -> TortoiseSettings.TIDE_REACH + 2;
            default -> 2;
        });
    }

    private Vec3 at(float angle, float far, double high) {
        return told.from().add(Mth.cos(angle) * far, relief.height(angle, far) + high, Mth.sin(angle) * far);
    }

    @Override
    public void tick() {
        age++;
        int since = age - told.before();
        switch (told.art()) {
            case STOMP -> {
                for (int i = 0; i < SPIRES.length; i++) {
                    if (since == i * TortoiseSettings.RINGS_EVERY) {
                        WorldEffects.sound(told.from(), SoundEvents.GENERIC_EXPLODE.value(), 3 - i * 0.6f, 0.6f + 0.1f * i);
                        WorldEffects.sound(at(heading, FAR[i], 0), SoundEvents.GLASS_BREAK, 3, 0.5f + 0.1f * i);
                        for (int k = 0; k < 40; k++) {
                            Vec3 at = at(level.random.nextFloat() * Mth.TWO_PI, FAR[i] + level.random.nextFloat() * 3 - 1.5f, 0.2);
                            throwUp(new BlockParticleOption(ParticleTypes.BLOCK, Blocks.BLUE_ICE.defaultBlockState()), at, 0.12, 0.5);
                        }
                    }
                }
            }
            case SWEEP -> {
                if (since >= 0 && since < told.lasts()) {
                    if (since % 5 == 0) {
                        WorldEffects.sound(at(heading + TortoiseFight.swept(since, side), 10, 0), SoundEvents.POWDER_SNOW_BREAK, 3, 0.7f);
                        WorldEffects.sound(at(heading + TortoiseFight.swept(since, side), 10, 0), SoundEvents.PLAYER_HURT_FREEZE, 1, 0.6f);
                    }
                    for (int k = 0; k < 7; k++) {
                        throwUp(ParticleTypes.SNOWFLAKE, at(heading + TortoiseFight.swept(since, side), 4 + level.random.nextFloat() * (TortoiseSettings.SWEEP_REACH - 4), 0.2), 0.06, 0.18);
                    }
                }
            }
            case TIDE -> {
                for (int i = 0; i < waves(); i++) {
                    if (since == i * TortoiseSettings.TIDE_AGAIN) {
                        WorldEffects.sound(told.from(), SoundEvents.PLAYER_SPLASH_HIGH_SPEED, 4, 0.5f);
                        WorldEffects.sound(told.from(), SoundEvents.GENERIC_SPLASH, 4, 0.5f);
                    }
                    float radius = radius(since - i * TortoiseSettings.TIDE_AGAIN);
                    if (radius > TortoiseSettings.TIDE_FROM && radius < TortoiseSettings.TIDE_REACH) {
                        for (int k = 0; k < 14; k++) {
                            float angle = level.random.nextFloat() * Mth.TWO_PI;
                            if (!isOpen(angle, i)) {
                                throwUp(k % 2 == 0 ? ParticleTypes.SPLASH : ParticleTypes.SNOWFLAKE, at(angle, radius, 1.6), 0.1, 0.2);
                            }
                        }
                    }
                }
            }
            case SHAKE -> {
                if (age % 6 == 1 && since < 0) {
                    WorldEffects.sound(told.from().add(0, 4, 0), SoundEvents.SNOW_BREAK, 4, 0.5f);
                }
                if (since == 0) {
                    WorldEffects.sound(told.from().add(0, 4, 0), SoundEvents.POWDER_SNOW_BREAK, 4, 0.5f);
                }
                for (int k = 0; k < (since < 0 ? 4 : since < 5 ? 40 : 0); k++) {
                    float angle = level.random.nextFloat() * Mth.TWO_PI;
                    float far = 2 + level.random.nextFloat() * 5;
                    throwUp(ParticleTypes.SNOWFLAKE, told.from().add(Mth.cos(angle) * far, 1.8 + BlackTortoise.height(far), Mth.sin(angle) * far), since < 0 ? 0.05 : 0.4, 0.2);
                }
            }
            case SNAP -> {
                if (since == 0) {
                    WorldEffects.sound(told.from(), SoundEvents.EVOKER_FANGS_ATTACK, 1.4f, 0.8f);
                    WorldEffects.sound(told.from(), SoundEvents.GLASS_BREAK, 1.2f, 1.1f);
                    for (int k = 0; k < 20; k++) {
                        throwUp(new BlockParticleOption(ParticleTypes.BLOCK, Blocks.ICE.defaultBlockState()), told.from().add(0, 0.2, 0), 0.2, 0.3);
                    }
                }
            }
            default -> {
            }
        }
    }

    private void throwUp(ParticleOptions what, Vec3 at, double wide, double high) {
        level.addAlwaysVisibleParticle(what, true, at.x, at.y, at.z, level.random.nextGaussian() * wide, high * level.random.nextDouble(), level.random.nextGaussian() * wide);
    }

    @Override
    public boolean isOver() {
        return age > told.before() + told.lasts() + FADES || Minecraft.getInstance().level != level;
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
        return switch (told.art()) {
            case STOMP -> since < 0 ? 0 : 0.8f * Mth.clamp(1 - since / 34, 0, 1);
            case SHAKE -> since < 0 ? 0.12f : 0.4f * Mth.clamp(1 - since / 12, 0, 1);
            case SNAP -> since < 0 ? 0 : 0.2f * Mth.clamp(1 - since / 6, 0, 1);
            case TIDE -> since < 0 ? 0 : 0.2f * Mth.clamp(1 - since / 20, 0, 1);
            default -> 0;
        };
    }

    @Override
    public void render(FxBrush brush, float partialTick) {
        float now = age + partialTick;
        float since = now - told.before();
        float part = Mth.clamp(now / Math.max(1, told.before()), 0, 1);
        float seen = Math.min(1, now / 5) * (0.75f + 0.25f * Mth.sin(part * part * 40));
        PoseStack pose = brush.pose();
        Vec3 local = told.from().subtract(brush.camera());
        pose.pushPose();
        pose.translate(local.x, local.y, local.z);
        GroundMarks marks = new GroundMarks(pose, brush, relief, RIME, seed);
        switch (told.art()) {
            case STOMP -> rings(brush, marks, since, part, seen);
            case SWEEP -> sweep(brush, marks, since, part, seen);
            case TIDE -> tide(brush, marks, since, part, seen);
            default -> {
            }
        }
        pose.popPose();
        switch (told.art()) {
            case STOMP -> bursts(brush, since);
            case SWEEP -> breath(brush, since, partialTick);
            case SHAKE -> shaken(brush, since, part, seen);
            case SNAP -> snap(brush, since, part, seen);
            default -> {
            }
        }
    }

    // THE ICE

    private void rings(FxBrush brush, GroundMarks marks, float since, float part, float seen) {
        for (int i = 0; i < SPIRES.length; i++) {
            float old = since - i * TortoiseSettings.RINGS_EVERY;
            float from = Math.max(6.5f, TortoiseSettings.RINGS[i]);
            float to = TortoiseSettings.RINGS[i + 1];
            if (old < 0) {
                // the one that comes first is the brightest, and fills up
                float bright = seen * (i == 0 || since > 0 ? 1 : 0.55f);
                marks.arc(0, Mth.TWO_PI, to - 0.2f, 0.12f, bright);
                float fills = since < 0 ? part * (i == 0 ? 1 : 0.4f) : Mth.clamp(1 + old / TortoiseSettings.RINGS_EVERY, 0.4f, 1);
                marks.arc(0, Mth.TWO_PI, Mth.lerp(0.5f, from, to), (to - from) * 0.5f * fills, 0.35f * bright);
            }
            if (old > -1 && old < STANDS + 10) {
                float grown = old < 4 ? Mth.sin(Mth.clamp((old + 1) / 5, 0, 1) * Mth.HALF_PI) : Mth.clamp((STANDS + 10 - old) / 10, 0, 1);
                for (int k = 0; k < SPIRES[i]; k++) {
                    float angle = Mth.TWO_PI * (k + 0.35f * Mth.sin(k * 5.1f + seed)) / SPIRES[i] + i;
                    float far = FAR[i] + 0.9f * Mth.sin(k * 3.7f + seed);
                    if (relief.open(angle, far) < 0.5f) {
                        continue;
                    }
                    PoseStack pose = brush.pose();
                    pose.pushPose();
                    pose.translate(Mth.cos(angle) * far, relief.height(angle, far), Mth.sin(angle) * far);
                    new TortoisePainter(pose, brush.buffers(), LightTexture.FULL_BRIGHT, OverlayTexture.NO_OVERLAY)
                            .spire(grown, k * 77 + seed, 12 * Mth.sin(k * 2.3f), 0.85f + 0.25f * Mth.sin(k * 1.9f + i));
                    pose.popPose();
                }
            }
        }
    }

    private void bursts(FxBrush brush, float since) {
        for (int i = 0; i < SPIRES.length; i++) {
            float old = since - i * TortoiseSettings.RINGS_EVERY;
            if (old < 0 || old > 16) {
                continue;
            }
            float left = 1 - old / 16;
            brush.flat(Effect.WAVE, told.from().add(0, 0.25, 0), TortoiseSettings.RINGS[i + 1] + 1.5f * (1 - left), i == 0 ? WHITE : RIME, left, seed + i);
            for (int k = 0; k < SPIRES[i]; k += 2) {
                brush.facing(Effect.CUSHION, at(Mth.TWO_PI * k / SPIRES[i] + i, FAR[i], 0.8 + 1.2 * (1 - left)), 2.6f - left, WHITE, 0.6f * left, seed + k);
            }
        }
    }

    // THE BREATH

    private void sweep(FxBrush brush, GroundMarks marks, float since, float part, float seen) {
        float reach = TortoiseSettings.SWEEP_REACH;
        float from = heading + TortoiseFight.swept(0, side);
        if (since < 0) {
            marks.line(heading - TortoiseSettings.SWEEP_ANGLE, reach, 0.1f, 0.8f * seen);
            marks.line(heading + TortoiseSettings.SWEEP_ANGLE, reach, 0.1f, 0.8f * seen);
            marks.arc(heading - TortoiseSettings.SWEEP_ANGLE, heading + TortoiseSettings.SWEEP_ANGLE, reach, 0.1f, 0.8f * seen);
            marks.line(from, reach, 0.6f, seen);                                            // it begins here, and goes that way
            for (int i = 0; i < 4; i++) {
                float ahead = (part * 2.4f + i * 0.25f) % 1;
                marks.line(from + side * 2 * TortoiseSettings.SWEEP_ANGLE * ahead, reach, 0.16f, 0.6f * seen * (1 - ahead));
            }
            return;
        }
        float at = Math.min(since, told.lasts());
        float left = Mth.clamp((told.lasts() + 8 - since) / 8, 0, 1);
        marks.line(heading + TortoiseFight.swept(at, side), reach, 0.55f, left);
        for (int i = 1; i < 9; i++) {                                                       // the frost it leaves
            if (at - 2 * i > 0) {
                marks.line(heading + TortoiseFight.swept(at - 2 * i, side), reach, 0.7f, 0.5f * left * (1 - i / 9f));
            }
        }
    }

    private void breath(FxBrush brush, float since, float partialTick) {
        if (since < -2 || since > told.lasts() + 6 || !(level.getEntity(told.beast()) instanceof BlackTortoise tortoise)) {
            return;
        }
        Vec3 jaws = BlackTortoiseRenderer.jaws(tortoise);
        float strength = Mth.clamp((since + 2) / 4, 0, 1) * Mth.clamp((told.lasts() + 6 - since) / 6, 0, 1);
        float angle = heading + TortoiseFight.swept(Mth.clamp(since, 0, told.lasts()), side);
        for (int i = 0; i < 6; i++) {                                                       // it falls on the ground like a curtain
            float far = 5 + (TortoiseSettings.SWEEP_REACH - 5) * i / 5;
            Vec3 to = at(angle, far, 0.1);
            List<Vec3> stream = IntStream.rangeClosed(0, 8).mapToObj(k -> jaws.lerp(to, k / 8.0).add(0, 1.6 * Mth.sin(k / 8f * Mth.PI), 0)).toList();
            brush.ribbon(Effect.RIBBON, stream, t -> 0.25f + 1.3f * t, i % 2 == 0 ? RIME : DEEP, t -> 0.75f * strength * (1 - 0.35f * t), seed + i);
            brush.ribbon(Effect.BEAM, stream, t -> 0.12f + 0.3f * t, WHITE, t -> 0.6f * strength * (1 - 0.5f * t), seed + i + 9);
            brush.facing(Effect.CUSHION, to.add(0, 0.4, 0), 1.5f + 0.3f * Mth.sin(since + i), WHITE, 0.5f * strength, seed + i);
        }
        brush.facing(Effect.RAYS, jaws, 2.6f, RIME, strength, seed);
    }

    // THE TIDE

    private int waves() {
        return told.lasts() > TortoiseSettings.TIDE_LASTS ? 2 : 1;
    }

    private static float radius(float since) {
        return TortoiseSettings.TIDE_FROM + since * TortoiseSettings.TIDE_SPEED;
    }

    private float way(int wave) {
        return heading + wave * TortoiseSettings.TIDE_TURNS;
    }

    private static float turn(float angle) {
        return Mth.wrapDegrees(angle * Mth.RAD_TO_DEG) * Mth.DEG_TO_RAD;
    }

    private boolean isOpen(float angle, int wave) {
        return Math.abs(turn(angle - way(wave))) < TortoiseSettings.TIDE_GAP || Math.abs(turn(angle - way(wave) - Mth.PI)) < TortoiseSettings.TIDE_GAP;
    }

    private void tide(FxBrush brush, GroundMarks marks, float since, float part, float seen) {
        GroundMarks safe = new GroundMarks(brush.pose(), brush, relief, GOLD, seed + 3);
        for (int i = 0; i < waves(); i++) {
            float old = since - i * TortoiseSettings.TIDE_AGAIN;
            float gone = Mth.clamp((TortoiseSettings.TIDE_LASTS - old) / 8, 0, 1);
            float shows = i == 0 ? seen * gone : Mth.clamp((since + 6) / 8, 0, 1) * gone;
            for (int half = 0; half < 2 && shows > 0; half++) {                             // in gold, where one can stand
                float middle = way(i) + half * Mth.PI;
                float gap = TortoiseSettings.TIDE_GAP;
                safe.line(middle - gap, TortoiseSettings.TIDE_REACH, 0.12f, shows);
                safe.line(middle + gap, TortoiseSettings.TIDE_REACH, 0.12f, shows);
                for (int k = 0; k < 3; k++) {
                    safe.arc(middle - gap, middle + gap, 9 + 6 * k, 0.5f, 0.45f * shows);
                }
                if (old < 0 && i == 0) {
                    marks.arc(middle + gap, middle + Mth.PI - gap, TortoiseSettings.TIDE_FROM + 1.5f * part, 0.35f, seen);
                }
            }
            if (old <= 0 || old > TortoiseSettings.TIDE_LASTS + 6) {
                continue;
            }
            float radius = radius(Math.min(old, TortoiseSettings.TIDE_LASTS));
            float strength = Math.min(1, old / 4) * Mth.clamp((TortoiseSettings.TIDE_LASTS + 6 - old) / 10, 0, 1);
            for (int half = 0; half < 2; half++) {
                wall(brush, marks, way(i) + half * Mth.PI, radius, strength, old);
            }
        }
    }

    /** Half of the wave, from one way through to the other: it leans as it goes. */
    private void wall(FxBrush brush, GroundMarks marks, float middle, float radius, float strength, float old) {
        float from = middle + TortoiseSettings.TIDE_GAP;
        float all = Mth.PI - 2 * TortoiseSettings.TIDE_GAP;
        marks.arc(from, from + all, radius, 0.5f, strength);
        float high = 3.4f * Mth.sin(Mth.clamp(old / 10, 0, 1) * Mth.HALF_PI) * (0.35f + 0.65f * strength);
        for (int k = 0; k < WAVE; k++) {
            float begins = from + all * k / WAVE;
            float wide = all / WAVE * 1.25f;
            for (int layer = 0; layer < 2; layer++) {
                float behind = layer * 0.8f;
                Aura.sheet(Effect.SURF, brush.pose(), brush.buffers(), 6, 5, (u, v, out) -> {
                    float up = v * 0.5f + 0.5f;
                    float angle = begins + wide * (u * 0.5f + 0.5f);
                    float ends = Mth.clamp(Math.min(angle - from, from + all - angle) * radius / 2, 0, 1);
                    float far = radius - behind + 1.5f * up * up;
                    out.set(Mth.cos(angle) * far, relief.height(angle, far) + high * up * (0.55f + 0.45f * ends) * (0.9f + 0.1f * Mth.sin(angle * 9 + old * 0.3f)), Mth.sin(angle) * far);
                    return strength * relief.open(angle, far) * ends;
                }, layer == 0 ? RIME : DEEP, seed + k);
            }
        }
    }

    // ON ITS BACK

    private void shaken(FxBrush brush, float since, float part, float seen) {
        if (since < 0) {
            for (int i = 0; i < TortoiseSettings.STEPS.length; i += 2) {
                double wave = (part * 3 + i * 0.125) % 1;
                brush.flat(Effect.WAVE, told.from().add(0, TortoiseSettings.STANDS + BlackTortoise.top(i) + 0.12, 0), (float) TortoiseSettings.STEPS[i], GOLD, seen * (float) (1 - 0.6 * wave), seed + i);
            }
            return;
        }
        float left = Mth.clamp(1 - since / 14, 0, 1);
        for (int i = 0; i < 3; i++) {
            brush.flat(Effect.WAVE, told.from().add(0, 2.5 + 1.5 * i, 0), 5 + 9 * (1 - left), i == 1 ? WHITE : RIME, left, seed + i);
        }
    }

    private void snap(FxBrush brush, float since, float part, float seen) {
        Vec3 at = told.from().add(0, 0.14, 0);
        float radius = (float) TortoiseSettings.SNAP_RADIUS;
        if (since < 0) {
            brush.flat(Effect.WAVE, at, radius * 1.15f, WHITE, seen, seed);
            brush.flat(Effect.WAVE, at, radius * 1.15f * part, 0xFF9A4A, seen, seed + 1);
            brush.flat(Effect.GLOW, at, radius * 1.2f, 0xFF9A4A, 0.5f * part, seed + 2);
            return;
        }
        float left = Mth.clamp(1 - since / 10, 0, 1);
        brush.flat(Effect.WAVE, at, radius * (2.2f - left), WHITE, left, seed);
        brush.facing(Effect.RAYS, at.add(0, 0.6, 0), 2.6f, RIME, left, seed);
    }
}
