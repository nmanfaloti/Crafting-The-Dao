package net.ctd.ctdmod.client.flame;

import java.util.List;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.math.Axis;

import net.ctd.ctdmod.alchemy.AlchemyFlame;
import net.ctd.ctdmod.alchemy.flame.FlameAttacks;
import net.ctd.ctdmod.alchemy.flame.FlameSpirit;
import net.ctd.ctdmod.client.vfx.Aura;
import net.ctd.ctdmod.client.vfx.Aura.Effect;
import net.ctd.ctdmod.client.vfx.LateBuffers;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.entity.EntityRenderer;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.client.renderer.texture.TextureAtlas;
import net.minecraft.core.BlockPos;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.Mth;
import net.minecraft.world.phys.Vec3;

/** The butterflies and the beasts of fire. */
public class FlameSpiritRenderer extends EntityRenderer<FlameSpirit> {
    /** Ticks they take to grow out of the fire, and to die down. */
    private static final float GROW = 6;
    private static final float FADE = 10;
    private static final float WEAKEST = 0.75f;
    private static final float BUTTERFLY = 0.32f;
    private static final float BEAST = 0.85f;
    /** Radians of gallop for each tick at full speed. */
    private static final float STRIDE = 0.75f;
    private static final int EYES = 0xFFE9A0;

    public FlameSpiritRenderer(EntityRendererProvider.Context context) {
        super(context);
    }

    @Override
    public void render(FlameSpirit spirit, float yaw, float partialTick, PoseStack pose, MultiBufferSource solid, int light) {
        AlchemyFlame flame = spirit.flame().map(holder -> holder.value()).orElse(null);
        FlameAttacks.Spirits attack = spirit.attack(FlameAttacks.Spirits.class).orElse(null);
        if (flame == null || attack == null) {
            return;
        }
        float age = spirit.tickCount + partialTick;
        float life = Mth.clamp(Math.min(age / GROW, (attack.duration() - age) / FADE), 0, 1);
        float size = Mth.lerp(spirit.power(), WEAKEST, 1) * life;
        if (size < 0.02f) {
            return;
        }
        MultiBufferSource buffers = LateBuffers.get();
        int seed = spirit.getId() & 0x7F;
        switch (spirit.kind()) {
            case BUTTERFLY -> butterfly(spirit, flame, size * BUTTERFLY, pose, buffers, seed);
            case BEAST -> beast(spirit, flame, size * BEAST, age, partialTick, pose, buffers, seed);
        }
    }

    private static void butterfly(FlameSpirit spirit, AlchemyFlame flame, float size, PoseStack pose, MultiBufferSource buffers, int seed) {
        pose.pushPose();
        pose.translate(0, spirit.getBbHeight() / 2, 0);
        int accent = FlamePainter.accent(flame);
        Aura.draw(Effect.GLOW, pose, buffers, 0, 0, 0, size * 1.8f, 0, flame.color(), 0.45f, seed);
        Aura.draw(Effect.FIRE, pose, buffers, 0, size * 0.45f, 0, size * 1.35f, 0, flame.color(), 0.95f, seed);
        Aura.draw(Effect.BUTTERFLY, pose, buffers, 0, 0, 0, size, size * 0.4f, accent, 1, seed);
        pose.popPose();
    }

    private static void beast(FlameSpirit spirit, AlchemyFlame flame, float size, float age, float partialTick, PoseStack pose,
            MultiBufferSource buffers, int seed) {
        int species = spirit.rank();
        double speed = new Vec3(spirit.getX() - spirit.xo, 0, spirit.getZ() - spirit.zo).length();
        float gallop = (float) Mth.clamp(speed * 3, 0.15, 0.95);
        float heading = Mth.rotLerp(partialTick, spirit.yRotO, spirit.getYRot());
        pose.pushPose();
        pose.mulPose(Axis.YP.rotationDegrees(180 - heading));
        pose.scale(-size, -size, size);                                       // vanilla models are upside down
        pose.translate(0, -1.5, 0);
        FlameBeastModel.render(species, age * STRIDE + spirit.rank(), gallop, pose,
                Aura.skin(Effect.HIDE, buffers, flame.color(), seed), Aura.skin(Effect.EYES, buffers, EYES, seed));
        List<Vec3> mane = FlameBeastModel.mane(species);
        for (int i = 0; i < mane.size(); i++) {
            Vec3 root = mane.get(i);
            float high = i == 0 || i == mane.size() - 1 ? 0.36f : 0.52f;
            Aura.draw(Effect.FIRE, pose, buffers, 0, (float) root.y - high * 0.45f, (float) root.z + 0.05f, high, 0, flame.color(), 1, seed + i * 2);
        }
        Aura.draw(Effect.GLOW, pose, buffers, 0, 0.7f, 0, 1.3f, 0, flame.color(), 0.35f, seed);
        pose.popPose();
    }

    @Override
    protected int getBlockLightLevel(FlameSpirit spirit, BlockPos pos) {
        return 15;
    }

    @Override
    @SuppressWarnings("deprecation")
    public ResourceLocation getTextureLocation(FlameSpirit spirit) {
        return TextureAtlas.LOCATION_BLOCKS;
    }
}
