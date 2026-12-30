package net.ctd.ctdmod.client.season.seal;

import java.util.ArrayList;
import java.util.List;
import net.ctd.ctdmod.client.fx.FxBrush;
import net.ctd.ctdmod.client.fx.WorldEffect;
import net.ctd.ctdmod.client.fx.WorldEffects;
import net.ctd.ctdmod.client.vfx.Aura.Effect;
import net.ctd.ctdmod.season.beast.DivineKind;
import net.ctd.ctdmod.season.seal.SealPayload;
import net.ctd.ctdmod.season.seal.SealPayload.Act;
import net.ctd.ctdmod.season.seal.SealSettings;
import net.minecraft.client.Minecraft;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.core.particles.DustParticleOptions;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.util.Mth;
import net.minecraft.world.phys.Vec3;

/** The four essences that become one, the birth of the seal, and the season it brings to the world. */
public final class SealEffect implements WorldEffect {
    private static final int GOLD = 0xFFD070;
    private static final int POINTS = 24;
    private static final int BIRTH = 40;
    private static final int TURNING = 70;
    /** The wave of the new season goes this far. */
    private static final float WAVE = 60;
    private static final List<SealEffect> GATHERINGS = new ArrayList<>();

    private final SealPayload told;
    private final ClientLevel level;
    private final int seed;
    private int age;

    private SealEffect(SealPayload told, ClientLevel level) {
        this.told = told;
        this.level = level;
        seed = level.random.nextInt(200);
        age = told.act() == Act.GATHERS ? SealSettings.FORGES - told.lasts() : 0;
    }

    public static void play(SealPayload told) {
        ClientLevel level = Minecraft.getInstance().level;
        if (level == null) {
            return;
        }
        GATHERINGS.removeIf(SealEffect::isOver);
        SealEffect effect = new SealEffect(told, level);
        switch (told.act()) {
            case GATHERS -> {                                               // told again now and then
                if (GATHERINGS.stream().anyMatch(other -> other.told.who() == told.who())) {
                    return;
                }
                GATHERINGS.add(effect);
                effect.sound(SoundEvents.BEACON_ACTIVATE, 1.5f, 0.7f);
            }
            case BORN -> {
                GATHERINGS.clear();
                effect.sound(SoundEvents.LIGHTNING_BOLT_THUNDER, 1.5f, 1.4f);
                effect.sound(SoundEvents.BELL_RESONATE, 2, 0.8f);
                for (DivineKind kind : DivineKind.values()) {
                    effect.burst(kind, 24, 0.35);
                }
            }
            case TURNS -> {
                effect.sound(SoundEvents.BELL_BLOCK, 4, 0.5f);
                effect.sound(SoundEvents.BELL_RESONATE, 4, 0.6f);
                effect.sound(SoundEvents.BEACON_POWER_SELECT, 3, 0.7f);
                effect.burst(told.kind(), 80, 0.6);
            }
            case REFUSES -> {
                for (int i = 0; i < 8; i++) {
                    level.addParticle(ParticleTypes.SMOKE, told.at().x + 0.6 * level.random.nextGaussian(), told.at().y + 1.1, told.at().z + 0.6 * level.random.nextGaussian(), 0, 0.03, 0);
                }
                return;
            }
        }
        WorldEffects.add(effect);
    }

    private void sound(net.minecraft.sounds.SoundEvent sound, float volume, float pitch) {
        WorldEffects.sound(told.at(), sound, volume, pitch);
    }

    private void burst(DivineKind kind, int count, double force) {
        DustParticleOptions dust = new DustParticleOptions(Vec3.fromRGB24(SealSettings.color(kind)).toVector3f(), 1.6f);
        for (int i = 0; i < count; i++) {
            level.addParticle(i % 3 == 0 ? ParticleTypes.END_ROD : dust, told.at().x, told.at().y + 0.5, told.at().z,
                    level.random.nextGaussian() * force * 0.5, level.random.nextDouble() * force * 0.6, level.random.nextGaussian() * force * 0.5);
        }
    }

    @Override
    public void tick() {
        age++;
        if (told.act() == Act.GATHERS && age % 20 == 0) {
            sound(SoundEvents.AMETHYST_BLOCK_RESONATE, 1.5f, 0.6f + age / (float) SealSettings.FORGES);
        }
    }

    @Override
    public boolean isOver() {
        return Minecraft.getInstance().level != level || switch (told.act()) {
            case GATHERS -> age > SealSettings.FORGES || level.getEntity(told.who()) == null || !level.getEntity(told.who()).isNoGravity() && age > 25;
            case BORN -> age > BIRTH;
            default -> age > TURNING;
        };
    }

    @Override
    public Vec3 center() {
        return told.at();
    }

    @Override
    public double reach() {
        return told.act() == Act.TURNS ? 160 : 64;
    }

    @Override
    public float gloom(float partialTick) {
        return switch (told.act()) {
            case GATHERS -> 0.7f * Mth.clamp((age + partialTick) / 60, 0, 1);
            case BORN -> 0.7f * Mth.clamp(1 - (age + partialTick) / BIRTH, 0, 1);
            default -> 0;
        };
    }

    @Override
    public float flash(float partialTick) {
        return told.act() == Act.BORN ? 0.5f * Mth.clamp(1 - (age + partialTick) / 10, 0, 1) : 0;
    }

    @Override
    public float shake(float partialTick) {
        return told.act() == Act.GATHERS ? 0 : 0.4f * Mth.clamp(1 - (age + partialTick) / 18, 0, 1);
    }

    @Override
    public void render(FxBrush brush, float partialTick) {
        float now = age + partialTick;
        switch (told.act()) {
            case GATHERS -> gather(brush, now);
            case BORN -> born(brush, now);
            default -> turns(brush, now);
        }
    }

    /** As the essences do on the server, see SealForging. */
    private static Vec3 place(Vec3 heart, int which, float age) {
        float part = Mth.clamp(age / SealSettings.FORGES, 0, 1);
        float angle = Mth.HALF_PI * which + Mth.TWO_PI * 5 * part * part;
        double far = 1.4 * (1 - part * part);
        return heart.add(Mth.cos(angle) * far, 1.7 * Math.min(1, 2.5 * part) + 0.3, Mth.sin(angle) * far);
    }

    private void gather(FxBrush brush, float now) {
        float part = Mth.clamp(now / SealSettings.FORGES, 0, 1);
        Vec3 ground = told.at().add(0, 0.12, 0);
        brush.flat(Effect.PURITY, ground, 2.6f * Math.min(1, now / 20), GOLD, 0.7f, seed);
        brush.flat(Effect.SWIRL, ground, 3.4f, GOLD, 0.6f * part, seed + 1);
        for (DivineKind kind : DivineKind.values()) {
            int which = kind.ordinal();
            int rgb = SealSettings.color(kind);
            List<Vec3> trail = new ArrayList<>();
            for (int i = 0; i <= POINTS; i++) {
                trail.add(place(told.at(), which, Math.max(0, now - 22 * (1 - i / (float) POINTS))));
            }
            if (now > 3) {
                brush.ribbon(Effect.RIBBON, trail, along -> 0.22f * along, rgb, along -> 0.9f * along, seed + which);
            }
            Vec3 at = trail.getLast();
            brush.facing(Effect.GLOW, at, 0.7f, rgb, 0.6f, seed + which);
            brush.beam(at, 30 * part, 0.12f, rgb, 0.7f * part, seed + which);
        }
        brush.facing(Effect.RAYS, told.at().add(0, 2, 0), 2.6f * part, GOLD, part * part, seed + 2);
    }

    private void born(FxBrush brush, float now) {
        float left = Mth.clamp(1 - now / BIRTH, 0, 1);
        float opens = 1 - left * left;
        Vec3 ground = told.at().add(0, 0.12 - 1.7, 0);
        brush.beam(ground, 60, 1.1f * left, GOLD, left, seed);
        brush.facing(Effect.RAYS, told.at().add(0, 0.3, 0), 4, 0xFFF4D0, left, seed);
        for (DivineKind kind : DivineKind.values()) {
            brush.flat(Effect.WAVE, ground.add(0, 0.05 * kind.ordinal(), 0), 1 + (5 + 2.5f * kind.ordinal()) * opens, SealSettings.color(kind), left, seed + kind.ordinal());
        }
    }

    private void turns(FxBrush brush, float now) {
        int rgb = SealSettings.color(told.kind());
        float left = Mth.clamp(1 - now / TURNING, 0, 1);
        float opens = 1 - left * left;
        Vec3 ground = told.at().add(0, 0.2, 0);
        brush.beam(ground, 120, 1.6f * left, rgb, left, seed);
        brush.beam(ground, 120, 0.4f * left, 0xFFFFFF, left, seed + 1);
        for (int i = 0; i < 3; i++) {
            brush.flat(Effect.WAVE, ground.add(0, 0.6 * i, 0), 2 + WAVE * opens * (1 - 0.22f * i), i == 1 ? 0xFFFFFF : rgb, left, seed + i);
        }
        brush.flat(Effect.SWIRL, ground, 6 * Math.min(1, now / 10), rgb, left, seed + 4);
    }
}
