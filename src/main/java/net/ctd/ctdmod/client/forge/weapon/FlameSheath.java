package net.ctd.ctdmod.client.forge.weapon;

import com.mojang.blaze3d.platform.GlStateManager;
import com.mojang.blaze3d.systems.RenderSystem;
import com.mojang.blaze3d.vertex.BufferBuilder;
import com.mojang.blaze3d.vertex.DefaultVertexFormat;
import com.mojang.blaze3d.vertex.Tesselator;
import com.mojang.blaze3d.vertex.VertexBuffer;
import com.mojang.blaze3d.vertex.VertexFormat;
import java.io.IOException;
import java.io.UncheckedIOException;
import java.util.HashMap;
import java.util.Map;
import java.util.concurrent.CompletableFuture;
import net.ctd.ctdmod.CTDMod;
import net.minecraft.Util;
import net.minecraft.client.renderer.ShaderInstance;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.Mth;
import net.neoforged.neoforge.client.event.RegisterShadersEvent;
import org.joml.Matrix4f;
import org.joml.Vector3f;

/**
 * Fire moulded on a weapon: thin skins around its silhouette, each a little larger and higher than the one before. The
 * shader wears them out towards the last one, which leaves tongues of flame. It is placed exactly as the weapon is.
 */
final class FlameSheath {
    /** The code of what is not a weapon of the forge: a plain blade, the hand at its origin. */
    static final int PLAIN = -1;
    private static final int SKINS = 24;
    private static final int ROWS = 28;
    private static final int SIDES = 16;
    /** Between a round section (1) and a square one (0). */
    private static final float ROUND = 0.6f;
    private static final float PLAIN_WIDE = 0.055f;
    private static final float PLAIN_THICK = 0.018f;
    private static final WeaponHold.Edge PLAIN_EDGE = new WeaponHold.Edge(0.3f, 0.95f);
    private static final ResourceLocation NOISE = ResourceLocation.fromNamespaceAndPath(CTDMod.MODID, "textures/vfx/tribulation/bruit.png");

    private static final Map<Integer, FlameSheath> ALL = new HashMap<>();
    private static ShaderInstance shader;

    /** What burns of a weapon, in rows from its foot to its point: the middle of each, which way it is wide, half its width and half its thickness. */
    record Silhouette(Vector3f[] middle, Vector3f[] across, float[] wide, float[] thick) {
        /** Of a straight weapon, as wide on both sides of its axis. */
        static Silhouette straight(float from, float to, float[] wide, float[] thick) {
            int rows = wide.length - 1;
            Vector3f[] middle = new Vector3f[rows + 1];
            Vector3f[] across = new Vector3f[rows + 1];
            for (int i = 0; i <= rows; i++) {
                middle[i] = new Vector3f(0, Mth.lerp((float) i / rows, from, to), 0);
                across[i] = new Vector3f(1, 0, 0);
            }
            return new Silhouette(middle, across, wide, thick);
        }

        /** Of a curved blade, that follows it. @param back and {@code edge} its two sides, from its foot to its point, @param half of its thickness */
        static Silhouette curved(Vector3f[] back, Vector3f[] edge, float half, int rows) {
            int last = back.length - 1;
            float[] gone = new float[last + 1];
            for (int i = 1; i <= last; i++) {
                gone[i] = gone[i - 1] + middle(back[i], edge[i]).distance(middle(back[i - 1], edge[i - 1]));
            }
            Vector3f[] middle = new Vector3f[rows + 1];
            Vector3f[] across = new Vector3f[rows + 1];
            float[] wide = new float[rows + 1];
            float[] thick = new float[rows + 1];
            int at = 0;
            for (int row = 0; row <= rows; row++) {
                float far = gone[last] * row / rows;
                while (at < last - 1 && gone[at + 1] < far) {
                    at++;
                }
                float part = Mth.clamp((far - gone[at]) / Math.max(1e-6f, gone[at + 1] - gone[at]), 0, 1);
                Vector3f one = new Vector3f(back[at]).lerp(back[at + 1], part);
                Vector3f other = new Vector3f(edge[at]).lerp(edge[at + 1], part);
                Vector3f along = middle(back[at + 1], edge[at + 1]).sub(middle(back[at], edge[at])).normalize();
                middle[row] = middle(one, other);
                across[row] = new Vector3f(along.y, -along.x, 0).normalize();
                wide[row] = Math.abs(other.sub(one).dot(across[row])) / 2;
                thick[row] = half * Math.min(1, 4 * (1 - (float) row / rows) + 0.2f);
            }
            return new Silhouette(middle, across, wide, thick);
        }

        private static Vector3f middle(Vector3f one, Vector3f other) {
            return new Vector3f(one).add(other).mul(0.5f);
        }

        /** Which way the weapon goes on there. */
        Vector3f along(int row) {
            return new Vector3f(0, 0, 1).cross(across[row]);
        }
    }

    private final CompletableFuture<Silhouette> measured;
    private VertexBuffer buffer;

    private FlameSheath(int code) {
        measured = code == PLAIN ? CompletableFuture.completedFuture(plain())
                : CompletableFuture.supplyAsync(() -> measure(code), WeaponMeshes.WORKSHOP);
    }

    private static Silhouette measure(int code) {
        return BowShapes.has(code) ? BowShapes.burning(code, ROWS) : WeaponLook.of(code).model().get().silhouette(WeaponLook.of(code).burns(), ROWS);
    }

    private static Silhouette plain() {
        return Silhouette.straight(PLAIN_EDGE.from(), PLAIN_EDGE.to(), Modele.larges(ROWS, k -> PLAIN_WIDE * (1 - k * k * k)), Modele.larges(ROWS, k -> PLAIN_THICK));
    }

    static void registerShader(RegisterShadersEvent event) {
        try {
            event.registerShader(new ShaderInstance(event.getResourceProvider(), ResourceLocation.fromNamespaceAndPath(CTDMod.MODID, "flame_sheath"),
                    DefaultVertexFormat.POSITION_TEX_COLOR_NORMAL), loaded -> shader = loaded);
        } catch (IOException e) {
            throw new UncheckedIOException(e);
        }
    }

    /**
     * @param at    where the weapon is drawn, the vertical of the world upright
     * @param longer how many times longer than its model the blade is
     * @param thick how far the fire goes from the weapon, and {@code tall} how high it rises, in blocks
     */
    static void draw(int code, Matrix4f at, float longer, int rgb, float strength, float thick, float tall) {
        FlameSheath sheath = ALL.computeIfAbsent(code, FlameSheath::new);
        if (shader == null || !sheath.isReady()) {
            return;
        }
        RenderSystem.enableBlend();
        RenderSystem.blendFunc(GlStateManager.SourceFactor.ONE, GlStateManager.DestFactor.ONE_MINUS_SRC_ALPHA);
        RenderSystem.enableDepthTest();
        RenderSystem.depthMask(false);
        RenderSystem.disableCull();
        shader.safeGetUniform("Place").set(at);
        shader.safeGetUniform("Blade").set(WeaponMeshes.FOOT, longer);
        shader.safeGetUniform("Time").set((Util.getMillis() % 1_000_000) / 1000f);
        shader.safeGetUniform("Tint").set((rgb >> 16 & 255) / 255f, (rgb >> 8 & 255) / 255f, (rgb & 255) / 255f);
        shader.safeGetUniform("Strength").set(strength);
        shader.safeGetUniform("Size").set(thick, tall);
        RenderSystem.setShaderTexture(0, NOISE);
        sheath.buffer.bind();
        sheath.buffer.drawWithShader(RenderSystem.getModelViewMatrix(), RenderSystem.getProjectionMatrix(), shader);
        VertexBuffer.unbind();
        RenderSystem.enableCull();
        RenderSystem.depthMask(true);
        RenderSystem.defaultBlendFunc();
        RenderSystem.disableBlend();
    }

    private boolean isReady() {
        if (buffer == null && measured.isDone()) {
            buffer = new VertexBuffer(VertexBuffer.Usage.STATIC);
            BufferBuilder out = Tesselator.getInstance().begin(VertexFormat.Mode.QUADS, DefaultVertexFormat.POSITION_TEX_COLOR_NORMAL);
            for (int skin = 0; skin < SKINS; skin++) {
                skin(out, measured.join(), (skin + 0.5f) / SKINS);
            }
            buffer.bind();
            buffer.upload(out.buildOrThrow());
            VertexBuffer.unbind();
        }
        return buffer != null;
    }

    /** One skin around the weapon, closed at its point. Its colour tells which one it is. */
    private static void skin(BufferBuilder out, Silhouette shape, float layer) {
        for (int row = 0; row <= ROWS; row++) {
            for (int side = 0; side < SIDES; side++) {
                corner(out, shape, layer, row, side);
                corner(out, shape, layer, row, side + 1);
                corner(out, shape, layer, row + 1, side + 1);
                corner(out, shape, layer, row + 1, side);
            }
        }
    }

    private static void corner(BufferBuilder out, Silhouette shape, float layer, int row, int side) {
        boolean closed = row > ROWS;
        int at = Math.min(row, ROWS);
        float turn = Mth.TWO_PI * side / SIDES;
        Vector3f across = shape.across[at];
        Vector3f way = shape.along(at);
        float x = closed ? 0 : squared(Mth.cos(turn)) * shape.wide[at];
        float z = closed ? 0 : squared(Mth.sin(turn)) * shape.thick[at];
        float along = (float) at / ROWS;
        // around the end, the fire goes on ahead of it
        float ahead = Mth.clamp((along - 0.85f) / 0.15f, 0, 1);
        Vector3f out_ = closed ? way : new Vector3f(0, 0, Mth.sin(turn) * (1 - 0.6f * ahead)).fma(Mth.cos(turn) * (1 - 0.6f * ahead), across).fma(0.8f * ahead, way).normalize();
        Vector3f place = new Vector3f(shape.middle[at]).fma(x, across).add(0, 0, z);
        out.addVertex(place.x, place.y, place.z).setUv((float) side / SIDES, along).setColor(layer, 0, 0, 1).setNormal(out_.x, out_.y, out_.z);
    }

    private static float squared(float value) {
        return Math.signum(value) * (float) Math.pow(Math.abs(value), ROUND);
    }
}
