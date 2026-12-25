package net.ctd.ctdmod.client.forge.weapon;

import org.joml.Matrix4f;
import org.joml.Vector3f;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.math.Axis;

import net.ctd.ctdmod.client.fx.FxBrush;
import net.ctd.ctdmod.client.fx.WorldEffects;
import net.ctd.ctdmod.client.vfx.Fissure;
import net.minecraft.core.BlockPos;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.util.Mth;
import net.minecraft.util.RandomSource;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.level.block.RenderShape;
import net.minecraft.world.level.block.state.BlockState;

/** The weight of a mountain around someone: stones of the ground hang around them, more and faster at each blow they take, over a circle of gold. */
final class MountainAura extends BoonLight {
    private static final int GOLD = 0xFF9A2E;
    private static final int STONES = 6;
    private static final int STONES_EACH = 3;
    private static final float NEAR = 1.6f;
    private static final float SMALL = 0.16f;
    private static final float BIG = 0.38f;
    private static final float TURNS = 0.045f;
    private static final float FASTER = 0.03f;
    /** Ticks a blow is felt for. */
    private static final float FELT = 8;
    private static final float CIRCLE = 1.9f;
    private static final float WALL = 1.1f;
    private static final float CLEAR = 1;

    private final BlockState ground;
    private final BlockPos under;
    private int struck = -100;
    private float turned;

    MountainAura(LivingEntity body) {
        super(body);
        under = body.getOnPos();
        ground = body.level().getBlockState(under);
        WorldEffects.sound(body.position(), SoundEvents.DEEPSLATE_BREAK, 1.2f, 0.5f);
    }

    @Override
    protected void grows() {
        struck = age;
        WorldEffects.sound(body.position(), SoundEvents.ANVIL_LAND, 0.35f, 0.5f + 0.1f * charge);
        WorldEffects.sound(body.position(), SoundEvents.STONE_BREAK, 1.2f, 0.6f);
    }

    @Override
    public void tick() {
        super.tick();
        turned += TURNS + FASTER * charge;
    }

    @Override
    public void render(FxBrush fx, float partialTick) {
        float shown = shown(partialTick);
        float felt = Math.max(0, 1 - (age + partialTick - struck) / FELT);
        Vector3f feet = fx.local(at(partialTick));
        stones(fx, feet, partialTick, shown, felt);
        Matrix4f frame = new Matrix4f().translation(feet);
        LightBrush light = new LightBrush(frame);
        float size = (CIRCLE + 0.12f * charge) * (0.4f + 0.6f * shown);
        light.ground(LightBrush.Light.SIGIL, 0, 0.05f, 0, size, turned * 0.4f, GOLD, shown * Math.min(1, 0.55f + 0.09f * charge + felt), 2);
        light.wall(size, WALL * (0.6f + 0.25f * charge + felt), GOLD, shown * (0.16f + 0.07f * charge + 0.4f * felt), 5);
        if (felt > 0) {
            light.ground(LightBrush.Light.SHOCK, 0, 0.07f, 0, 4.5f * (1 - felt * felt) + 1, GOLD, felt, struck);
        }
        light.paint();
    }

    private void stones(FxBrush fx, Vector3f feet, float partialTick, float shown, float felt) {
        if (ground.getRenderShape() != RenderShape.MODEL) {
            return;
        }
        RandomSource random = RandomSource.create(body.getId());
        PoseStack pose = fx.pose();
        int count = STONES + STONES_EACH * charge;
        float turn = turned + partialTick * (TURNS + FASTER * charge);
        for (int i = 0; i < count; i++) {
            float angle = i * 2.4f + turn * (0.7f + 0.6f * random.nextFloat());
            float far = NEAR + 0.7f * random.nextFloat() + 0.5f * felt;
            float high = 0.2f + 2 * random.nextFloat() * shown + 0.1f * Mth.sin((age + partialTick) * 0.1f + i);
            float big = Mth.lerp(random.nextFloat() * random.nextFloat(), SMALL, BIG) * shown;
            Vector3f at = new Vector3f(feet).add(far * Mth.cos(angle), high, far * Mth.sin(angle));
            if (at.length() < CLEAR) {
                continue;                                                               // not before the eyes
            }
            pose.pushPose();
            pose.translate(at.x, at.y, at.z);
            pose.mulPose(Axis.YP.rotation(-angle * 1.3f));
            pose.mulPose(Axis.ZP.rotation(angle + i));
            pose.scale(big, big, big);
            pose.translate(-0.5, -0.5, -0.5);
            Fissure.clod(pose, fx.buffers(), body.level(), under, ground);
            pose.popPose();
        }
    }

    @Override
    public float shake(float partialTick) {
        return 0.35f * Math.max(0, 1 - (age + partialTick - struck) / FELT);
    }
}
