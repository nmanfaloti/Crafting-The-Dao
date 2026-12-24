package net.ctd.ctdmod.client.flame;

import java.util.ArrayList;
import java.util.List;

import org.joml.Vector3f;

import com.mojang.blaze3d.vertex.PoseStack;

import net.ctd.ctdmod.alchemy.AlchemyFlame;
import net.ctd.ctdmod.alchemy.flame.FlameAttack;
import net.ctd.ctdmod.alchemy.flame.FlameProjectile;
import net.ctd.ctdmod.client.vfx.Aura;
import net.ctd.ctdmod.client.vfx.LateBuffers;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.culling.Frustum;
import net.minecraft.client.renderer.entity.EntityRenderer;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.client.renderer.texture.TextureAtlas;
import net.minecraft.core.BlockPos;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.Mth;
import net.minecraft.world.phys.Vec3;

/** A flame in flight, and the trail of fire behind it. */
public class FlameProjectileRenderer extends EntityRenderer<FlameProjectile> {
    private static final float WEAKEST = 0.6f;
    private static final int TRAIL_POINTS = 8;
    /** Length of the trail, in ticks of flight. */
    private static final float TRAIL_TICKS = 3.5f;

    public FlameProjectileRenderer(EntityRendererProvider.Context context) {
        super(context);
    }

    @Override
    public void render(FlameProjectile thrown, float yaw, float partialTick, PoseStack pose, MultiBufferSource solid, int light) {
        thrown.flame().ifPresent(holder -> {
            AlchemyFlame flame = holder.value();
            float size = flame.carried().flatMap(AlchemyFlame.Carried::attack).map(FlameAttack::size).orElse(0.4f)
                    * Mth.lerp(thrown.power(), WEAKEST, 1);
            float age = thrown.tickCount + partialTick;
            int seed = thrown.getId() & 0x7F;
            MultiBufferSource buffers = LateBuffers.get();
            pose.pushPose();
            pose.translate(0, thrown.getBbHeight() / 2, 0);
            trail(thrown.getDeltaMovement(), Math.min(age, TRAIL_TICKS), size, flame.color(), pose, buffers, seed);
            FlamePainter.gathered(flame, pose, buffers, size, 1, seed);
            pose.popPose();
        });
    }

    private static void trail(Vec3 step, float ticks, float size, int color, PoseStack pose, MultiBufferSource buffers, int seed) {
        if (step.lengthSqr() < 1e-4 || ticks < 0.2f) {
            return;
        }
        List<Vector3f> points = new ArrayList<>(TRAIL_POINTS);
        for (int i = 0; i < TRAIL_POINTS; i++) {
            points.add(step.scale(-ticks * i / (TRAIL_POINTS - 1)).toVector3f());
        }
        Aura.ribbon(Aura.Effect.RIBBON, pose, buffers, points, along -> size * 0.8f * (1 - along), color, along -> 0.9f * (1 - along), seed);
    }

    @Override
    public boolean shouldRender(FlameProjectile thrown, Frustum frustum, double x, double y, double z) {
        return true;                                                  // its light and its trail reach out of its box
    }

    @Override
    protected int getBlockLightLevel(FlameProjectile thrown, BlockPos pos) {
        return 15;
    }

    @Override
    @SuppressWarnings("deprecation")
    public ResourceLocation getTextureLocation(FlameProjectile thrown) {
        return TextureAtlas.LOCATION_BLOCKS;
    }
}
