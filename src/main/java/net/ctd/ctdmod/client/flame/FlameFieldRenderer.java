package net.ctd.ctdmod.client.flame;

import java.util.Map;
import java.util.WeakHashMap;

import org.joml.Vector3f;

import com.mojang.blaze3d.vertex.PoseStack;

import net.ctd.ctdmod.alchemy.AlchemyFlame;
import net.ctd.ctdmod.alchemy.flame.FlameAttacks;
import net.ctd.ctdmod.alchemy.flame.FlameField;
import net.ctd.ctdmod.client.vfx.Aura;
import net.ctd.ctdmod.client.vfx.Aura.Effect;
import net.ctd.ctdmod.client.vfx.Fissure;
import net.ctd.ctdmod.client.vfx.GiantLotus;
import net.ctd.ctdmod.client.vfx.LateBuffers;
import net.ctd.ctdmod.client.vfx.Relief;
import net.ctd.ctdmod.client.vfx.Surf;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.culling.Frustum;
import net.minecraft.client.renderer.entity.EntityRenderer;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.client.renderer.texture.TextureAtlas;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.Mth;

/** The attacks that burn on the ground: a ring that spreads, broken ground, a giant lotus or a tide. */
public class FlameFieldRenderer extends EntityRenderer<FlameField> {
    /** Above the ground, so as not to flicker with it. */
    private static final float LIFT = 0.06f;
    /** Blocks of the ring for each of its tongues. */
    private static final float SPACING = 0.75f;
    private static final float TONGUE = 0.75f;
    /** Ticks the cracks take to spread, and to close. */
    private static final float OPEN = 9;
    private static final float CLOSE = 14;

    /** Height of the waves of a tide at full power, in blocks. */
    private static final float WAVE_HEIGHT = 3.2f;
    private static final float WEAKEST = 0.6f;

    /** The ground each tide runs over, found once. */
    private final Map<FlameField, Relief> reliefs = new WeakHashMap<>();
    /** The broken ground of each eruption, found once. */
    private final Map<FlameField, Fissure> fissures = new WeakHashMap<>();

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
            field.attack(FlameAttacks.Eruption.class).ifPresent(eruption -> {
                float open = Mth.clamp(Math.min(age / OPEN, (eruption.duration() - age) / CLOSE), 0, 1);
                fissures.computeIfAbsent(field, f -> new Fissure(f.level(), f.position(), eruption.radius(f.power()), seed))
                        .render(pose, solid, buffers, field.level(), holder.value().color(), 1 - (1 - open) * (1 - open));
            });
            field.attack(FlameAttacks.Bloom.class).ifPresent(bloom -> GiantLotus.render(pose, buffers, bloom.radius(field.power()), bloom.open(age),
                    bloom.burstProgress(age), holder.value().color(), FlamePainter.accent(holder.value()), seed));
            field.attack(FlameAttacks.Tide.class).ifPresent(tide -> tide(tide, field, holder.value(), age, pose, buffers, seed));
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

    private void tide(FlameAttacks.Tide tide, FlameField field, AlchemyFlame flame, float age, PoseStack pose, MultiBufferSource buffers, int seed) {
        Relief relief = reliefs.computeIfAbsent(field, f -> new Relief(f.level(), f.position(), tide.radius(f.power()) + WAVE_HEIGHT));
        for (int wave = tide.waves() - 1; wave >= 0; wave--) {                 // the nearest to the centre first
            float progress = tide.progress(wave, age);
            if (progress > 0 && progress < 1) {
                float swell = Mth.sin(Mth.PI * (float) Math.pow(progress, 0.6));             // rises fast, sinks slowly
                float fade = Math.min(1, (1 - progress) * 4);
                Surf.render(pose, buffers, relief, tide.reach(progress, field.power()), WAVE_HEIGHT * Mth.lerp(field.power(), WEAKEST, 1) * swell,
                        flame.color(), fade, seed + wave * 40);
            }
        }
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
