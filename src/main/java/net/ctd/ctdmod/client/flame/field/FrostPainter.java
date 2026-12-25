package net.ctd.ctdmod.client.flame.field;

import java.util.Map;
import java.util.WeakHashMap;

import org.joml.Vector3f;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.math.Axis;

import net.ctd.ctdmod.alchemy.flame.FlameField;
import net.ctd.ctdmod.alchemy.flame.FrostBloom;
import net.ctd.ctdmod.client.vfx.Aura.Effect;
import net.ctd.ctdmod.client.vfx.Aura;
import net.ctd.ctdmod.client.vfx.Blast;
import net.ctd.ctdmod.client.vfx.Relief;
import net.ctd.ctdmod.client.vfx.Spirit.Matter;
import net.ctd.ctdmod.client.vfx.Spirit.Shape;
import net.ctd.ctdmod.client.vfx.Spirit;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.phys.Vec3;

/** Frost over the ground, enemies held in ice, then a forest of crystals that breaks. */
public final class FrostPainter implements FieldPainter<FrostBloom> {
    private static final int PIECES = 6;
    private static final int ACROSS = 10;
    private static final int ALONG = 14;
    private static final float LIFT = 0.07f;
    /** The bursts of ice: how many rings of them, and blocks between two of a ring. */
    private static final int RINGS = 4;
    private static final float SPACING = 4.2f;
    /** The first ring, compared to the radius: the owner stands in the middle and must see out. */
    private static final float NEAREST = 0.32f;
    /** Height of the tallest, compared to the radius of the attack. */
    private static final float TALL = 0.68f;
    private static final int SHARDS = 5;
    private static final int STEAMS = 14;

    private final Map<FlameField, Relief> reliefs = new WeakHashMap<>();

    @Override
    public void paint(FrostBloom attack, Scene scene) {
        float radius = attack.radius() * scene.size();
        Relief relief = reliefs.computeIfAbsent(scene.field(), field -> new Relief(field.level(), field.position(), radius));
        float age = scene.age();
        float reach = radius * attack.covered(age);
        float since = age - attack.burstAt();
        float left = 1 - Ease.ramp(age, attack.duration() - 10, attack.duration());
        ground(relief, reach, left, scene);
        if (since < 0) {
            prisons(attack, reach, scene);
        }
        for (int i = 0; i < STEAMS; i++) {
            float angle = Mth.TWO_PI * (i + scene.chance(i)) / STEAMS;
            float far = reach * (since < 0 && i % 2 == 0 ? 0.95f : 0.3f + 0.6f * scene.chance(i + 40));
            Aura.draw(Effect.MIST, scene.pose(), scene.buffers(), Mth.cos(angle) * far, relief.height(angle, far) + 0.9f, Mth.sin(angle) * far, 2.2f, 0,
                    scene.accent(), 0.5f * left, scene.seed() + i);
        }
        if (since >= 0) {
            crystals(relief, radius, since, scene);
            float blown = Mth.clamp(since / 16, 0, 1);
            float light = (1 - blown) * (1 - blown);
            Blast.flat(Effect.WAVE, scene.pose(), scene.buffers(), 0.2f, radius * (0.3f + 0.9f * (1 - light)), scene.accent(), light, scene.seed());
            Blast.facing(Effect.GLOW, scene.pose(), scene.buffers(), 2, radius * 1.3f, scene.rgb(), light * 0.8f, scene.seed());
            Blast.facing(Effect.RAYS, scene.pose(), scene.buffers(), 2, radius * (0.8f + blown), scene.accent(), light * 0.7f, scene.seed());
        }
    }

    private static void ground(Relief relief, float reach, float left, Scene scene) {
        for (int piece = 0; piece < PIECES; piece++) {
            // the shader goes round once with u: each piece takes its share of it
            float from = 2f * piece / PIECES - 1;
            Aura.sheet(Effect.RIME, scene.pose(), scene.buffers(), ACROSS, ALONG, (u, v, out) -> {
                float angle = Mth.PI * (from + (u + 1) / PIECES);
                float far = reach * (v * 0.5f + 0.5f);
                out.set(Mth.cos(angle) * far, relief.height(angle, far) + LIFT, Mth.sin(angle) * far);
                return left * relief.open(angle, far);
            }, from, 2f / PIECES, scene.accent(), scene.seed());
        }
    }

    /** Ice grows round those the frost has caught. */
    private static void prisons(FrostBloom attack, float reach, Scene scene) {
        FlameField field = scene.field();
        for (LivingEntity caught : field.level().getEntitiesOfClass(LivingEntity.class, field.getBoundingBox().inflate(reach, reach / 2, reach), LivingEntity::isFullyFrozen)) {
            float size = Math.max(caught.getBbHeight(), caught.getBbWidth());
            float grown = Ease.ramp(scene.age(), 2, attack.spread() + 6);
            Vec3 at = caught.getPosition(scene.partialTick()).subtract(field.position());
            PoseStack pose = scene.pose();
            pose.pushPose();
            pose.translate(at.x, at.y, at.z);
            for (int i = 0; i < SHARDS; i++) {
                float angle = Mth.TWO_PI * i / SHARDS + caught.getId();
                pose.pushPose();
                pose.translate(Mth.cos(angle) * caught.getBbWidth() * 0.55, -0.1, Mth.sin(angle) * caught.getBbWidth() * 0.55);
                pose.mulPose(Axis.YP.rotation(-angle));
                pose.mulPose(Axis.ZP.rotation(0.16f));                                      // leaning over it
                float high = size * grown * (0.85f + 0.35f * scene.chance(i + caught.getId()));
                pose.scale(high * 1.25f, high, high * 1.25f);
                Spirit.render(Shape.SHARD, Matter.ICE, pose, scene.buffers(), scene.rgb(), 1);
                pose.popPose();
            }
            pose.popPose();
        }
    }

    private static void crystals(Relief relief, float radius, float since, Scene scene) {
        PoseStack pose = scene.pose();
        int index = 0;
        for (int ring = 0; ring < RINGS; ring++) {
            float far = radius * Mth.lerp((float) ring / (RINGS - 1), NEAREST, 0.92f);
            int count = Math.max(5, Math.round(Mth.TWO_PI * far / SPACING));
            for (int i = 0; i < count; i++, index++) {
                float angle = Mth.TWO_PI * (i + 0.6f * scene.chance(index)) / count;
                float away = far * (0.88f + 0.2f * scene.chance(index + 50));
                float up = Ease.spring((since - ring * 1.6f) / 5);                        // from the centre outwards
                float gone = Ease.ramp(since, FrostBloom.STAND * 0.62f + ring, FrostBloom.STAND - 2);
                float high = radius * TALL * (1 - 0.20f * ring) * (0.65f + 0.45f * scene.chance(index + 90)) * up;
                Vector3f eye = pose.last().pose().transformPosition(new Vector3f(Mth.cos(angle) * away, 0, Mth.sin(angle) * away));
                high *= Mth.clamp((Mth.sqrt(eye.x * eye.x + eye.z * eye.z) - 1) / (radius * TALL * 0.45f), 0, 1);        // never round the eye
                if (high <= 0.05f || gone >= 1) {
                    continue;
                }
                float open = relief.open(angle, away);
                pose.pushPose();
                pose.translate(Mth.cos(angle) * away, relief.height(angle, away) - 0.15 - gone, Mth.sin(angle) * away);
                pose.mulPose(Axis.YP.rotation(-angle));
                pose.mulPose(Axis.ZP.rotation(-0.10f * ring));                             // leaning outwards
                pose.mulPose(Axis.YP.rotation(scene.chance(index + 20) * Mth.TWO_PI));
                pose.scale(high * 0.8f, high, high * 0.8f);
                Spirit.render(Shape.CRYSTALS, eye.length() > radius * 1.5f, Matter.ICE, pose, scene.buffers(), scene.rgb(), (1 - gone) * open);
                pose.popPose();
                Aura.draw(Effect.FIRE, pose, scene.buffers(), Mth.cos(angle) * away, relief.height(angle, away) + high * 0.55f, Mth.sin(angle) * away, high * 0.7f, 0,
                        scene.accent(), 0.45f * open * Math.max(0, 1 - since / 20), scene.seed() + index * 2);
                if (gone > 0) {
                    Aura.draw(Effect.SPARKS, pose, scene.buffers(), Mth.cos(angle) * away, relief.height(angle, away) + high * 0.5f, Mth.sin(angle) * away,
                            high * (0.5f + 0.5f * gone), 0, 0xFFFFFF, (1 - gone) * open, scene.seed() + index);
                }
            }
        }
    }
}
