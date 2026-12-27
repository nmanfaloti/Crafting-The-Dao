package net.ctd.ctdmod.client.forge.weapon;

import java.util.ArrayList;
import java.util.List;

import org.joml.Vector3f;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.math.Axis;

import net.ctd.ctdmod.client.fx.FxBrush;
import net.ctd.ctdmod.client.fx.WorldEffect;
import net.ctd.ctdmod.client.vfx.Fissure;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.particles.BlockParticleOption;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.util.Mth;
import net.minecraft.util.RandomSource;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.RenderShape;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.Vec3;
import net.minecraft.world.phys.shapes.VoxelShape;

/** The ground that something ploughs, a wheel or a blow: pieces of it rise at both sides of its way as it passes, lean outwards, then sink back. No block changes. */
final class Furrow implements WorldEffect {
    /** Blocks between two stones of a side. */
    private static final float EVERY = 0.5f;
    private static final float ASIDE = 0.5f;
    private static final float SMALL = 0.32f;
    private static final float BIG = 0.8f;
    /** Ticks: to rise, to stay, to sink. */
    private static final float RISE = 2.5f;
    private static final int STAY = 26;
    private static final float SINK = 12;
    private static final int DUST = 3;
    /** How far above and below the feet the ground is looked for, in blocks. */
    private static final int STEP = 2;

    /** @param born when it passes there, in ticks */
    private record Stone(Vec3 at, BlockPos block, BlockState ground, float size, float side, float lean, float turn, float born) {
    }

    private final Level level;
    private final Vec3 middle;
    private final float yaw;
    private final int length;
    private final List<Stone> stones = new ArrayList<>();
    private int age;

    /** @param ticks how long it takes to go from one place to the other @param slows whether it does as it goes, as a wheel does */
    Furrow(Level level, Vec3 from, Vec3 to, int ticks, boolean slows) {
        this.level = level;
        middle = from.lerp(to, 0.5);
        length = ticks + STAY + Mth.ceil(SINK);
        Vec3 way = to.subtract(from).multiply(1, 0, 1).normalize();
        yaw = (float) Math.atan2(way.x, way.z);
        Vec3 aside = new Vec3(way.z, 0, -way.x);
        RandomSource random = level.random;
        double far = to.subtract(from).horizontalDistance();
        for (float d = 1; d < far; d += EVERY) {
            float born = ticks * (float) (slows ? Math.asin(d / far) / Mth.HALF_PI : d / far);
            for (int side = -1; side <= 1; side += 2) {
                add(from.add(way.scale(d + random.nextFloat() * EVERY)).add(aside.scale(side * ASIDE * (0.8 + 0.5 * random.nextFloat()))), side, born, random);
            }
        }
    }

    private void add(Vec3 at, float side, float born, RandomSource random) {
        BlockPos column = BlockPos.containing(at);
        for (int dy = 1; dy >= -STEP - 1; dy--) {
            BlockPos pos = column.above(dy);
            BlockState ground = level.getBlockState(pos);
            VoxelShape shape = ground.getCollisionShape(level, pos);
            if (!shape.isEmpty()) {
                if (ground.getRenderShape() == RenderShape.MODEL) {
                    stones.add(new Stone(new Vec3(at.x, pos.getY() + shape.max(Direction.Axis.Y), at.z), pos, ground, Mth.lerp(random.nextFloat() * random.nextFloat(), SMALL, BIG), side,
                            20 + 35 * random.nextFloat(), 90 * random.nextFloat(), born));
                }
                return;
            }
        }
    }

    @Override
    public void tick() {
        for (Stone stone : stones) {
            if (stone.born >= age && stone.born < age + 1) {
                for (int i = 0; i < DUST; i++) {
                    level.addParticle(new BlockParticleOption(ParticleTypes.BLOCK, stone.ground), stone.at.x, stone.at.y + 0.1, stone.at.z,
                            stone.side * 0.15 * Mth.cos(yaw) + 0.1 * level.random.nextGaussian(), 0.3 + 0.2 * level.random.nextFloat(), -stone.side * 0.15 * Mth.sin(yaw) + 0.1 * level.random.nextGaussian());
                }
            }
        }
        age++;
    }

    @Override
    public boolean isOver() {
        return age >= length;
    }

    @Override
    public void render(FxBrush fx, float partialTick) {
        float time = age + partialTick;
        PoseStack pose = fx.pose();
        for (Stone stone : stones) {
            float grown = Mth.clamp((time - stone.born) / RISE, 0, 1);
            float up = grown * (2 - grown) * Mth.clamp((length - time) / SINK, 0, 1);
            if (up <= 0) {
                continue;
            }
            // thrown a little too high, then settled
            float jump = 0.35f * stone.size * Mth.sin(Mth.PI * Mth.clamp((time - stone.born) / (2.4f * RISE), 0, 1));
            Vector3f at = fx.local(stone.at);
            pose.pushPose();
            pose.translate(at.x, at.y + jump - stone.size * (0.75f - 0.55f * up), at.z);
            pose.mulPose(Axis.YP.rotation(yaw));
            pose.mulPose(Axis.ZP.rotationDegrees(-stone.side * stone.lean * up));
            pose.mulPose(Axis.YP.rotationDegrees(stone.turn));
            pose.scale(stone.size, stone.size, stone.size);
            pose.translate(-0.5, -0.5, -0.5);
            Fissure.clod(pose, fx.buffers(), level, stone.block, stone.ground);
            pose.popPose();
        }
    }

    @Override
    public Vec3 center() {
        return middle;
    }

    @Override
    public double reach() {
        return 48;
    }
}
