package net.ctd.ctdmod.client.flame;

import java.util.HashMap;
import java.util.Map;
import java.util.WeakHashMap;

import org.joml.Vector3f;

import com.mojang.blaze3d.vertex.PoseStack;

import net.ctd.ctdmod.alchemy.AlchemyFlame;
import net.ctd.ctdmod.alchemy.flame.BlackHole;
import net.ctd.ctdmod.alchemy.flame.DragonStorm;
import net.ctd.ctdmod.alchemy.flame.FallingLotus;
import net.ctd.ctdmod.alchemy.flame.FlameAttacks;
import net.ctd.ctdmod.alchemy.flame.FlameField;
import net.ctd.ctdmod.alchemy.flame.FrostBloom;
import net.ctd.ctdmod.alchemy.flame.LifeTree;
import net.ctd.ctdmod.alchemy.flame.StarRain;
import net.ctd.ctdmod.client.flame.field.BlackHolePainter;
import net.ctd.ctdmod.client.flame.field.FieldPainter.Scene;
import net.ctd.ctdmod.client.flame.field.FieldPainter;
import net.ctd.ctdmod.client.flame.field.FrostPainter;
import net.ctd.ctdmod.client.flame.field.JudgementPainter;
import net.ctd.ctdmod.client.flame.field.StarSkyPainter;
import net.ctd.ctdmod.client.flame.field.StormPainter;
import net.ctd.ctdmod.client.flame.field.TreePainter;
import net.ctd.ctdmod.client.vfx.Aura.Effect;
import net.ctd.ctdmod.client.vfx.Aura;
import net.ctd.ctdmod.client.vfx.Fissure;
import net.ctd.ctdmod.client.vfx.GiantLotus;
import net.ctd.ctdmod.client.vfx.LateBuffers;
import net.ctd.ctdmod.client.vfx.LateScene;
import net.ctd.ctdmod.client.vfx.Relief;
import net.ctd.ctdmod.client.vfx.Surf;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.culling.Frustum;
import net.minecraft.client.renderer.entity.EntityRenderer;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.client.renderer.texture.TextureAtlas;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.Mth;

/** The attacks that burn in a field: each kind has its {@link FieldPainter}. */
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

    private final Map<Class<?>, FieldPainter<?>> painters = new HashMap<>();
    /** The ground each tide runs over, found once. */
    private final Map<FlameField, Relief> reliefs = new WeakHashMap<>();
    /** The broken ground of each eruption, found once. */
    private final Map<FlameField, Fissure> fissures = new WeakHashMap<>();

    public FlameFieldRenderer(EntityRendererProvider.Context context) {
        super(context);
        add(FlameAttacks.Wave.class, (wave, scene) -> ring(wave, scene.flame(), scene.age(), scene.size(), scene.pose(), scene.buffers(), scene.seed()));
        add(FlameAttacks.Eruption.class, this::crack);
        add(FlameAttacks.Bloom.class, (bloom, scene) -> GiantLotus.render(scene.pose(), scene.buffers(), bloom.radius() * scene.size(), bloom.open(scene.age()),
                bloom.burstProgress(scene.age()), scene.rgb(), scene.accent(), scene.seed()));
        add(FlameAttacks.Tide.class, (tide, scene) -> tide(tide, scene.field(), scene.flame(), scene.age(), scene.pose(), scene.buffers(), scene.seed()));
        add(FrostBloom.class, new FrostPainter());
        add(DragonStorm.class, new StormPainter());
        add(StarRain.class, new StarSkyPainter());
        add(LifeTree.class, new TreePainter());
        add(FallingLotus.class, new JudgementPainter());
        add(BlackHole.class, new BlackHolePainter());
    }

    @Override
    public void render(FlameField field, float yaw, float partialTick, PoseStack pose, MultiBufferSource solid, int light) {
        field.flame().ifPresent(holder -> {
            float age = field.tickCount + partialTick;
            int seed = field.getId() & 0x7F;
            field.attack(FlameField.Attack.class).ifPresent(attack -> {
                if (attack instanceof FlameAttacks.Eruption) {               // broken ground hides what is behind it: with the solid things
                    paint(attack, new Scene(field, holder.value(), age, partialTick, pose, solid, LateBuffers.get(), seed));
                } else {
                    LateScene.add(pose, (place, buffers) -> paint(attack, new Scene(field, holder.value(), age, partialTick, place, solid, buffers, seed)));
                }
            });
        });
    }

    @SuppressWarnings("unchecked")
    private <A extends FlameField.Attack> void paint(A attack, Scene scene) {
        FieldPainter<A> painter = (FieldPainter<A>) painters.get(attack.getClass());        // put there with its own kind, see add
        if (painter != null) {
            painter.paint(attack, scene);
        }
    }

    private <A extends FlameField.Attack> void add(Class<A> kind, FieldPainter<A> painter) {
        painters.put(kind, painter);
    }

    private void crack(FlameAttacks.Eruption eruption, Scene scene) {
        float open = Mth.clamp(Math.min(scene.age() / OPEN, (eruption.duration() - scene.age()) / CLOSE), 0, 1);
        fissures.computeIfAbsent(scene.field(), field -> new Fissure(field.level(), field.position(), eruption.radius() * field.size(), scene.seed()))
                .render(scene.pose(), scene.solid(), scene.buffers(), scene.field().level(), scene.rgb(), 1 - (1 - open) * (1 - open));
    }

    private static void ring(FlameAttacks.Wave wave, AlchemyFlame flame, float age, float size, PoseStack pose, MultiBufferSource buffers, int seed) {
        float reach = Math.max(0.4f, wave.reach(age, size));
        float left = 1 - Mth.clamp(age / wave.duration(), 0, 1);
        float strength = Mth.sqrt(left);
        flat(Effect.WAVE, reach * 1.1f, flame.color(), strength, pose, buffers, seed);
        flat(Effect.GLOW, reach * 1.2f, flame.color(), strength * 0.6f, pose, buffers, seed);
        int tongues = Math.max(8, Math.round(Mth.TWO_PI * wave.radius() * size / SPACING));
        for (int i = 0; i < tongues; i++) {
            float angle = Mth.TWO_PI * i / tongues;
            float tongue = TONGUE * (0.75f + 0.25f * Mth.sin(i * 2.4f)) * Mth.lerp(left, 0.55f, 1);
            Aura.draw(Effect.FIRE, pose, buffers, Mth.cos(angle) * reach, tongue * 0.75f, Mth.sin(angle) * reach, tongue, 0, flame.color(), strength,
                    seed + i * 2);
        }
    }

    private void tide(FlameAttacks.Tide tide, FlameField field, AlchemyFlame flame, float age, PoseStack pose, MultiBufferSource buffers, int seed) {
        Relief relief = reliefs.computeIfAbsent(field, f -> new Relief(f.level(), f.position(), tide.radius() * f.size() + WAVE_HEIGHT));
        for (int wave = tide.waves() - 1; wave >= 0; wave--) {                 // the nearest to the centre first
            float progress = tide.progress(wave, age);
            if (progress > 0 && progress < 1) {
                float swell = Mth.sin(Mth.PI * (float) Math.pow(progress, 0.6));             // rises fast, sinks slowly
                float fade = Math.min(1, (1 - progress) * 4);
                Surf.render(pose, buffers, relief, tide.reach(progress, field.size()), WAVE_HEIGHT * field.size() * swell,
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
