package net.ctd.ctdmod.client.forge.weapon;

import java.util.ArrayList;
import java.util.List;

import org.joml.Matrix4f;
import org.joml.Vector3f;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.math.Axis;

import net.ctd.ctdmod.client.fx.FxBrush;
import net.ctd.ctdmod.client.fx.WorldEffect;
import net.ctd.ctdmod.client.fx.WorldEffects;
import net.ctd.ctdmod.client.vfx.Fissure;
import net.ctd.ctdmod.combat.feat.RippleFeat;
import net.minecraft.core.particles.BlockParticleOption;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.util.Mth;
import net.minecraft.util.RandomSource;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.Vec3;

/** A wave runs in the ground as in water: its blocks jump one circle after the other, and fall back. No block changes. See {@link RippleFeat}. */
final class RippleShock implements WorldEffect {
    /** Ticks a block is in the air, and how high the first ones go, in blocks: the last ones a share of it. */
    private static final float JUMP = 4.5f;
    private static final float HIGH = 1.35f;
    private static final float LEFT = 0.5f;
    /** No two of them go as high: the least, as a share. */
    private static final float UNEVEN = 0.55f;
    /** How far they lean outwards at most, in degrees. */
    private static final float LEANS = 34;
    /** A little smaller than the hole they leave, so as not to flicker with it. */
    private static final float SCALE = 0.98f;
    private static final float LIFT = 0.07f;
    private static final int PUFFS_PER_BLOCK = 5;
    private static final int DUST = 0xCFC4B2;
    private static final float CLEAR = 1.5f;
    private static final float SHAKE_PER_BLOCK = 0.11f;

    /** @param born when the wave passes there, in ticks @param out where outside is, in radians */
    private record Block(Turf turf, float born, float high, float out) {
    }

    private final Level level;
    private final Vec3 middle;
    private final float size;
    private final int rgb;
    private final float runs;
    private final int seed = RandomSource.create().nextInt(64);
    private final List<Block> blocks = new ArrayList<>();
    private int age;

    /** @param size how far it goes, in blocks */
    RippleShock(Level level, Vec3 middle, float size, int rgb) {
        this.level = level;
        this.middle = middle;
        this.size = size;
        this.rgb = rgb;
        runs = size / RippleFeat.SPEED;
        RandomSource random = RandomSource.create(seed);
        for (int x = Mth.floor(middle.x - size); x <= middle.x + size; x++) {
            for (int z = Mth.floor(middle.z - size); z <= middle.z + size; z++) {
                Vec3 off = new Vec3(x + 0.5 - middle.x, 0, z + 0.5 - middle.z);
                float far = (float) off.length();
                Turf turf = far > size ? null : Turf.at(level, new Vec3(x + 0.5, middle.y, z + 0.5));
                if (turf != null) {
                    blocks.add(new Block(turf, far / RippleFeat.SPEED, HIGH * Mth.lerp(far / size, 1, LEFT) * Mth.lerp(random.nextFloat(), UNEVEN, 1), (float) Math.atan2(off.x, off.z)));
                }
            }
        }
        WorldEffects.sound(middle, SoundEvents.MACE_SMASH_GROUND_HEAVY, 0.7f + 0.12f * size, 0.85f - 0.05f * size);
        WorldEffects.sound(middle, SoundEvents.WARDEN_ATTACK_IMPACT, 0.5f + 0.1f * size, 0.6f);
    }

    @Override
    public void tick() {
        for (Block block : blocks) {
            if (block.born >= age && block.born < age + 1) {
                Vec3 at = block.turf.top();
                level.addParticle(new BlockParticleOption(ParticleTypes.BLOCK, block.turf.state()), at.x, at.y + 0.2, at.z, 0.12 * Mth.sin(block.out), 0.3, 0.12 * Mth.cos(block.out));
            }
        }
        age++;
    }

    @Override
    public boolean isOver() {
        return age >= runs + JUMP;
    }

    @Override
    public void render(FxBrush fx, float partialTick) {
        float time = age + partialTick;
        PoseStack pose = fx.pose();
        for (Block block : blocks) {
            float gone = (time - block.born) / JUMP;
            if (gone <= 0 || gone >= 1) {
                continue;
            }
            float up = 4 * gone * (1 - gone);
            Vector3f at = fx.local(block.turf.top());
            pose.pushPose();
            pose.translate(at.x, at.y + block.high * up - 0.5f, at.z);
            pose.mulPose(Axis.YP.rotation(block.out));
            pose.mulPose(Axis.XP.rotationDegrees(LEANS * up));
            pose.mulPose(Axis.YP.rotation(-block.out));
            pose.scale(SCALE, SCALE, SCALE);
            pose.translate(-0.5, -0.5, -0.5);
            Fissure.clod(pose, fx.buffers(), level, block.turf.block(), block.turf.state());
            pose.popPose();
        }
        if (time < runs) {
            front(fx, time / runs);
        }
    }

    /** One thin ring of light on its head, and the dust it pushes. */
    private void front(FxBrush fx, float gone) {
        LightBrush light = new LightBrush(new Matrix4f());
        Vector3f at = fx.local(middle);
        float far = Math.max(0.4f, size * gone);
        float left = 1 - gone * gone;
        light.ground(LightBrush.Light.SHOCK, at.x, at.y + LIFT, at.z, far, rgb, left, seed);
        int puffs = Math.round(PUFFS_PER_BLOCK * size);
        for (int i = 0; i < puffs; i++) {
            float angle = Mth.TWO_PI * i / puffs;
            Vector3f puff = new Vector3f(at).add(Mth.cos(angle) * far, 0.25f + 0.3f * gone, Mth.sin(angle) * far);
            light.facing(LightBrush.Light.SMOKE, puff, 0.45f + 0.35f * gone, 0, DUST, 0.5f * left * light.away(puff, CLEAR), seed + i);
        }
        light.paint();
    }

    @Override
    public float shake(float partialTick) {
        float left = Math.max(0, 1 - (age + partialTick) / (runs + 3));
        return Math.min(0.8f, SHAKE_PER_BLOCK * size) * left * left;
    }

    @Override
    public Vec3 center() {
        return middle;
    }

    @Override
    public double reach() {
        return 40;
    }
}
