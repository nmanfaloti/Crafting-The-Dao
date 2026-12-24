package net.ctd.ctdmod.client.flame.field;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.WeakHashMap;

import org.joml.Vector3f;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.math.Axis;

import net.ctd.ctdmod.alchemy.flame.FlameField;
import net.ctd.ctdmod.alchemy.flame.LifeTree;
import net.ctd.ctdmod.alchemy.flame.Rooted;
import net.ctd.ctdmod.client.vfx.Aura.Effect;
import net.ctd.ctdmod.client.vfx.Aura;
import net.ctd.ctdmod.client.vfx.Blast;
import net.ctd.ctdmod.client.vfx.Relief;
import net.ctd.ctdmod.client.vfx.Spirit.Matter;
import net.ctd.ctdmod.client.vfx.Spirit.Shape;
import net.ctd.ctdmod.client.vfx.Spirit;
import net.ctd.ctdmod.core.definition.CTDMobEffects;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.phys.Vec3;

/** The tree of green fire, its roots that run over the ground and coil round the enemies, and its petals. */
public final class TreePainter implements FieldPainter<LifeTree> {
    /** Height of the model, and that of the tree compared to the radius of the attack. */
    private static final float MODEL = 9.2f;
    private static final float TALL = 0.95f;
    private static final int ROOTS = 11;
    private static final int ROOT_POINTS = 22;
    private static final int COIL_POINTS = 22;
    private static final int PETALS = 34;
    /** Nearer to the eye than this, in blocks, a petal would hide the view. */
    private static final float CLEAR = 3.5f;
    private static final int PINK = 0xFFB3CE;

    private final Map<FlameField, Relief> reliefs = new WeakHashMap<>();

    @Override
    public void paint(LifeTree attack, Scene scene) {
        float radius = attack.radius() * scene.size();
        Relief relief = reliefs.computeIfAbsent(scene.field(), field -> new Relief(field.level(), field.position(), radius));
        float age = scene.age();
        float grown = Ease.ramp(age, 0, attack.grow());
        float left = 1 - Ease.ramp(age, attack.duration() - LifeTree.FADE, attack.duration());
        float high = radius * TALL;
        float scale = high / MODEL * (0.35f + 0.65f * grown);
        PoseStack pose = scene.pose();
        float beat = Math.max(0, Mth.sin(Mth.TWO_PI * age / attack.interval()));

        Blast.flat(Effect.GLOW, pose, scene.buffers(), radius * 1.1f, scene.rgb(), 0.45f * grown * left, scene.seed());
        for (int i = 0; i < ROOTS; i++) {
            root(relief, i, radius, Ease.ramp(age, 2, attack.grow() * 1.2f), scale, left, scene);
        }
        coils(radius, left, scene);
        pose.pushPose();
        pose.mulPose(Axis.YP.rotationDegrees(-scene.field().getYRot()));
        pose.scale(scale * (0.7f + 0.3f * grown), scale, scale * (0.7f + 0.3f * grown));
        Spirit.render(Shape.TREE, Matter.WOOD, pose, scene.buffers(), scene.rgb(), Math.min(1, grown * 1.6f) * left);
        Spirit.render(Shape.LEAVES, false, Matter.LEAF, pose, scene.buffers(), scene.accent(), Ease.ramp(age, attack.grow() * 0.55f, attack.grow() * 1.25f) * left, (point, normal) -> {
            float gust = Mth.sin(age * 0.07f + point.x * 0.5f + point.z * 0.3f);
            point.add(0.12f * gust, 0.06f * Mth.sin(age * 0.11f + point.x), 0.09f * gust);
        });
        pose.popPose();

        float top = high * 0.74f * (0.4f + 0.6f * grown);
        Blast.facing(Effect.GLOW, pose, scene.buffers(), top, high * 0.95f, scene.rgb(), (0.40f + 0.15f * beat) * grown * left, scene.seed());
        Blast.facing(Effect.RAYS, pose, scene.buffers(), top, high * 1.1f, scene.accent(), 0.35f * grown * left, scene.seed());
        for (int i = 0; i < 7; i++) {                                          // fire that licks through the leaves
            float angle = Mth.TWO_PI * i / 7;
            Aura.draw(Effect.FIRE, pose, scene.buffers(), Mth.cos(angle) * high * 0.36f, top + high * 0.12f, Mth.sin(angle) * high * 0.36f, high * 0.24f, 0, scene.rgb(),
                    0.55f * grown * left, scene.seed() + i * 2);
        }
        petals(radius, top, grown * left, scene);
        if (age < attack.grow()) {
            Blast.flat(Effect.WAVE, pose, scene.buffers(), 0.2f, radius * grown, scene.accent(), 1 - grown, scene.seed());
        }
    }

    private static void root(Relief relief, int index, float radius, float grown, float scale, float left, Scene scene) {
        float start = Mth.TWO_PI * (index + 0.5f * scene.chance(index)) / ROOTS;
        float length = radius * (0.72f + 0.26f * scene.chance(index + 10)) * grown;
        float bend = scene.chance(index + 20) * 6;
        List<Vector3f> points = new ArrayList<>(ROOT_POINTS);
        for (int i = 0; i < ROOT_POINTS; i++) {
            float k = (float) i / (ROOT_POINTS - 1);
            float far = 0.8f * scale + length * k;
            float angle = start + 0.30f * Mth.sin(far * 0.55f + bend) * Math.min(1, k * 3) + 0.25f * k;
            if (relief.open(angle, far) < 0.4f) {
                break;
            }
            points.add(new Vector3f(Mth.cos(angle) * far, relief.height(angle, far) + 0.12f + 0.45f * scale * Math.max(0, Mth.sin(far * 0.9f + bend)) * (1 - k), Mth.sin(angle) * far));
        }
        Spirit.tube(Matter.WOOD, scene.pose(), scene.buffers(), points, along -> scale * 0.36f * (1 - along) + 0.05f, scene.rgb(), left);
    }

    /** Vines climb round those the roots hold. */
    private static void coils(float radius, float left, Scene scene) {
        FlameField field = scene.field();
        for (LivingEntity held : field.level().getEntitiesOfClass(LivingEntity.class, field.getBoundingBox().inflate(radius, radius / 2, radius),
                other -> other.isAlive() && (Rooted.isHeld(other) || other.getType().is(CTDMobEffects.IGNORES_SPEED) && other.distanceToSqr(field) < radius * radius))) {
            Vector3f at = held.getPosition(scene.partialTick()).subtract(field.position()).toVector3f();
            float wide = held.getBbWidth() * 0.68f + 0.12f;
            for (int vine = 0; vine < 2; vine++) {
                List<Vector3f> points = new ArrayList<>(COIL_POINTS);
                for (int i = 0; i < COIL_POINTS; i++) {
                    float k = (float) i / (COIL_POINTS - 1);
                    float angle = k * 11 + Mth.PI * vine + held.getId();
                    float far = wide * (1.5f - 0.6f * Math.min(1, k * 4));
                    points.add(new Vector3f(Mth.cos(angle) * far, held.getBbHeight() * 0.95f * k, Mth.sin(angle) * far).add(at));
                }
                Spirit.tube(Matter.WOOD, scene.pose(), scene.buffers(), points, along -> 0.10f * (1.15f - along), scene.rgb(), left);
            }
            Aura.draw(Effect.FIRE, scene.pose(), scene.buffers(), at.x, at.y + held.getBbHeight() * 0.6f, at.z, held.getBbHeight() * 0.75f, 0.3f, scene.rgb(), 0.6f * left, held.getId() & 0x7E);
        }
    }

    /** Petals fall from the leaves; one in three flies to the owner, whom they heal. */
    private static void petals(float radius, float top, float shown, Scene scene) {
        PoseStack pose = scene.pose();
        Entity owner = scene.field().getOwner();
        Vec3 friend = owner == null ? null : owner.getPosition(scene.partialTick()).add(0, 1, 0).subtract(scene.field().position());
        for (int i = 0; i < PETALS; i++) {
            float life = Mth.frac(scene.age() * (0.007f + 0.005f * scene.chance(i)) + scene.chance(i + 100));
            float angle = Mth.TWO_PI * scene.chance(i + 200) + 0.8f * life;
            float far = radius * 0.62f * Mth.sqrt(scene.chance(i + 300)) * (0.6f + 0.6f * life);
            Vec3 at = new Vec3(Mth.cos(angle) * far, top * (1.05 - life) + 0.3, Mth.sin(angle) * far);
            if (friend != null && i % 3 == 0) {
                at = at.lerp(friend, Ease.ramp(life, 0.2f, 0.95f));
            }
            float eye = pose.last().pose().transformPosition(at.toVector3f()).length();
            if (eye < CLEAR * 0.4f) {
                continue;
            }
            pose.pushPose();
            pose.translate(at.x, at.y, at.z);
            pose.mulPose(Axis.YP.rotation(scene.age() * 0.05f + i));
            pose.mulPose(Axis.ZP.rotation(0.9f * Mth.sin(scene.age() * 0.09f + i * 2)));
            float size = (0.42f + 0.25f * scene.chance(i + 400)) * Math.min(1, eye / CLEAR);
            pose.scale(size, size, size);
            Spirit.render(Shape.PETAL, eye > CLEAR * 2, Matter.PETAL, pose, scene.buffers(), PINK, shown * Math.min(1, 8 * life * (1 - life)));
            pose.popPose();
        }
    }
}
