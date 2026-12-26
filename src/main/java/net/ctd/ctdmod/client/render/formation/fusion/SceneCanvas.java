package net.ctd.ctdmod.client.render.formation.fusion;

import java.util.Optional;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import javax.annotation.Nullable;

import net.ctd.ctdmod.CTDMod;
import net.ctd.ctdmod.client.render.formation.FormationRenderTypes;
import net.ctd.ctdmod.client.render.formation.FormationVertices;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.LightTexture;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.FastColor;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.phys.Vec3;
import org.joml.Vector3f;

/**
 * Where a {@link FusionPainter} draws its light. Its middle is the place of the power.
 *
 * @param eye  of the player, from the middle
 * @param age  ticks since the power began
 * @param seed always the same for one act
 * @param act  what is drawn
 * @param pair  whose power it is, or {@code null} around an entity
 * @param scene the other acts, or {@code null} for what is always there
 */
record SceneCanvas(PoseStack poseStack, MultiBufferSource buffers, Vector3f eye, float age, long seed,
        @Nullable FusionPair pair, FusionAct act, @Nullable FusionScene<?> scene) {
    static final int WHITE = 0xFFFFFF;

    static RenderType glow(String name) {
        return FormationRenderTypes.glow(FormationVertices.formationTexture(
                ResourceLocation.fromNamespaceAndPath(CTDMod.MODID, name)));
    }

    /** To draw pictures around an entity that is drawn now, from its feet. */
    static SceneCanvas around(Entity entity, float partialTick, PoseStack poseStack, MultiBufferSource buffers) {
        Vec3 place = entity.getPosition(partialTick);
        Vec3 camera = Minecraft.getInstance().gameRenderer.getMainCamera().getPosition();
        return new SceneCanvas(poseStack, buffers, camera.subtract(place).toVector3f(), entity.tickCount + partialTick,
                entity.getId(), null, FusionAct.steady(place), null);
    }

    /** Progress, from 0 to 1, of what happens between two moments. */
    float part(float from, float to) {
        return Mth.clamp((age - from) / (to - from), 0, 1);
    }

    /** From 1 to 0 in the last ticks of the act. */
    float fade(float ticks) {
        return Mth.clamp((act.end() - act.start() - age) / ticks, 0, 1);
    }

    /** Where a place of the world is, from the middle. */
    Vector3f at(Vec3 place) {
        return place.subtract(act.place()).toVector3f();
    }

    /** The last act of a kind that is not over. */
    Optional<FusionAct> latest(int kind) {
        return scene == null ? Optional.empty() : scene.latest(kind, act.start() + (long) age);
    }

    /** How old another act is. */
    float ageOf(FusionAct other) {
        return act.start() + age - other.start();
    }

    /** A number between 0 and 1, always the same for the same index. */
    float chance(int index) {
        long mixed = (seed + index * 0x9E3779B97F4A7C15L) * 0xBF58476D1CE4E5B9L;
        mixed = (mixed ^ mixed >>> 31) * 0x94D049BB133111EBL;
        return (mixed >>> 40) / (float) (1 << 24);
    }

    /** A picture lying flat, its middle over the one of the scene. */
    void flat(RenderType type, float height, float radius, float turn, int color, float alpha) {
        if (alpha <= 0) {
            return;
        }
        VertexConsumer buffer = buffers.getBuffer(type);
        float x = radius * Mth.cos(turn);
        float z = radius * Mth.sin(turn);
        point(buffer, -x + z, height, -z - x, 0, 0, color, alpha);
        point(buffer, -x - z, height, -z + x, 0, 1, color, alpha);
        point(buffer, x - z, height, z + x, 1, 1, color, alpha);
        point(buffer, x + z, height, z - x, 1, 0, color, alpha);
    }

    /**
     * A picture standing up, turned to the player.
     *
     * @param bottom height of its lower side. Over the top, the picture is upside down
     */
    void standing(RenderType type, float x, float z, float bottom, float top, float width, int color, float alpha) {
        if (alpha <= 0) {
            return;
        }
        float wayX = eye.x - x;
        float wayZ = eye.z - z;
        float half = width / 2 / Math.max(0.01f, Mth.sqrt(wayX * wayX + wayZ * wayZ));
        float sideX = wayZ * half;
        float sideZ = -wayX * half;
        VertexConsumer buffer = buffers.getBuffer(type);
        point(buffer, x - sideX, top, z - sideZ, 0, 0, color, alpha);
        point(buffer, x - sideX, bottom, z - sideZ, 0, 1, color, alpha);
        point(buffer, x + sideX, bottom, z + sideZ, 1, 1, color, alpha);
        point(buffer, x + sideX, top, z + sideZ, 1, 0, color, alpha);
    }

    /** A picture around a place, turned to the player. */
    void facing(RenderType type, Vector3f place, float radius, int color, float alpha) {
        facing(type, place, radius, 0, 0, 1, 1, color, alpha);
    }

    /** The same with some of a picture. */
    void facing(RenderType type, Vector3f place, float radius, float u0, float v0, float u1, float v1, int color,
            float alpha) {
        if (alpha <= 0) {
            return;
        }
        Vector3f way = eye.sub(place, new Vector3f()).normalize();
        Vector3f side = way.cross(0, 1, 0, new Vector3f()).normalize(radius);
        Vector3f up = side.cross(way, new Vector3f());
        picture(type, place.sub(side, new Vector3f()).add(up), place.add(side, new Vector3f()).add(up),
                place.add(side, new Vector3f()).sub(up), place.sub(side, new Vector3f()).sub(up), u0, v0, u1, v1,
                color, alpha);
    }

    /** Some of a picture between four places: the top left one first, then clockwise. */
    void picture(RenderType type, Vector3f a, Vector3f b, Vector3f c, Vector3f d, float u0, float v0, float u1,
            float v1, int color, float alpha) {
        VertexConsumer buffer = buffers.getBuffer(type);
        point(buffer, a.x, a.y, a.z, u0, v0, color, alpha);
        point(buffer, b.x, b.y, b.z, u1, v0, color, alpha);
        point(buffer, c.x, c.y, c.z, u1, v1, color, alpha);
        point(buffer, d.x, d.y, d.z, u0, v1, color, alpha);
    }

    void line(RenderType type, Vector3f from, Vector3f to, float width, int color, float alpha) {
        if (alpha > 0) {
            FormationVertices.addLine(buffers.getBuffer(type), poseStack.last(), from, to, eye, width,
                    argb(color, alpha));
        }
    }

    /**
     * A broken line between two places.
     *
     * @param index of the line: another one has other bends
     */
    void lightning(RenderType type, Vector3f from, Vector3f to, int bends, float bendSize, float width, int index,
            int color, float alpha) {
        Vector3f before = from;
        for (int bend = 1; bend <= bends; bend++) {
            Vector3f next = from.lerp(to, (float) bend / bends, new Vector3f());
            if (bend < bends) {
                int first = index * 64 + bend * 3;
                next.add((chance(first) - 0.5f) * bendSize, (chance(first + 1) - 0.5f) * bendSize,
                        (chance(first + 2) - 0.5f) * bendSize);
            }
            line(type, before, next, width, color, alpha);
            before = next;
        }
    }

    void point(VertexConsumer buffer, float x, float y, float z, float u, float v, int color, float alpha) {
        FormationVertices.addColored(buffer, poseStack.last(), x, y, z, u, v, argb(color, alpha),
                LightTexture.FULL_BRIGHT);
    }

    private static int argb(int color, float alpha) {
        return FastColor.ARGB32.color(FastColor.as8BitChannel(Math.min(1, alpha)), color);
    }
}
