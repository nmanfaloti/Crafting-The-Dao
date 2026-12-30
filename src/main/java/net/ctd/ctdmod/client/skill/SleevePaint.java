package net.ctd.ctdmod.client.skill;

import com.mojang.blaze3d.vertex.DefaultVertexFormat;
import com.mojang.blaze3d.vertex.VertexConsumer;
import com.mojang.blaze3d.vertex.VertexFormat;
import java.io.IOException;
import net.ctd.ctdmod.CTDMod;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.renderer.ShaderInstance;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.Mth;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.client.event.RegisterShadersEvent;
import org.jetbrains.annotations.Nullable;
import org.joml.Matrix4f;
import org.joml.Vector3f;

/** Draws the cloth of the sleeves with the {@code sleeve} shader: silk, a hem of night sewn with silver, and a sky in it. */
@EventBusSubscriber(modid = CTDMod.MODID, bus = EventBusSubscriber.Bus.MOD, value = Dist.CLIENT)
final class SleevePaint {
    /** Kinds of cloth, as the shader knows them. */
    private static final int SILK = 0;
    private static final int HEM = 1;
    private static final int SKY = 2;
    private static final int NIGHT = 3;
    private static final int BUFFER = 1 << 17;
    private static final int AROUND = 72;
    private static final int CUFF_AROUND = 24;
    /** Clouds on the hem. */
    private static final int CLOUDS = 13;
    /** Where the bottom of what is seen in it is, as a share of its length. */
    private static final float BOTTOM = 0.62f;
    /** How far under the cloth its inside is, in blocks. */
    private static final float INSIDE = -0.014f;
    private static final float DEEPER = -0.022f;
    /** The greatest zoom that the shader can be told. */
    private static final float MOST_ZOOM = 8;

    @Nullable
    private static ShaderInstance shader;

    private static final class Type extends RenderType {
        private static final RenderType CLOTH = create("ctdmod_sleeve", DefaultVertexFormat.NEW_ENTITY, VertexFormat.Mode.QUADS, BUFFER, false, false,
                CompositeState.builder().setShaderState(new ShaderStateShard(() -> shader)).setLightmapState(LIGHTMAP).setCullState(NO_CULL).createCompositeState(false));

        private Type() {
            super("", DefaultVertexFormat.NEW_ENTITY, VertexFormat.Mode.QUADS, 0, false, false, () -> { }, () -> { });
        }
    }

    private final Matrix4f frame;
    @Nullable
    private final VertexConsumer out;
    private final int light;
    private int kind;
    private int color = -1;

    /** @param frame from the sleeve to the camera */
    SleevePaint(Matrix4f frame, MultiBufferSource buffers, int light) {
        this.frame = frame;
        this.light = light;
        out = shader == null ? null : buffers.getBuffer(Type.CLOTH);
    }

    @SubscribeEvent
    static void onShaders(RegisterShadersEvent event) throws IOException {
        event.registerShader(new ShaderInstance(event.getResourceProvider(), ResourceLocation.fromNamespaceAndPath(CTDMod.MODID, "sleeve"), DefaultVertexFormat.NEW_ENTITY),
                loaded -> shader = loaded);
    }

    // ------------------------------------------------------------------ a whole sleeve

    /**
     * @param hem  the share of its length that is sewn
     * @param zoom how much of the sky is seen in a block of it
     */
    void sleeve(SleeveShape shape, float hem, float zoom) {
        if (out == null) {
            return;
        }
        float edge = 1 - hem;
        float inner = 1 - 0.62f * hem;
        kind = SILK;
        sheet(shape, 0, edge, 0, 13);
        kind = HEM;
        sheet(shape, edge, 1, 0.004f, 3);
        sheet(shape, inner, 1, INSIDE, 3);
        // the shader has to know where the mouth is seen
        kind = SKY;
        color = 0xFF000000 | Math.round(255 * Math.min(1, zoom / MOST_ZOOM)) << 16;
        Vector3f way = frame.transformPosition(shape.mouth()).normalize();
        float yaw = (float) Mth.atan2(way.x, way.z);
        float pitch = (float) Math.asin(Mth.clamp(way.y, -1, 1));
        Vector3f[] ring = null;
        Vector3f middle = new Vector3f();
        for (int j = 0; j <= 5; j++) {
            Vector3f[] next = ring(shape, Mth.lerp(j / 5f, BOTTOM, inner + 0.005f), DEEPER);
            for (int i = 0; ring != null && i < AROUND; i++) {
                sky(ring[i], ring[i + 1], next[i + 1], next[i], yaw, pitch);
            }
            if (ring == null) {
                for (int i = 0; i < AROUND; i++) {
                    middle.add(next[i]);
                }
                middle.div(AROUND);
                for (int i = 0; i < AROUND; i++) {
                    sky(next[i], next[i + 1], middle, middle, yaw, pitch);
                }
            }
            ring = next;
        }
        color = -1;
    }

    private void sky(Vector3f a, Vector3f b, Vector3f c, Vector3f d, float yaw, float pitch) {
        for (Vector3f p : new Vector3f[] {a, b, c, d}) {
            corner(p, yaw, pitch, 0, 1, 0);
        }
    }

    private Vector3f[] ring(SleeveShape shape, float share, float over) {
        SleeveShape.Frame here = shape.frame(share);
        Vector3f[] ring = new Vector3f[AROUND + 1];
        for (int i = 0; i <= AROUND; i++) {
            ring[i] = frame.transformPosition(shape.at(here, Mth.TWO_PI * (i % AROUND) / AROUND, share, over));
        }
        return ring;
    }

    private void sheet(SleeveShape shape, float from, float to, float over, int rows) {
        Vector3f[][] points = new Vector3f[rows + 1][];
        for (int j = 0; j <= rows; j++) {
            points[j] = ring(shape, Mth.lerp((float) j / rows, from, to), over);
        }
        // the clouds are as long everywhere
        float[] along = new float[AROUND + 1];
        for (int i = 1; i <= AROUND; i++) {
            along[i] = along[i - 1] + points[rows][i].distance(points[rows][i - 1]);
        }
        Vector3f[][] normals = new Vector3f[rows + 1][AROUND + 1];
        for (int j = 0; j <= rows; j++) {
            for (int i = 0; i <= AROUND; i++) {
                Vector3f across = new Vector3f(points[j][(i + 1) % AROUND]).sub(points[j][(i + AROUND - 1) % AROUND]);
                Vector3f normal = across.cross(new Vector3f(points[Math.min(rows, j + 1)][i]).sub(points[Math.max(0, j - 1)][i]));
                normals[j][i] = normal.lengthSquared() < 1e-14f ? new Vector3f(0, 1, 0) : normal.normalize();
            }
        }
        for (int j = 0; j < rows; j++) {
            for (int i = 0; i < AROUND; i++) {
                for (int c = 0; c < 4; c++) {
                    int row = c < 2 ? j : j + 1;
                    int column = c == 1 || c == 2 ? i + 1 : i;
                    Vector3f n = normals[row][column];
                    corner(points[row][column], CLOUDS * along[column] / Math.max(1e-4f, along[AROUND]), (float) row / rows, n.x, n.y, n.z);
                }
            }
        }
    }

    private void corner(Vector3f p, float u, float v, float nx, float ny, float nz) {
        out.addVertex(p.x, p.y, p.z).setColor(color).setUv(u, v).setUv1(kind, 0).setLight(light).setNormal(nx, ny, nz);
    }

    // ------------------------------------------------------------------ what stays when it is full

    /**
     * A short piece of night around a wrist.
     *
     * @param from  towards the elbow
     * @param to    towards the hand
     * @param thin  half its width at the elbow, in blocks
     * @param thick the same at the hand
     */
    void cuff(Vector3f from, Vector3f to, float thin, float thick) {
        if (out == null) {
            return;
        }
        kind = NIGHT;
        Vector3f[] plane = plane(from, to);
        int rows = 4;
        for (int j = 0; j < rows; j++) {
            for (int i = 0; i < CUFF_AROUND; i++) {
                for (int c = 0; c < 4; c++) {
                    float along = (float) (c < 2 ? j : j + 1) / rows;
                    float angle = Mth.TWO_PI * (c == 1 || c == 2 ? i + 1 : i) / CUFF_AROUND;
                    Vector3f away = new Vector3f(plane[0]).mul(Mth.cos(angle)).fma(Mth.sin(angle), plane[1]);
                    Vector3f p = frame.transformPosition(new Vector3f(from).lerp(to, along).fma(Mth.lerp(along, thin, thick), away));
                    Vector3f n = frame.transformDirection(away).normalize();
                    corner(p, 0, along, n.x, n.y, n.z);
                }
            }
        }
        Vector3f way = frame.transformDirection(new Vector3f(to).sub(from)).normalize();
        Vector3f middle = frame.transformPosition(new Vector3f(to));
        for (int i = 0; i < CUFF_AROUND; i++) {
            for (int c = 0; c < 4; c++) {
                float angle = Mth.TWO_PI * (c == 1 ? i + 1 : i) / CUFF_AROUND;
                Vector3f p = c >= 2 ? middle : frame.transformPosition(new Vector3f(to).fma(thick * Mth.cos(angle), plane[0]).fma(thick * Mth.sin(angle), plane[1]));
                corner(p, 0, 0.5f, way.x, way.y, way.z);
            }
        }
    }

    /** Two directions across a way. */
    static Vector3f[] plane(Vector3f from, Vector3f to) {
        Vector3f way = new Vector3f(to).sub(from).normalize();
        Vector3f side = new Vector3f(way).cross(Math.abs(way.z) < 0.8f ? new Vector3f(0, 0, 1) : new Vector3f(1, 0, 0)).normalize();
        return new Vector3f[] {side, new Vector3f(way).cross(side)};
    }
}
