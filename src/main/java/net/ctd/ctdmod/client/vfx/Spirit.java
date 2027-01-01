package net.ctd.ctdmod.client.vfx;

import java.util.List;

import javax.annotation.Nullable;

import org.joml.Matrix3f;
import org.joml.Matrix4f;
import org.joml.Vector3f;

import com.mojang.blaze3d.platform.GlStateManager;
import com.mojang.blaze3d.systems.RenderSystem;
import com.mojang.blaze3d.vertex.DefaultVertexFormat;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import com.mojang.blaze3d.vertex.VertexFormat;

import net.ctd.ctdmod.CTDMod;
import net.ctd.ctdmod.client.mesh.Meshes;
import net.minecraft.client.renderer.LightTexture;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.Mth;

/**
 * 3D models made of fire, ice or lightning: sculpted in Blender ({@code tools/models3d/spirits.py}), covered by the
 * {@code spirit} shader. They hide what is behind them, and burn away as paper does.
 */
public final class Spirit {
    /** What a model is made of; the order is the number the shader knows them by. */
    public enum Matter {
        ICE, LIGHTNING, WOOD, LEAF, PETAL, POD, FUR, BARK, BLOOM, LACQUER, AZURE
    }

    /** The models, in {@code models/mesh/spirit}. */
    public enum Shape {
        /** Along X: its neck at 0, its head beyond, its tail near {@link Spirit#DRAGON_LENGTH} behind. */
        DRAGON,
        /** About 9 high, its foot at the origin. */
        TREE,
        /** The leaves of {@link #TREE}. */
        LEAVES,
        /** A burst of ice, 1 high. */
        CRYSTALS,
        /** One crystal, 1 high. */
        SHARD,
        /** 1 long, along X, hinged at the origin. */
        PETAL,
        /** The heart of a lotus, 1 wide. */
        HEART,
        /** Standing on the origin, looking along X, see {@link TigerBody}. */
        TIGER,
        /** The fore paw of a greater one, its sole on the origin and its claws towards X, about 1.2 wide. */
        PAW,
        /** An open right hand, 2 high around the origin: its palm looks along X, its fingers go up. See {@link GoldenHand}. */
        HAND,
        /** The same with its fingers apart. */
        HAND_OPEN,
        /** The wood of a plum tree, about 8 high, its foot at the origin. */
        PLUM,
        /** The flowers of {@link #PLUM}. */
        BLOSSOMS;

        final ResourceLocation id = ResourceLocation.fromNamespaceAndPath(CTDMod.MODID, "spirit/" + name().toLowerCase(java.util.Locale.ROOT));
    }

    /** Moves the points of a model before it is placed. */
    @FunctionalInterface
    public interface Bend {
        void apply(Vector3f point, Vector3f normal);
    }

    public static final float DRAGON_LENGTH = 13.2f;

    /** Room between two numbers packed with the texture coordinate. */
    private static final int PACK = 4;
    private static final int SIDES = 7;

    /** Holds more than the shader needs, but it is one the game writes in one go, several times faster than any other. */
    static final VertexFormat FORMAT = DefaultVertexFormat.NEW_ENTITY;

    private static final class Type extends RenderType {
        private static final RenderType SPIRIT = create("ctdmod_spirit", FORMAT,
                VertexFormat.Mode.QUADS, 1 << 18, false, false, CompositeState.builder()
                        .setShaderState(new ShaderStateShard(CTDShaders::spirit))
                        .setTextureState(new TextureStateShard(Aura.NOISE, true, false))
                        .setTransparencyState(new TransparencyStateShard("ctdmod_spirit", () -> {
                            RenderSystem.enableBlend();
                            RenderSystem.blendFunc(GlStateManager.SourceFactor.ONE, GlStateManager.DestFactor.ONE_MINUS_SRC_ALPHA);
                        }, () -> {
                            RenderSystem.disableBlend();
                            RenderSystem.defaultBlendFunc();
                        }))
                        .setCullState(NO_CULL)
                        .setWriteMaskState(COLOR_DEPTH_WRITE)
                        .createCompositeState(false));

        private Type() {
            super("", FORMAT, VertexFormat.Mode.QUADS, 0, false, false, () -> { }, () -> { });
        }
    }

    private Spirit() {
    }

    /** To gather all of them in one buffer (see {@link LateBuffers}). */
    static RenderType type() {
        return Type.SPIRIT;
    }

    public static void render(Shape shape, Matter matter, PoseStack pose, MultiBufferSource buffers, int rgb, float shown) {
        render(shape, false, matter, pose, buffers, rgb, shown);
    }

    /** @param far uses a lighter model, if there is one: for what is small or far away */
    public static void render(Shape shape, boolean far, Matter matter, PoseStack pose, MultiBufferSource buffers, int rgb, float shown) {
        render(shape, far, matter, pose, buffers, rgb, shown, null);
    }

    /**
     * @param far   uses a lighter model, if there is one
     * @param shown 0 (burnt away) to 1
     */
    public static void render(Shape shape, boolean far, Matter matter, PoseStack pose, MultiBufferSource buffers, int rgb, float shown, @Nullable Bend bend) {
        if (shown <= 0.01f) {
            return;
        }
        Meshes.find(shape.id, far).ifPresent(mesh -> {
            VertexConsumer out = buffers.getBuffer(Type.SPIRIT);
            Matrix4f place = pose.last().pose();
            Matrix3f turn = pose.last().normal();
            int color = color(rgb, shown);
            Vector3f p = new Vector3f();
            Vector3f n = new Vector3f();
            mesh.visit((x, y, z, u, v, nx, ny, nz) -> {
                p.set(x, y, z);
                n.set(nx, ny, nz);
                if (bend != null) {
                    bend.apply(p, n);
                }
                point(out, matter, place.transformPosition(p), turn.transform(n).normalize(), u, v, color);
            });
        });
    }

    /** A tube through the points, for roots and vines. {@code thick}: half its width along it. */
    public static void tube(Matter matter, PoseStack pose, MultiBufferSource buffers, List<Vector3f> points, Aura.Along thick, int rgb, float shown) {
        int last = points.size() - 1;
        if (last < 1 || shown <= 0.01f) {
            return;
        }
        VertexConsumer out = buffers.getBuffer(Type.SPIRIT);
        Matrix4f place = pose.last().pose();
        int color = color(rgb, shown);
        Vector3f[] before = null;
        Vector3f[] normalsBefore = null;
        for (int i = 0; i <= last; i++) {
            float along = (float) i / last;
            Vector3f way = points.get(Math.min(i + 1, last)).sub(points.get(Math.max(i - 1, 0)), new Vector3f()).normalize();
            Vector3f side = way.cross(0, 1, 0, new Vector3f());
            side = side.lengthSquared() < 1e-5f ? side.set(1, 0, 0) : side.normalize();
            Vector3f up = side.cross(way, new Vector3f());
            Vector3f[] ring = new Vector3f[SIDES + 1];
            Vector3f[] normals = new Vector3f[SIDES + 1];
            for (int j = 0; j <= SIDES; j++) {
                float angle = Mth.TWO_PI * j / SIDES;
                normals[j] = side.mul(Mth.cos(angle), new Vector3f()).add(up.mul(Mth.sin(angle), new Vector3f()));
                ring[j] = place.transformPosition(normals[j].mul(thick.at(along), new Vector3f()).add(points.get(i)));
            }
            if (before != null) {
                float start = (float) (i - 1) / last;
                for (int j = 0; j < SIDES; j++) {
                    float a = Math.abs(2f * j / SIDES - 1);
                    float b = Math.abs(2f * (j + 1) / SIDES - 1);
                    point(out, matter, before[j], normalsBefore[j], a, start, color);
                    point(out, matter, before[j + 1], normalsBefore[j + 1], b, start, color);
                    point(out, matter, ring[j + 1], normals[j + 1], b, along, color);
                    point(out, matter, ring[j], normals[j], a, along, color);
                }
            }
            before = ring;
            normalsBefore = normals;
        }
    }

    private static int color(int rgb, float shown) {
        return Math.clamp(Math.round(shown * 255), 0, 255) << 24 | rgb & 0xFFFFFF;
    }

    private static void point(VertexConsumer out, Matter matter, Vector3f at, Vector3f normal, float u, float v, int color) {
        out.addVertex(at.x, at.y, at.z, color, matter.ordinal() * PACK + 1 + u, v, OverlayTexture.NO_OVERLAY, LightTexture.FULL_BRIGHT, normal.x, normal.y, normal.z);
    }
}
