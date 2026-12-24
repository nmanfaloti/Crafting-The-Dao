package net.ctd.ctdmod.client.flame;

import org.joml.Vector3f;

import com.mojang.blaze3d.vertex.PoseStack;

import net.ctd.ctdmod.alchemy.AlchemyFlame;
import net.ctd.ctdmod.alchemy.flame.FlameAttacks;
import net.ctd.ctdmod.alchemy.flame.FlameField;
import net.ctd.ctdmod.client.vfx.Aura;
import net.ctd.ctdmod.client.vfx.Aura.Effect;
import net.ctd.ctdmod.client.vfx.LateBuffers;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.culling.Frustum;
import net.minecraft.client.renderer.entity.EntityRenderer;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.client.renderer.texture.TextureAtlas;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.Mth;

/** The attacks that burn on the ground: a ring that spreads, or cracks full of fire. */
public class FlameFieldRenderer extends EntityRenderer<FlameField> {
    /** Above the ground, so as not to flicker with it. */
    private static final float LIFT = 0.06f;
    /** Blocks of the ring for each of its tongues. */
    private static final float SPACING = 0.75f;
    private static final float TONGUE = 0.75f;
    /** Ticks the cracks take to spread, and to close. */
    private static final float OPEN = 7;
    private static final float CLOSE = 14;

    public FlameFieldRenderer(EntityRendererProvider.Context context) {
        super(context);
    }

    @Override
    public void render(FlameField field, float yaw, float partialTick, PoseStack pose, MultiBufferSource solid, int light) {
        field.flame().ifPresent(holder -> {
            float age = field.tickCount + partialTick;
            MultiBufferSource buffers = LateBuffers.get();
            int seed = field.getId() & 0x7F;
            field.attack(FlameAttacks.Wave.class).ifPresent(wave -> ring(wave, holder.value(), age, field.power(), pose, buffers, seed));
            field.attack(FlameAttacks.Eruption.class).ifPresent(eruption -> cracks(eruption, holder.value(), age, field.power(), pose, buffers, seed));
        });
    }

    private static void ring(FlameAttacks.Wave wave, AlchemyFlame flame, float age, float power, PoseStack pose, MultiBufferSource buffers, int seed) {
        float reach = Math.max(0.4f, wave.reach(age, power));
        float left = 1 - Mth.clamp(age / wave.duration(), 0, 1);
        float strength = Mth.sqrt(left);
        flat(Effect.WAVE, reach * 1.1f, flame.color(), strength, pose, buffers, seed);
        flat(Effect.GLOW, reach * 1.2f, flame.color(), strength * 0.6f, pose, buffers, seed);
        int tongues = Math.max(8, Math.round(Mth.TWO_PI * wave.radius(power) / SPACING));
        for (int i = 0; i < tongues; i++) {
            float angle = Mth.TWO_PI * i / tongues;
            float size = TONGUE * (0.75f + 0.25f * Mth.sin(i * 2.4f)) * Mth.lerp(left, 0.55f, 1);
            Aura.draw(Effect.FIRE, pose, buffers, Mth.cos(angle) * reach, size * 0.75f, Mth.sin(angle) * reach, size, 0, flame.color(), strength,
                    seed + i * 2);
        }
    }

    private static void cracks(FlameAttacks.Eruption eruption, AlchemyFlame flame, float age, float power, PoseStack pose,
            MultiBufferSource buffers, int seed) {
        float open = Mth.clamp(age / OPEN, 0, 1);
        float strength = Mth.clamp((eruption.duration() - age) / CLOSE, 0, 1);
        float radius = eruption.radius(power) * (1 - (1 - open) * (1 - open));
        flat(Effect.CRACKS, radius * 1.15f, flame.color(), strength, pose, buffers, seed);
        flat(Effect.GLOW, radius * 1.2f, flame.color(), strength * 0.35f, pose, buffers, seed);
    }

    private static void flat(Effect effect, float size, int rgb, float strength, PoseStack pose, MultiBufferSource buffers, int seed) {
        Aura.drawFixed(effect, pose, buffers, new Vector3f(0, LIFT, 0), new Vector3f(size, 0, 0), new Vector3f(0, 0, size), rgb, strength, seed);
    }

    @Override
    public boolean shouldRender(FlameField field, Frustum frustum, double x, double y, double z) {
        return true;                                                  // it burns far out of its box
    }

    @Override
    @SuppressWarnings("deprecation")
    public ResourceLocation getTextureLocation(FlameField field) {
        return TextureAtlas.LOCATION_BLOCKS;
    }
}
