package net.ctd.ctdmod.client.creature;

import com.mojang.blaze3d.vertex.PoseStack;
import java.util.ArrayList;
import java.util.List;
import net.ctd.ctdmod.client.fx.FxBrush;
import net.ctd.ctdmod.client.fx.WorldEffect;
import net.ctd.ctdmod.client.fx.WorldEffects;
import net.ctd.ctdmod.client.vfx.Aura;
import net.ctd.ctdmod.client.vfx.Aura.Effect;
import net.ctd.ctdmod.client.vfx.Blast;
import net.ctd.ctdmod.client.vfx.Fissure;
import net.ctd.ctdmod.client.vfx.Relief;
import net.ctd.ctdmod.client.vfx.Surf;
import net.ctd.ctdmod.herb.guardian.GuardianKind;
import net.ctd.ctdmod.herb.guardian.GuardianPowerPayload;
import net.ctd.ctdmod.herb.guardian.GuardianSettings;
import net.ctd.ctdmod.herb.guardian.HerbGuardian;
import net.minecraft.client.Minecraft;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.util.Mth;
import net.minecraft.util.RandomSource;
import net.minecraft.world.phys.Vec3;
import org.joml.Vector3f;

/** The great blow of a guardian: a light on the ground says where it will fall, then it falls. */
public final class GuardianPowerEffect implements WorldEffect {
    /** Ticks the traces stay after the blow. */
    private static final int FADES = 26;
    private static final float LIFT = 0.08f;
    /** Pieces of a circle of light. */
    private static final int PIECES = 12;
    /** From the middle of the serpent to its jaws. */
    private static final float JAWS = 1.7f;

    private final GuardianPowerPayload power;
    private final GuardianKind kind;
    private final ClientLevel level;
    /** What it is drawn from: the beast, or where the blow falls. */
    private final Vec3 centre;
    private final float heading;
    private final Relief relief;
    private final Fissure cracks;
    private final int seed;
    private int age;

    private GuardianPowerEffect(GuardianPowerPayload power, ClientLevel level) {
        this.power = power;
        this.level = level;
        kind = power.kind();
        boolean there = kind == GuardianKind.WHITE_TIGER || kind == GuardianKind.THUNDER_QILIN;
        centre = there ? power.aim() : power.foot();
        Vec3 way = power.aim().subtract(power.foot());
        heading = (float) Math.atan2(way.z, way.x);
        seed = level.random.nextInt(200);
        relief = new Relief(level, centre, reachOnGround());
        cracks = kind == GuardianKind.WHITE_TIGER ? new Fissure(level, centre, (float) GuardianSettings.LEAP_RADIUS + 0.6f, seed) : null;
    }

    public static void play(GuardianPowerPayload power) {
        ClientLevel level = Minecraft.getInstance().level;
        if (level != null) {
            WorldEffects.add(new GuardianPowerEffect(power, level));
            if (level.getEntity(power.guardian()) instanceof HerbGuardian guardian) {
                guardian.gather();
            }
        }
    }

    private float reachOnGround() {
        return (float) switch (kind) {
            case WHITE_TIGER -> GuardianSettings.LEAP_RADIUS + 1;
            case JADE_SERPENT -> GuardianSettings.BREATH_REACH + 1;
            case FROST_WOLF -> GuardianSettings.HOWL_REACH + 1;
            case THUNDER_QILIN -> GuardianSettings.BOLT_RADIUS + 1;
            case EMBER_LION -> GuardianSettings.ROAR_REACH + 1;
        };
    }

    /** The tiger must still fly there. */
    private int blowAt() {
        return power.before() + (kind == GuardianKind.WHITE_TIGER ? GuardianSettings.LEAP_TICKS : 0);
    }

    /** How long the blow itself lasts. */
    private int lasts() {
        return switch (kind) {
            case WHITE_TIGER, THUNDER_QILIN -> 1;
            default -> kind.lasts();
        };
    }

    @Override
    public void tick() {
        age++;
        int since = age - blowAt();
        if (since == 0) {
            switch (kind) {
                case WHITE_TIGER -> {
                    WorldEffects.sound(centre, SoundEvents.MACE_SMASH_GROUND_HEAVY, 1.6f, 0.7f);
                    WorldEffects.sound(centre, SoundEvents.GENERIC_EXPLODE.value(), 0.7f, 0.8f);
                }
                case JADE_SERPENT -> WorldEffects.sound(centre, SoundEvents.BREEZE_SHOOT, 1.6f, 0.6f);
                case FROST_WOLF -> {
                    WorldEffects.sound(centre, SoundEvents.WOLF_HOWL, 2.5f, 0.75f);
                    WorldEffects.sound(centre, SoundEvents.PLAYER_HURT_FREEZE, 1.4f, 0.6f);
                }
                case THUNDER_QILIN -> {
                    WorldEffects.sound(centre, SoundEvents.LIGHTNING_BOLT_IMPACT, 1.8f, 0.9f);
                    WorldEffects.sound(centre, SoundEvents.LIGHTNING_BOLT_THUNDER, 1.2f, 1.2f);
                }
                case EMBER_LION -> {
                    WorldEffects.sound(centre, SoundEvents.RAVAGER_ROAR, 1.8f, 0.8f);
                    WorldEffects.sound(centre, SoundEvents.BLAZE_SHOOT, 1.6f, 0.6f);
                }
            }
        }
    }

    @Override
    public boolean isOver() {
        return age > blowAt() + lasts() + FADES || Minecraft.getInstance().level != level;
    }

    @Override
    public Vec3 center() {
        return centre;
    }

    @Override
    public double reach() {
        return 48;
    }

    @Override
    public float shake(float partialTick) {
        float since = age + partialTick - blowAt();
        float strength = switch (kind) {
            case WHITE_TIGER -> 0.9f;
            case THUNDER_QILIN -> 0.5f;
            case EMBER_LION -> 0.4f;
            case FROST_WOLF -> 0.25f;
            case JADE_SERPENT -> 0;
        };
        return since < 0 ? 0 : strength * Mth.clamp(1 - since / (lasts() + 8f), 0, 1);
    }

    @Override
    public float flash(float partialTick) {
        float since = age + partialTick - blowAt();
        return kind == GuardianKind.THUNDER_QILIN && since >= 0 ? 0.16f * Mth.clamp(1 - since / 4, 0, 1) : 0;
    }

    // DRAWN

    private int rgb() {
        return switch (kind) {
            case WHITE_TIGER -> 0xFFE2A0;
            case JADE_SERPENT -> 0x46D98A;
            case FROST_WOLF -> 0x9CDCFF;
            case THUNDER_QILIN -> 0xA98CFF;
            case EMBER_LION -> 0xFF7A28;
        };
    }

    private int accent() {
        return switch (kind) {
            case WHITE_TIGER -> 0xFFFFFF;
            case JADE_SERPENT -> 0xB6F26A;
            case FROST_WOLF -> 0xE8FAFF;
            case THUNDER_QILIN -> 0xE6DCFF;
            case EMBER_LION -> 0xFFD070;
        };
    }

    @Override
    public void render(FxBrush brush, float partialTick) {
        float now = age + partialTick;
        float since = now - blowAt();
        PoseStack pose = brush.pose();
        Vec3 local = centre.subtract(brush.camera());
        pose.pushPose();
        pose.translate(local.x, local.y, local.z);
        if (since < 0) {
            warn(pose, brush, now / blowAt());
        } else {
            float after = Mth.clamp((since - lasts()) / FADES, 0, 1);
            switch (kind) {
                case WHITE_TIGER -> landing(pose, brush, since, after);
                case JADE_SERPENT -> breath(pose, brush, since, after);
                case FROST_WOLF -> frost(pose, brush, since, after);
                case THUNDER_QILIN -> bolt(pose, brush, since);
                case EMBER_LION -> furrows(pose, brush, since, after);
            }
        }
        pose.popPose();
        if (now < power.before()) {
            gathering(brush, now / power.before());
        }
    }

    /** The Qi runs to the beast. */
    private void gathering(FxBrush brush, float part) {
        Vec3 heart = power.foot().add(0, kind.height() * 0.75, 0);
        brush.facing(Effect.SWIRL, heart, 2.4f - 0.9f * part, rgb(), 0.75f * part, seed);
        brush.facing(Effect.GLOW, heart, 1 + part, rgb(), 0.35f * part, seed + 1);
        brush.facing(Effect.SPARKS, heart, 1.8f, accent(), part, seed + 2);
        brush.flat(Effect.SWIRL, power.foot().add(0, LIFT, 0), 2.2f, rgb(), 0.6f * part, seed + 3);
    }

    /** Where it will fall: an outline from the start, which fills up until the blow. */
    private void warn(PoseStack pose, FxBrush brush, float part) {
        float seen = Math.min(1, part * 5) * (0.75f + 0.25f * Mth.sin(part * part * 40));
        switch (kind) {
            case WHITE_TIGER, THUNDER_QILIN -> {
                float radius = (float) (kind == GuardianKind.WHITE_TIGER ? GuardianSettings.LEAP_RADIUS : GuardianSettings.BOLT_RADIUS);
                ring(pose, brush, radius, seen);
                ring(pose, brush, radius * part, 0.6f * seen);
                Blast.flat(kind == GuardianKind.WHITE_TIGER ? Effect.GLOW : Effect.THREADS, pose, brush.buffers(), radius * 1.1f, rgb(), 0.6f * part, seed);
            }
            case FROST_WOLF -> {
                ring(pose, brush, (float) GuardianSettings.HOWL_REACH, 0.6f * seen);
                ring(pose, brush, (float) GuardianSettings.HOWL_REACH * (1 - part) + 0.8f, 0.5f * seen);
            }
            case JADE_SERPENT -> {
                float wide = (float) Math.acos(GuardianSettings.BREATH_NARROW);
                float far = (float) GuardianSettings.BREATH_REACH;
                line(pose, brush, -wide, far, 0.10f, seen);
                line(pose, brush, wide, far, 0.10f, seen);
                arc(pose, brush, heading - wide, heading + wide, far, 0.10f, seen);
                arc(pose, brush, heading - wide, heading + wide, far * part, 0.16f, 0.6f * seen);
            }
            case EMBER_LION -> {
                for (int i = -1; i <= 1; i++) {
                    line(pose, brush, -i * GuardianSettings.ROAR_SPREAD, (float) GuardianSettings.ROAR_REACH, 0.12f + 0.5f * part, seen * 0.8f);
                }
            }
        }
    }

    private void ring(PoseStack pose, FxBrush brush, float radius, float strength) {
        arc(pose, brush, 0, Mth.TWO_PI, radius, 0.10f, strength);
    }

    /** A band of light on the ground that follows it, {@code width} on each side. */
    private void arc(PoseStack pose, FxBrush brush, float from, float to, float radius, float width, float strength) {
        if (radius > width && strength > 0.01f) {
            float piece = (to - from) / PIECES;
            boolean closed = to - from >= Mth.TWO_PI;
            for (int i = 0; i < PIECES; i++) {                                              // a beam dies at its end: each runs under the next
                float start = from + piece * i;
                float length = closed || i < PIECES - 1 ? 2 * piece : piece;
                Aura.sheet(Effect.BEAM, pose, brush.buffers(), 2, 6, (u, v, out) ->
                        onGround(start + length * (v * 0.5f + 0.5f), radius + u * width * 2, out, strength * 0.7f), rgb(), seed);
            }
        }
    }

    /** The same, straight away from the centre; {@code turn} from the way it looks. */
    private void line(PoseStack pose, FxBrush brush, float turn, float length, float width, float strength) {
        float angle = heading + turn;
        Aura.sheet(Effect.BEAM, pose, brush.buffers(), 2, 16, (u, v, out) -> {
            float far = 0.8f + (length - 0.8f) * (v * 0.5f + 0.5f);
            float aside = u * width * 2;
            float x = Mth.cos(angle) * far - Mth.sin(angle) * aside;
            float z = Mth.sin(angle) * far + Mth.cos(angle) * aside;
            return onGround((float) Math.atan2(z, x), Mth.sqrt(x * x + z * z), out, strength);
        }, rgb(), seed);
    }

    private float onGround(float angle, float far, Vector3f out, float strength) {
        out.set(Mth.cos(angle) * far, relief.height(angle, far) + LIFT, Mth.sin(angle) * far);
        return strength * relief.open(angle, far);
    }

    private void landing(PoseStack pose, FxBrush brush, float since, float after) {
        float open = Math.min(1, since / 3) * (1 - after * after);
        cracks.render(pose, brush.buffers(), brush.buffers(), level, rgb(), open);
        float blown = Mth.clamp(since / 14, 0, 1);
        float left = (1 - blown) * (1 - blown);
        float radius = (float) GuardianSettings.LEAP_RADIUS;
        Blast.flat(Effect.WAVE, pose, brush.buffers(), radius * (0.5f + 1.2f * (1 - left)), accent(), left, seed);
        Blast.flat(Effect.WAVE, pose, brush.buffers(), radius * (0.3f + 0.9f * (1 - left)), rgb(), left, seed + 1);
        Blast.facing(Effect.RAYS, pose, brush.buffers(), 0.6f, radius * 1.3f, rgb(), left * 0.8f, seed);
        for (int i = 0; i < 14; i++) {                                                      // the dust it throws up
            float angle = Mth.TWO_PI * i / 14 + seed;
            float far = radius * (0.35f + 0.85f * (1 - left));
            Aura.draw(Effect.CLOUD, pose, brush.buffers(), Mth.cos(angle) * far, relief.height(angle, far) + 0.35f + 0.5f * blown, Mth.sin(angle) * far,
                    0.7f + 0.9f * blown, 0, 0xCDBB98, 0.55f * (1 - blown), seed + i);
        }
    }

    private void breath(PoseStack pose, FxBrush brush, float since, float after) {
        RandomSource random = RandomSource.create(seed);
        float wide = (float) Math.acos(GuardianSettings.BREATH_NARROW);
        float far = (float) GuardianSettings.BREATH_REACH;
        float mouth = kind.height() * 1.1f;
        for (int i = 0; i < 64; i++) {                                                      // puffs that come out one after the other
            float born = random.nextFloat() * lasts();
            float aside = (random.nextFloat() * 2 - 1) * wide;
            float quick = 0.75f + 0.45f * random.nextFloat();
            float lived = (since - born) / 16;
            if (lived <= 0 || lived >= 1) {
                continue;
            }
            float reach = (far - JAWS) * quick * (1 - (1 - lived) * (1 - lived));
            float angle = heading + aside;
            float high = Mth.lerp(Math.min(1, reach / 3), mouth, 0.7f) + 0.4f * lived;
            Effect effect = i % 4 == 0 ? Effect.SPARKS : i % 4 == 1 ? Effect.GLOW : i % 4 == 2 ? Effect.MIST : Effect.CLOUD;
            Aura.draw(effect, pose, brush.buffers(), Mth.cos(heading) * JAWS + Mth.cos(angle) * reach, relief.height(angle, reach) + high, Mth.sin(heading) * JAWS + Mth.sin(angle) * reach,
                    0.45f + 1.5f * lived, 0, i % 3 == 0 ? 0xB6F26A : 0x4CF08A, (effect == Effect.GLOW ? 0.35f : 0.85f) * (1 - lived) * relief.open(angle, reach), seed + i);
        }
        Aura.sheet(Effect.MIST, pose, brush.buffers(), 8, 6, (u, v, out) ->                  // what crawls on the ground
                onGround(heading + u * wide, 1 + (far - 1) * Math.min(1, since / 8) * (v * 0.5f + 0.5f), out, 0.7f * (1 - after) * (1 - Math.abs(u * u * u))), rgb(), seed);
    }

    private void frost(PoseStack pose, FxBrush brush, float since, float after) {
        float part = Math.min(1, since / lasts());
        float reach = (float) GuardianSettings.HOWL_REACH * part;
        Surf.render(pose, brush.buffers(), relief, Math.max(0.6f, reach), 0.95f * (1 - after) * (0.5f + 0.5f * part), rgb(), 1 - after, seed);
        for (int piece = 0; piece < 4; piece++) {
            float from = Mth.HALF_PI * piece;
            Aura.sheet(Effect.FROST, pose, brush.buffers(), 10, 6, (u, v, out) ->
                    onGround(from + Mth.HALF_PI * (u * 0.5f + 0.5f), 0.1f + reach * (v * 0.5f + 0.5f), out, 0.9f * (1 - after)), -1 + piece * 0.5f, 0.5f, accent(), seed);
        }
        for (int i = 0; i < 18; i++) {                                                      // cold smoke on the crest
            float angle = Mth.TWO_PI * i / 18 + seed;
            Aura.draw(i % 3 == 0 ? Effect.SPARKS : Effect.MIST, pose, brush.buffers(), Mth.cos(angle) * reach, relief.height(angle, reach) + 0.7f, Mth.sin(angle) * reach,
                    0.8f, 0, i % 2 == 0 ? rgb() : accent(), 0.7f * (1 - after) * relief.open(angle, reach), seed + i);
        }
        if (since < 10) {
            Blast.facing(Effect.WAVE, pose, brush.buffers(), kind.height(), 1 + since * 0.35f, accent(), 1 - since / 10, seed);
        }
    }

    private void bolt(PoseStack pose, FxBrush brush, float since) {
        float left = Mth.clamp(1 - since / 9, 0, 1);
        float radius = (float) GuardianSettings.BOLT_RADIUS;
        if (left > 0) {
            for (int b = 0; b < 3; b++) {                                                   // it is drawn again every two ticks, elsewhere
                RandomSource random = RandomSource.create(seed * 31L + b * 7 + (int) (since / 2) * 101L);
                List<Vector3f> path = new ArrayList<>();
                float x = 0;
                float z = 0;
                for (int i = 0; i <= 14; i++) {
                    path.add(new Vector3f(x, i * (b == 0 ? 1.9f : 0.8f), z));
                    x += (random.nextFloat() - 0.5f) * (b == 0 ? 1.7f : 1.9f);
                    z += (random.nextFloat() - 0.5f) * (b == 0 ? 1.7f : 1.9f);
                }
                float width = b == 0 ? 0.75f : 0.32f;
                Aura.ribbon(Effect.BOLT, pose, brush.buffers(), path, along -> width * (1.1f - 0.4f * along), b == 0 ? accent() : rgb(), along -> left, seed + b);
            }
            Aura.ribbon(Effect.BEAM, pose, brush.buffers(), List.of(new Vector3f(0, 0, 0), new Vector3f(0, 22, 0)), along -> 1.1f, rgb(), along -> 0.8f * left * left, seed);
            Blast.facing(Effect.GLOW, pose, brush.buffers(), 0.6f, 3.2f, accent(), left * left, seed);
            Blast.facing(Effect.THREADS, pose, brush.buffers(), 0.8f, 2.3f, rgb(), left, seed);
        }
        float blown = Mth.clamp(since / 12, 0, 1);
        Blast.flat(Effect.WAVE, pose, brush.buffers(), radius * (0.6f + 1.1f * blown), accent(), (1 - blown) * (1 - blown), seed);
        Blast.flat(Effect.THREADS, pose, brush.buffers(), radius * 1.2f, rgb(), Mth.clamp(1 - since / FADES, 0, 1), seed + 3);
    }

    private void furrows(PoseStack pose, FxBrush brush, float since, float after) {
        float front = (float) GuardianSettings.ROAR_REACH * Math.min(1, since / lasts());
        for (int i = -1; i <= 1; i++) {
            float angle = heading - i * GuardianSettings.ROAR_SPREAD;
            line(pose, brush, -i * GuardianSettings.ROAR_SPREAD, Math.max(1, front), 0.55f, 0.9f * (1 - after));
            for (float far = 1; far < front; far += 0.75f) {
                int n = Math.round(far / 0.75f);
                float behind = Mth.clamp((front - far) / (float) GuardianSettings.ROAR_REACH, 0, 1);
                float size = (0.95f - 0.45f * behind) * (1 - after) * (0.85f + 0.15f * Mth.sin(n * 2.4f + since));
                float aside = 0.28f * Mth.sin(n * 2.1f + i);
                Aura.draw(n % 2 == 0 ? Effect.FIRE : Effect.BLAZE, pose, brush.buffers(), Mth.cos(angle) * far - Mth.sin(angle) * aside,
                        relief.height(angle, far) + size * 0.8f, Mth.sin(angle) * far + Mth.cos(angle) * aside, size, 0,
                        n % 3 == 0 ? accent() : rgb(), relief.open(angle, far) * (1 - after), seed + n * 2);
            }
            if (since < lasts() + 4) {                                                      // a head of fire runs in front
                float size = i == 0 ? 1.7f : 1.25f;
                Aura.draw(Effect.BEAST, pose, brush.buffers(), Mth.cos(angle) * front, relief.height(angle, front) + size * 0.85f, Mth.sin(angle) * front,
                        size, 0.2f, rgb(), relief.open(angle, front) * Mth.clamp((lasts() + 4 - since) / 5, 0, 1), seed + i + 1);
            }
            Aura.draw(Effect.EMBERS, pose, brush.buffers(), Mth.cos(angle) * front * 0.6f, 1.2f, Mth.sin(angle) * front * 0.6f, 2.2f, 0, accent(), 0.8f * (1 - after), seed + 9 + i);
        }
    }
}
