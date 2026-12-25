package net.ctd.ctdmod.client.forge.weapon;

import org.joml.Matrix4f;
import org.joml.Vector3f;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.math.Axis;

import net.ctd.ctdmod.client.fx.FxBrush;
import net.ctd.ctdmod.client.fx.WorldEffect;
import net.ctd.ctdmod.client.fx.WorldEffects;
import net.ctd.ctdmod.client.vfx.Fissure;
import net.minecraft.core.BlockPos;
import net.minecraft.core.particles.BlockParticleOption;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.util.Mth;
import net.minecraft.util.RandomSource;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.RenderShape;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.Vec3;

/** Ground that breaks under a blow: it cracks open, a ring of dust runs on it, and pieces of it are thrown up. No block changes. */
public final class QuakeShock implements WorldEffect {
    /** Ticks: to open, all along, and to close. */
    private static final float OPEN = 4;
    private static final int LENGTH = 46;
    private static final float CLOSE = 14;
    private static final float RING = 9;
    private static final float RING_FURTHER = 1.35f;
    private static final float LIFT = 0.06f;
    private static final float ROCKS_PER_BLOCK = 5;
    private static final float ROCK_MIN = 0.12f;
    private static final float ROCK_MAX = 0.34f;
    /** Blocks a tick, and what is lost each tick. */
    private static final float JUMP = 0.42f;
    private static final float FALL = 0.045f;
    private static final float ASIDE = 0.13f;
    private static final float DUST_PER_BLOCK = 14;
    private static final int PUFFS = 14;
    private static final int DUST = 0xCFC4B2;
    private static final float SHAKE_PER_BLOCK = 0.2f;
    private static final float SHAKEN = 9;

    private final Level level;
    private final Vec3 at;
    private final float size;
    private final int rgb;
    private final int glow;
    private final BlockPos under;
    private final BlockState ground;
    private final Fissure cracks;
    private final int seed = RandomSource.create().nextInt(1 << 16);
    private int age;

    /**
     * @param under the block that breaks
     * @param glow  the light at the bottom of the cracks, black for plain ground
     */
    public QuakeShock(Level level, Vec3 at, BlockPos under, float size, int rgb, int glow) {
        this.level = level;
        this.at = at;
        this.under = under;
        this.size = size;
        this.rgb = rgb;
        this.glow = glow;
        ground = level.getBlockState(under);
        cracks = new Fissure(level, at, size, seed);
        WorldEffects.sound(at, SoundEvents.MACE_SMASH_GROUND_HEAVY, 0.9f, 0.75f);
        WorldEffects.sound(at, ground.getSoundType(level, under, null).getBreakSound(), 1, 0.5f);
        dust();
    }

    private void dust() {
        RandomSource random = RandomSource.create(seed);
        int count = Math.round(DUST_PER_BLOCK * size);
        for (int i = 0; i < count; i++) {
            float angle = Mth.TWO_PI * i / count;
            float far = size * (0.15f + 0.6f * random.nextFloat());
            level.addParticle(new BlockParticleOption(ParticleTypes.BLOCK, ground), at.x + Mth.cos(angle) * far, at.y + 0.15, at.z + Mth.sin(angle) * far,
                    Mth.cos(angle) * 0.25, 0.25 + 0.35 * random.nextFloat(), Mth.sin(angle) * 0.25);
        }
    }

    @Override
    public void tick() {
        age++;
    }

    @Override
    public boolean isOver() {
        return age >= LENGTH;
    }

    @Override
    public void render(FxBrush fx, float partialTick) {
        float time = age + partialTick;
        Vector3f middle = fx.local(at);
        float open = Mth.clamp(Math.min(time / OPEN, (LENGTH - time) / CLOSE), 0, 1);
        PoseStack pose = fx.pose();
        pose.pushPose();
        pose.translate(middle.x, middle.y, middle.z);
        cracks.render(pose, fx.buffers(), fx.buffers(), level, glow, 1 - (1 - open) * (1 - open));
        if (ground.getRenderShape() == RenderShape.MODEL) {
            rocks(fx, pose, time);
        }
        pose.popPose();
        if (time < RING) {
            ring(middle, time / RING);
        }
    }

    private void ring(Vector3f middle, float time) {
        LightBrush light = new LightBrush(new Matrix4f());
        float open = 1 - (1 - time) * (1 - time);
        float reach = size * RING_FURTHER * (0.15f + 0.85f * open);
        light.ground(LightBrush.Light.SHOCK, middle.x, middle.y + LIFT, middle.z, reach, rgb, 1 - time * time, seed);
        for (int i = 0; i < PUFFS; i++) {
            float angle = Mth.TWO_PI * i / PUFFS;
            Vector3f puff = new Vector3f(middle).add(Mth.cos(angle) * reach * 0.85f, 0.15f + 0.35f * open, Mth.sin(angle) * reach * 0.85f);
            light.facing(LightBrush.Light.SMOKE, puff, size * (0.14f + 0.14f * open), 0, DUST, 0.55f * (1 - time) * light.away(puff, 1.5f), seed + i);
        }
        light.paint();
    }

    /** Thrown up, each its own way, until they are back in the ground. */
    private void rocks(FxBrush fx, PoseStack pose, float time) {
        RandomSource random = RandomSource.create(seed * 31L);
        int count = Math.round(ROCKS_PER_BLOCK * size);
        for (int i = 0; i < count; i++) {
            float angle = Mth.TWO_PI * (i + random.nextFloat()) / count;
            float from = size * (0.2f + 0.5f * random.nextFloat());
            float jump = JUMP * (0.55f + 0.45f * random.nextFloat());
            float big = Mth.lerp(random.nextFloat() * random.nextFloat(), ROCK_MIN, ROCK_MAX);
            float turn = 14 + 22 * random.nextFloat();
            float y = jump * time - FALL * time * time / 2;
            if (y < -big) {
                continue;
            }
            float far = from + ASIDE * time * (0.5f + random.nextFloat() * 0.5f);
            pose.pushPose();
            pose.translate(Mth.cos(angle) * far, y, Mth.sin(angle) * far);
            pose.mulPose(Axis.YP.rotation(-angle));
            pose.mulPose(Axis.ZP.rotationDegrees(-turn * time));
            pose.scale(big, big, big);
            pose.translate(-0.5, -0.5, -0.5);
            Fissure.clod(pose, fx.buffers(), level, under, ground);
            pose.popPose();
        }
    }

    @Override
    public float shake(float partialTick) {
        float left = Math.max(0, 1 - (age + partialTick) / SHAKEN);
        return Math.min(1, SHAKE_PER_BLOCK * size) * left * left;
    }

    @Override
    public Vec3 center() {
        return at;
    }

    @Override
    public double reach() {
        return 40;
    }
}
