package net.ctd.ctdmod.client.season.beast;

import com.mojang.blaze3d.vertex.PoseStack;
import java.util.List;
import java.util.stream.IntStream;
import net.ctd.ctdmod.client.creature.GroundMarks;
import net.ctd.ctdmod.client.fx.FxBrush;
import net.ctd.ctdmod.client.fx.WorldEffect;
import net.ctd.ctdmod.client.fx.WorldEffects;
import net.ctd.ctdmod.client.vfx.Aura.Effect;
import net.ctd.ctdmod.client.vfx.Relief;
import net.ctd.ctdmod.season.beast.BeastArtPayload;
import net.ctd.ctdmod.season.beast.TigerSettings;
import net.ctd.ctdmod.season.beast.WhiteTiger;
import net.minecraft.client.Minecraft;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.client.renderer.LightTexture;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.core.BlockPos;
import net.minecraft.core.particles.BlockParticleOption;
import net.minecraft.core.particles.ParticleOptions;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.util.Mth;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.Vec3;

/** The arts of the White Tiger: its leap, its claws, the blades that fall, and its armour that breaks. */
public final class TigerArtEffect implements WorldEffect {
    private static final int WHITE = 0xF4F7FF;
    private static final int STEEL = 0xA9C4E6;
    private static final int GOLD = 0xFFD070;
    private static final int FADES = 16;
    /** A blade is seen for the last ticks of its fall, from this high. */
    private static final float FALLS = 7;
    private static final float FROM = 34;
    private static final int ARC = 10;

    private final BeastArtPayload told;
    private final ClientLevel level;
    private final Relief relief;
    private final float heading;
    private final float length;
    private final int seed;
    private int age;
    /** Its leap was cut short. */
    private boolean isBroken;

    TigerArtEffect(BeastArtPayload told, ClientLevel level) {
        this.told = told;
        this.level = level;
        Vec3 way = told.to().subtract(told.from());
        heading = (float) Math.atan2(way.z, way.x);
        length = (float) way.horizontalDistance();
        seed = level.random.nextInt(200);
        relief = new Relief(level, told.from(), switch (told.art()) {
            case CLAWS -> TigerSettings.CLAWS_REACH + 1;
            case POUNCE -> length + (float) TigerSettings.POUNCE_RADIUS + 1;
            default -> 5;
        });
    }

    @Override
    public void tick() {
        age++;
        int since = age - told.before();
        switch (told.art()) {
            case POUNCE -> {
                isBroken |= since > 0 && since < told.lasts() && level.getEntity(told.beast()) instanceof WhiteTiger tiger && !tiger.isArmoured() && tiger.act() == WhiteTiger.Act.LIES;
                if (since == 0) {
                    WorldEffects.sound(told.from(), SoundEvents.BREEZE_JUMP, 3, 0.5f);
                    dust(told.from(), 20, 2);
                } else if (since == told.lasts() && !isBroken) {
                    WorldEffects.sound(told.to(), SoundEvents.GENERIC_EXPLODE.value(), 1.6f, 0.9f);
                    WorldEffects.sound(told.to(), SoundEvents.RAVAGER_STEP, 4, 0.5f);
                    dust(told.to(), 60, TigerSettings.POUNCE_RADIUS);
                }
            }
            case CLAWS -> {
                if (since == 0) {
                    WorldEffects.sound(told.from(), SoundEvents.PLAYER_ATTACK_SWEEP, 3, 0.5f);
                    WorldEffects.sound(told.from(), SoundEvents.TRIDENT_RIPTIDE_2.value(), 1.5f, 1.2f);
                }
                if (since > 0 && since <= told.lasts()) {
                    for (int side = -1; side <= 1; side++) {
                        dust(along(side, since * TigerSettings.CLAWS_SPEED), 4, 0.5);
                    }
                }
            }
            case BLADE -> {
                if (since == 0) {
                    WorldEffects.sound(told.from(), SoundEvents.TRIDENT_HIT_GROUND, 2.5f, 0.6f);
                    WorldEffects.sound(told.from(), SoundEvents.ANVIL_LAND, 0.6f, 1.3f);
                    dust(told.from(), 24, 0.8);
                }
            }
            case BREAK -> {
                if (age == 1) {
                    burst(new BlockParticleOption(ParticleTypes.BLOCK, Blocks.IRON_BLOCK.defaultBlockState()), 90);
                    burst(new BlockParticleOption(ParticleTypes.BLOCK, Blocks.GOLD_BLOCK.defaultBlockState()), 40);
                    burst(ParticleTypes.CRIT, 30);
                }
            }
            default -> {
            }
        }
    }

    private void burst(ParticleOptions what, int count) {
        for (int i = 0; i < count; i++) {
            level.addParticle(what, told.from().x + level.random.nextGaussian(), told.from().y + 2.5 + level.random.nextGaussian(), told.from().z + level.random.nextGaussian(),
                    level.random.nextGaussian() * 0.4, 0.3 + level.random.nextDouble() * 0.5, level.random.nextGaussian() * 0.4);
        }
    }

    private void dust(Vec3 at, int count, double wide) {
        BlockState ground = level.getBlockState(BlockPos.containing(at.x, at.y - 0.3, at.z));
        if (ground.isAir()) {
            return;
        }
        for (int i = 0; i < count; i++) {
            double angle = level.random.nextDouble() * Mth.TWO_PI;
            double far = wide * Math.sqrt(level.random.nextDouble());
            level.addParticle(new BlockParticleOption(ParticleTypes.BLOCK, ground), at.x + Math.cos(angle) * far, at.y + 0.2, at.z + Math.sin(angle) * far,
                    Math.cos(angle) * 0.25, 0.3, Math.sin(angle) * 0.25);
        }
    }

    /** On the ground, that far along one of the three gashes. */
    private Vec3 along(int side, float far) {
        float angle = heading - side * TigerSettings.CLAWS_APART;
        return told.from().add(Math.cos(angle) * far, relief.height(angle, far), Math.sin(angle) * far);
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
            case BLADE -> since < 0 ? 0 : 0.2f * Mth.clamp(1 - since / 8, 0, 1);
            case POUNCE -> since < told.lasts() || isBroken ? 0 : 0.6f * Mth.clamp(1 - (since - told.lasts()) / 14, 0, 1);
            case CLAWS -> since < 0 ? 0 : 0.25f * Mth.clamp(1 - since / 10, 0, 1);
            case BREAK -> 0.7f * Mth.clamp(1 - since / 20, 0, 1);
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
        GroundMarks marks = new GroundMarks(pose, brush, relief, STEEL, seed);
        switch (told.art()) {
            case POUNCE -> {
                if (since < 0) {
                    float wide = (float) TigerSettings.BLADE_STOPS;                         // a blade between these lines stops it
                    marks.beside(heading, -wide, length, 0.1f, 0.8f * seen);
                    marks.beside(heading, wide, length, 0.1f, 0.8f * seen);
                    marks.line(heading, Math.max(1, length * part), 0.7f, 0.5f * seen);
                }
            }
            case CLAWS -> {
                for (int side = -1; side <= 1; side++) {
                    float angle = heading - side * TigerSettings.CLAWS_APART;
                    if (since < 0) {
                        marks.beside(angle, (float) -TigerSettings.CLAWS_WIDTH, TigerSettings.CLAWS_REACH, 0.08f, seen);
                        marks.beside(angle, (float) TigerSettings.CLAWS_WIDTH, TigerSettings.CLAWS_REACH, 0.08f, seen);
                        marks.line(angle, Math.max(1, TigerSettings.CLAWS_REACH * part), 0.4f, 0.4f * seen);
                    } else {                                                                // what it cut glows a while
                        float left = Mth.clamp(1 - (since - 4) / (told.lasts() + FADES - 4), 0, 1);
                        marks.line(angle, Math.max(1, Math.min(TigerSettings.CLAWS_REACH, since * TigerSettings.CLAWS_SPEED)), 0.32f, left);
                    }
                }
            }
            case BLADE -> {
                float radius = (float) TigerSettings.BLADE_RADIUS;
                if (since < 0) {
                    marks.ring(radius, seen);
                    marks.ring(radius * part, 0.7f * seen);
                }
                if (since > -FALLS && since < 1) {
                    new TigerPainter(pose, brush.buffers(), LightTexture.FULL_BRIGHT, OverlayTexture.NO_OVERLAY).blade(Math.max(0, FROM * -since / FALLS),
                            TigerBladeRenderer.turn(told.from().x, told.from().z), TigerBladeRenderer.tilt(told.from().x, told.from().z), 1);
                }
            }
            default -> {
            }
        }
        pose.popPose();
        switch (told.art()) {
            case POUNCE -> landing(brush, since, part, seen);
            case CLAWS -> crescents(brush, since);
            case BLADE -> fall(brush, since, part);
            case BREAK -> breaks(brush, now);
            default -> {
            }
        }
    }

    private void landing(FxBrush brush, float since, float part, float seen) {
        Vec3 foot = told.to().add(0, 0.12, 0);
        float radius = (float) TigerSettings.POUNCE_RADIUS;
        if (since < told.lasts()) {
            brush.flat(Effect.WAVE, foot, radius * 1.1f, WHITE, isBroken ? 0 : seen, seed);
            brush.flat(Effect.WAVE, foot, radius * 1.1f * part, GOLD, isBroken ? 0 : seen, seed + 1);
        } else if (!isBroken) {
            float left = Mth.clamp(1 - (since - told.lasts()) / FADES, 0, 1);
            brush.flat(Effect.WAVE, foot, radius * (2.4f - 1.4f * left * left), WHITE, left, seed);
            brush.flat(Effect.WAVE, foot.add(0, 0.4, 0), radius * (1.8f - 0.8f * left), STEEL, left, seed + 1);
            brush.facing(Effect.RAYS, foot.add(0, 1, 0), 5, GOLD, left * left, seed + 2);
        }
    }

    /** Three blades of light that stand on the ground as they run. */
    private void crescents(FxBrush brush, float since) {
        if (since <= 0 || since > told.lasts() + 4) {
            return;
        }
        float far = Math.min(TigerSettings.CLAWS_REACH, since * TigerSettings.CLAWS_SPEED);
        float strength = Math.min(1, since / 2) * Mth.clamp((told.lasts() + 4 - since) / 5, 0, 1);
        for (int side = -1; side <= 1; side++) {
            float angle = heading - side * TigerSettings.CLAWS_APART;
            Vec3 at = along(side, far);
            Vec3 ahead = new Vec3(Math.cos(angle), 0, Math.sin(angle));
            List<Vec3> arc = IntStream.rangeClosed(0, ARC).mapToObj(i -> {
                double t = i / (double) ARC;
                return at.add(ahead.scale(1.5 * Math.sin(t * Math.PI) - 2.6 * t)).add(0, 3.6 * t, 0);
            }).toList();
            brush.ribbon(Effect.RIBBON, arc, t -> 0.9f * Mth.sin(t * Mth.PI) + 0.05f, STEEL, t -> strength, seed + side);
            brush.ribbon(Effect.BEAM, arc, t -> 0.42f * Mth.sin(t * Mth.PI) + 0.02f, WHITE, t -> strength, seed + side + 5);
            brush.facing(Effect.GLOW, at.add(0, 1.2, 0), 2, STEEL, 0.4f * strength, seed);
        }
    }

    private void fall(FxBrush brush, float since, float part) {
        Vec3 foot = told.from().add(0, 0.1, 0);
        float radius = (float) TigerSettings.BLADE_RADIUS;
        if (since < 0) {
            brush.flat(Effect.SWIRL, foot, radius, STEEL, 0.7f * part, seed);
            if (since > -FALLS) {
                brush.beam(foot.add(0, FROM * -since / FALLS + 3, 0), 12, 0.5f, WHITE, 0.9f, seed);
            }
            return;
        }
        float left = Mth.clamp(1 - since / 12, 0, 1);
        brush.flat(Effect.WAVE, foot, radius * (2 - left), WHITE, left, seed);
        brush.facing(Effect.RAYS, foot.add(0, 1.4, 0), 3, STEEL, left, seed + 1);
    }

    private void breaks(FxBrush brush, float now) {
        Vec3 heart = told.from().add(0, 2.6, 0);
        float left = Mth.clamp(1 - now / 18, 0, 1);
        brush.facing(Effect.RAYS, heart, 5 + 6 * (1 - left), GOLD, left, seed);
        brush.facing(Effect.WAVE, heart, 2 + 9 * (1 - left), WHITE, left, seed + 1);
        brush.flat(Effect.WAVE, told.from().add(0, 0.15, 0), 3 + 9 * (1 - left), GOLD, left, seed + 2);
        float lies = Math.min(1, now / 10) * Mth.clamp((told.lasts() - now) / 14, 0, 1);           // it is time to strike
        brush.flat(Effect.SWIRL, told.from().add(0, 0.12, 0), 6, GOLD, 0.7f * lies, seed + 3);
        for (int i = 0; i < 5; i++) {
            double turn = now * 0.12 + i * Mth.TWO_PI / 5;
            brush.facing(Effect.SPARKS, told.from().add(3 * Math.cos(turn), 5 + 0.3 * Math.sin(now * 0.2 + i), 3 * Math.sin(turn)), 0.8f, GOLD, lies, seed + i);
        }
    }
}
