package net.ctd.ctdmod.client.season.beast;

import com.mojang.blaze3d.vertex.PoseStack;
import net.ctd.ctdmod.client.creature.GroundMarks;
import net.ctd.ctdmod.client.fx.FxBrush;
import net.ctd.ctdmod.client.fx.WorldEffect;
import net.ctd.ctdmod.client.fx.WorldEffects;
import net.ctd.ctdmod.client.vfx.Aura.Effect;
import net.ctd.ctdmod.client.vfx.Relief;
import net.ctd.ctdmod.core.definition.CTDParticles;
import net.ctd.ctdmod.season.beast.AzureDragon;
import net.ctd.ctdmod.season.beast.BeastArtPayload;
import net.ctd.ctdmod.season.beast.BeastSettings;
import net.ctd.ctdmod.season.beast.DivineBeast;
import net.ctd.ctdmod.season.beast.DivineKind;
import net.ctd.ctdmod.season.beast.DragonSettings;
import net.minecraft.client.Minecraft;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.client.renderer.LevelRenderer;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.core.BlockPos;
import net.minecraft.core.particles.BlockParticleOption;
import net.minecraft.core.particles.ColorParticleOption;
import net.minecraft.core.particles.ParticleOptions;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.util.Mth;
import net.minecraft.util.RandomSource;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.Vec3;

/** An art of the Azure Dragon, or one all the divine beasts have: lights on the ground say where it will fall, then it falls. */
public final class BeastArtEffect implements WorldEffect {
    private static final int GREEN = 0x4FDC9C;
    private static final int MINT = 0xB2FFC4;
    private static final int AZURE = 0x34B8C4;
    private static final int PINK = 0xFFB4D0;
    private static final int GOLD = 0xFFD98A;
    private static final Colors DRAGON = new Colors(GREEN, MINT, AZURE, PINK);
    private static final Colors BIRD = new Colors(0xFF7A2A, 0xFFE08A, 0xE8401C, 0xFFB03C);
    private static final Colors TIGER = new Colors(0xA9C4E6, 0xF4F7FF, 0xFFD070, 0xFFE9B0);
    private static final Colors TORTOISE = new Colors(0x3FA8E0, 0xC8F6FF, 0x2F6FC0, 0xDDF2FF);
    private static final int GOLDEN_LEAF = 0xFFF2B13C;
    private static final int FADES = 14;
    private static final float ROOTS_RISE = 3;

    /** The colours of a beast, for the arts they share. */
    private record Colors(int main, int light, int deep, int soft) {
    }

    private final Colors colors;
    private final BeastArtPayload told;
    private final ClientLevel level;
    private final Relief relief;
    private final float heading;
    private final float length;
    private final int seed;
    private int age;

    private BeastArtEffect(BeastArtPayload told, ClientLevel level) {
        this.told = told;
        colors = switch (told.kind()) {
            case AZURE_DRAGON -> DRAGON;
            case VERMILION_BIRD -> BIRD;
            case WHITE_TIGER -> TIGER;
            case BLACK_TORTOISE -> TORTOISE;
        };
        this.level = level;
        Vec3 way = told.to().subtract(told.from());
        heading = (float) Math.atan2(way.z, way.x);
        length = (float) way.length();
        seed = level.random.nextInt(200);
        relief = new Relief(level, told.from(), switch (told.art()) {
            case DIVE -> length + 1;
            case BREATH -> (float) DragonSettings.BREATH_REACH + 1;
            default -> (float) DragonSettings.ROOTS_RADIUS + 1;
        });
    }

    public static void play(BeastArtPayload told) {
        ClientLevel level = Minecraft.getInstance().level;
        if (level != null) {
            WorldEffects.add(switch (told.art()) {
                case POUNCE, CLAWS, BLADE, BREAK -> new TigerArtEffect(told, level);
                case STOMP, SWEEP, TIDE, SHAKE, SNAP -> new TortoiseArtEffect(told, level);
                case FEATHER, WAVE, BURNING, REBIRTH -> new BirdArtEffect(told, level);
                default -> new BeastArtEffect(told, level);
            });
            if (told.art() == BeastArtPayload.Art.BLESSING) {
                WorldEffects.sound(told.from(), SoundEvents.BEACON_POWER_SELECT, 1.5f, 0.8f);
                WorldEffects.sound(told.from(), SoundEvents.AMETHYST_BLOCK_RESONATE, 2, 0.7f);
            } else if (told.art() == BeastArtPayload.Art.DEFEAT) {
                WorldEffects.sound(told.from(), SoundEvents.BELL_RESONATE, 3, 0.6f);
            }
        }
    }

    @Override
    public void tick() {
        age++;
        int since = age - told.before();
        switch (told.art()) {
            case DIVE -> {
                if (since == 0) {
                    WorldEffects.sound(told.from(), SoundEvents.BREEZE_CHARGE, 3, 0.6f);
                }
            }
            case ROOTS -> {
                if (since == 0) {
                    WorldEffects.sound(told.from(), SoundEvents.MANGROVE_ROOTS_BREAK, 2, 0.5f);
                    WorldEffects.sound(told.from(), SoundEvents.WARDEN_DIG, 0.7f, 1.4f);
                    clods();
                }
            }
            case BREATH -> {
                if (since == 0) {
                    WorldEffects.sound(told.from(), SoundEvents.BREEZE_WIND_CHARGE_BURST.value(), 2, 0.5f);
                }
                if (since >= 0 && since < told.lasts() && since % 8 == 0) {
                    WorldEffects.sound(told.from(), SoundEvents.CHERRY_LEAVES_BREAK, 2.5f, 0.6f);
                    WorldEffects.sound(told.from(), SoundEvents.PHANTOM_FLAP, 2, 0.5f);
                }
            }
            case BLESSING, DEFEAT -> petals();
            default -> {
            }
        }
    }

    private void clods() {
        BlockState ground = level.getBlockState(BlockPos.containing(told.from()).below());
        if (!ground.isAir()) {
            for (int i = 0; i < 40; i++) {
                double angle = level.random.nextDouble() * Mth.TWO_PI;
                double far = level.random.nextDouble() * DragonSettings.ROOTS_RADIUS;
                level.addParticle(new BlockParticleOption(ParticleTypes.BLOCK, ground), told.from().x + Math.cos(angle) * far, told.from().y + 0.2, told.from().z + Math.sin(angle) * far,
                        Math.cos(angle) * 0.2, 0.35, Math.sin(angle) * 0.2);
            }
        }
    }

    /** What falls around each of them. */
    static ParticleOptions falls(DivineKind kind) {
        return switch (kind) {
            case AZURE_DRAGON -> ParticleTypes.CHERRY_LEAVES;
            case VERMILION_BIRD -> ParticleTypes.FLAME;
            case WHITE_TIGER -> ColorParticleOption.create(CTDParticles.LEAF.get(), GOLDEN_LEAF);
            case BLACK_TORTOISE -> ParticleTypes.SNOWFLAKE;
        };
    }

    private void petals() {
        for (int i = 0; i < 3 && age < told.lasts(); i++) {
            double angle = level.random.nextDouble() * Mth.TWO_PI;
            double far = 1 + level.random.nextDouble() * 5;
            level.addParticle(falls(told.kind()), told.from().x + Math.cos(angle) * far, told.from().y + 3 + level.random.nextDouble() * 3, told.from().z + Math.sin(angle) * far, 0, 0, 0);
        }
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
        return since < 0 ? 0 : switch (told.art()) {
            case ROOTS -> 0.35f * Mth.clamp(1 - since / 10, 0, 1);
            case DEFEAT -> 0.5f * Mth.clamp(1 - since / 24, 0, 1);
            case BREATH -> since < told.lasts() ? 0.12f : 0;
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
        GroundMarks marks = new GroundMarks(pose, brush, relief, told.art() == BeastArtPayload.Art.DIVE ? colors.deep : GREEN, seed);
        float part = Math.min(1, now / Math.max(1, told.before()));
        float seen = Math.min(1, part * 5) * (0.75f + 0.25f * Mth.sin(part * part * 40));
        switch (told.art()) {
            case DIVE -> dive(marks, part, seen * Mth.clamp(1 - since / told.lasts(), 0, 1));
            case ROOTS -> {
                if (since < 0) {
                    float radius = (float) DragonSettings.ROOTS_RADIUS;
                    marks.ring(radius, seen);
                    marks.ring(radius * part, 0.7f * seen);
                }
            }
            case BREATH -> {
                if (since < 0) {
                    cone(marks, part, seen);
                }
            }
            default -> {
            }
        }
        if (told.art() == BeastArtPayload.Art.ROOTS && since >= 0) {
            float out = Math.min(Math.min(1, since / ROOTS_RISE), Mth.clamp((told.lasts() + FADES - since) / 10, 0, 1));
            new DragonPainter(pose, brush.buffers(), LevelRenderer.getLightColor(level, BlockPos.containing(told.from()).above()), OverlayTexture.NO_OVERLAY).root(out, seed * 40);
        }
        pose.popPose();
        switch (told.art()) {
            case ROOTS -> {
                if (since >= 0) {
                    float left = Mth.clamp(1 - since / 12, 0, 1);
                    brush.flat(Effect.WAVE, told.from().add(0, 0.1, 0), (float) DragonSettings.ROOTS_RADIUS * (1.8f - 0.9f * left), MINT, left, seed);
                    brush.facing(Effect.CLOUD, told.from().add(0, 0.6, 0), 1.2f + 1.6f * (1 - left), 0xB59A74, 0.6f * left, seed + 1);
                } else {
                    brush.flat(Effect.SWIRL, told.from().add(0, 0.1, 0), (float) DragonSettings.ROOTS_RADIUS, GREEN, 0.8f * part, seed);
                }
            }
            case BREATH -> {
                if (since >= 0) {
                    breath(brush, since, partialTick);
                }
            }
            case BLESSING -> blessing(brush, now);
            case DEFEAT -> defeat(brush, now);
            case DIVE -> {
                if (since >= 0 && level.getEntity(told.beast()) instanceof DivineBeast beast && beast.isRoaring()) {
                    Vec3 head = beast.head(partialTick);
                    brush.facing(Effect.WAVE, head, 3.6f, colors.light, 0.7f, seed);
                    brush.facing(Effect.SWIRL, head, 3, colors.deep, 0.8f, seed + 1);
                }
            }
        }
    }

    /** The strip it will sweep, that fills up towards its end. */
    private void dive(GroundMarks marks, float part, float seen) {
        float wide = (float) BeastSettings.DIVE_WIDTH;
        marks.beside(heading, -wide, length, 0.12f, seen);
        marks.beside(heading, wide, length, 0.12f, seen);
        marks.line(heading, Math.max(1, length * part), wide * 0.5f, 0.55f * seen);
    }

    private void cone(GroundMarks marks, float part, float seen) {
        float wide = (float) DragonSettings.BREATH_WIDE;
        float far = (float) DragonSettings.BREATH_REACH;
        marks.line(heading - wide, far, 0.12f, seen);
        marks.line(heading + wide, far, 0.12f, seen);
        marks.arc(heading - wide, heading + wide, far, 0.12f, seen);
        marks.arc(heading - wide, heading + wide, far * part, 0.18f, 0.6f * seen);
    }

    /** A storm of petals and green light out of its jaws. */
    private void breath(FxBrush brush, float since, float partialTick) {
        RandomSource random = RandomSource.create(seed);
        Vec3 mouth = level.getEntity(told.beast()) instanceof AzureDragon dragon
                ? dragon.head(partialTick).add(dragon.getViewVector(partialTick).scale(2.2)).add(0, -0.4, 0) : told.from().add(0, 3, 0);
        float wide = (float) DragonSettings.BREATH_WIDE;
        for (int i = 0; i < 150; i++) {
            float born = random.nextFloat() * told.lasts();
            float angle = heading + (random.nextFloat() * 2 - 1) * wide;
            float quick = 0.8f + 0.35f * random.nextFloat();
            float high = random.nextFloat() * 2.6f;
            float lived = (since - born) / 18;
            if (lived <= 0 || lived >= 1) {
                continue;
            }
            float reach = (float) DragonSettings.BREATH_REACH * quick * (1 - (1 - lived) * (1 - lived));
            Vec3 end = told.from().add(Math.cos(angle) * reach, relief.height(angle, reach) + 0.4 + high, Math.sin(angle) * reach);
            Vec3 at = mouth.lerp(end, Math.min(1, 0.15 + lived * 1.4)).add(0, 0.3 * Math.sin(lived * 9 + i), 0);
            Effect effect = i % 5 == 0 ? Effect.SPARKS : i % 5 == 1 ? Effect.GLOW : i % 5 == 2 ? Effect.LIFE : Effect.MIST;
            int rgb = i % 4 == 0 ? PINK : i % 4 == 1 ? MINT : i % 4 == 2 ? GREEN : AZURE;
            brush.facing(effect, at, 0.6f + 1.9f * lived, rgb, (effect == Effect.GLOW ? 0.4f : 0.8f) * (1 - lived) * relief.open(angle, reach), seed + i);
        }
        float left = Mth.clamp((told.lasts() + FADES - since) / FADES, 0, 1);
        brush.facing(Effect.RAYS, mouth, 2.2f, MINT, 0.9f * left, seed);
        brush.facing(Effect.GLOW, mouth, 1.6f, 0xF0FFE4, left, seed + 1);
    }

    private void blessing(FxBrush brush, float now) {
        float part = Mth.clamp(now / told.lasts(), 0, 1);
        float strength = Math.min(1, now / 10) * Mth.clamp((told.lasts() + FADES - now) / 30, 0, 1);
        Vec3 foot = told.from().add(0, 0.08, 0);
        brush.beam(told.from(), 26, 1.6f, colors.main, 0.6f * strength, seed);
        brush.beam(told.from(), 18, 0.6f, GOLD, 0.6f * strength, seed + 1);
        brush.flat(Effect.SWIRL, foot, 4.5f, colors.main, strength, seed);
        brush.flat(Effect.PURITY, foot.add(0, 0.05, 0), 2.6f * Math.min(1, now / 20), colors.soft, strength, seed + 1);
        for (int i = 0; i < 3; i++) {
            float wave = (part * 3 + i / 3f) % 1;
            brush.flat(Effect.WAVE, foot.add(0, 0.6 * i, 0), 1 + 6 * wave, colors.light, strength * (1 - wave), seed + 2 + i);
        }
        brush.facing(Effect.SPARKS, told.from().add(0, 1.4, 0), 3.2f, GOLD, strength, seed + 5);
    }

    private void defeat(FxBrush brush, float now) {
        float blown = Mth.clamp(now / 26, 0, 1);
        float left = (1 - blown) * (1 - blown);
        Vec3 at = level.getEntity(told.beast()) instanceof DivineBeast beast ? beast.head(1) : told.from().add(0, 3, 0);
        brush.flat(Effect.WAVE, told.from().add(0, 0.2, 0), 2 + 16 * (1 - left), colors.light, left, seed);
        brush.flat(Effect.WAVE, told.from().add(0, 0.2, 0), 2 + 10 * (1 - left), colors.soft, left, seed + 1);
        brush.facing(Effect.RAYS, at, 5 + 4 * blown, GOLD, left, seed + 2);
        float calm = Mth.clamp((now - 14) / 20, 0, 1) * Mth.clamp((told.lasts() + FADES - now) / 24, 0, 1);
        brush.flat(told.kind() == DivineKind.WHITE_TIGER || told.kind() == DivineKind.BLACK_TORTOISE ? Effect.SWIRL : Effect.PURITY, told.from().add(0, 0.12, 0), 6 * calm, colors.soft, calm, seed + 3);
        brush.facing(Effect.SPARKS, at, 4, colors.light, calm, seed + 4);
    }
}
