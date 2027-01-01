package net.ctd.ctdmod.client.creature;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import com.mojang.math.Axis;
import java.util.List;
import net.ctd.ctdmod.CTDMod;
import net.ctd.ctdmod.client.insect.InsectPainter;
import net.ctd.ctdmod.client.season.beast.BirdPainter;
import net.ctd.ctdmod.client.season.beast.DragonPainter;
import net.ctd.ctdmod.client.season.beast.TigerPainter;
import net.ctd.ctdmod.client.season.beast.TortoisePainter;
import net.ctd.ctdmod.client.vfx.CelestialPainter;
import net.ctd.ctdmod.client.vfx.EyePainter;
import net.ctd.ctdmod.client.vfx.JudgePainter;
import net.ctd.ctdmod.client.vfx.SovereignPainter;
import net.ctd.ctdmod.client.vfx.WingsPainter;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.renderer.texture.TextureAtlas;
import net.minecraft.client.resources.model.ModelResourceLocation;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.Mth;
import net.neoforged.neoforge.client.event.ModelEvent;
import net.neoforged.neoforge.client.model.data.ModelData;
import org.joml.Vector3f;

/**
 * Draws a creature made of parts, the models of one folder. Everything here is in pixels of the model, from its middle on the
 * ground; its head is towards +z.
 */
public abstract class PartPainter {
    protected static final float PIXEL = 1 / 16f;

    protected final PoseStack pose;
    private final MultiBufferSource buffers;
    private final int light;
    private final int overlay;
    private final String folder;

    /** @param pose at the middle of the creature, on the ground, in blocks */
    protected PartPainter(String folder, PoseStack pose, MultiBufferSource buffers, int light, int overlay) {
        this.folder = folder;
        this.pose = pose;
        this.buffers = buffers;
        this.light = light;
        this.overlay = overlay;
    }

    public static void registerModels(ModelEvent.RegisterAdditional event) {
        register(event, SovereignPainter.FOLDER, SovereignPainter.PARTS);
        register(event, CelestialPainter.FOLDER, CelestialPainter.PARTS);
        register(event, EyePainter.GOLD, EyePainter.PARTS);
        register(event, EyePainter.VIOLET, EyePainter.PARTS);
        register(event, JudgePainter.FOLDER, JudgePainter.PARTS);
        register(event, WingsPainter.FOLDER, WingsPainter.PARTS);
        register(event, InsectPainter.FOLDER, InsectPainter.PARTS);
        register(event, BeastPainter.FOLDER, BeastPainter.PARTS);
        register(event, DragonPainter.FOLDER, DragonPainter.PARTS);
        register(event, DragonPainter.FOLDER, BirdPainter.PARTS);
        register(event, DragonPainter.FOLDER, TigerPainter.PARTS);
        register(event, DragonPainter.FOLDER, TortoisePainter.PARTS);
    }

    private static void register(ModelEvent.RegisterAdditional event, String folder, List<String> parts) {
        parts.forEach(part -> event.register(model(folder, part)));
    }

    private static ModelResourceLocation model(String folder, String part) {
        return ModelResourceLocation.standalone(ResourceLocation.fromNamespaceAndPath(CTDMod.MODID, folder + "/" + part));
    }

    /** How little it is shaded, from 0 to 1. */
    protected float ownLight() {
        return 0;
    }

    protected RenderType look() {
        return RenderType.entityCutoutNoCull(TextureAtlas.LOCATION_BLOCKS);
    }

    /** To change what is drawn, point by point. */
    protected VertexConsumer through(VertexConsumer out) {
        return out;
    }

    /** The game darkens the faces that look down: these all look up, more or less. */
    private record Lit(VertexConsumer out, float much) implements VertexConsumer {
        @Override
        public void addVertex(float x, float y, float z, int color, float u, float v, int overlay, int light, float nx, float ny, float nz) {
            Vector3f normal = new Vector3f(nx, ny, nz).lerp(new Vector3f(0, 1, 0), much).normalize();
            out.addVertex(x, y, z, color, u, v, overlay, light, normal.x, normal.y, normal.z);
        }

        @Override
        public VertexConsumer addVertex(float x, float y, float z) {
            return out.addVertex(x, y, z);
        }

        @Override
        public VertexConsumer setColor(int red, int green, int blue, int alpha) {
            return out.setColor(red, green, blue, alpha);
        }

        @Override
        public VertexConsumer setUv(float u, float v) {
            return out.setUv(u, v);
        }

        @Override
        public VertexConsumer setUv1(int u, int v) {
            return out.setUv1(u, v);
        }

        @Override
        public VertexConsumer setUv2(int u, int v) {
            return out.setUv2(u, v);
        }

        @Override
        public VertexConsumer setNormal(float x, float y, float z) {
            return out.setNormal(x, y, z);
        }
    }

    protected final void turnX(float degrees) {
        pose.mulPose(Axis.XP.rotationDegrees(degrees));
    }

    protected final void turnY(float degrees) {
        pose.mulPose(Axis.YP.rotationDegrees(degrees));
    }

    /** How high its ankle has to be for its toes, that far ahead of it, not to go into the ground when its paw is turned down. */
    protected static float onToes(float toes, float degrees) {
        return toes * Mth.sin(Mth.clamp(degrees, 0, 90) * Mth.DEG_TO_RAD);
    }

    /** Where a paw is in its stride: how far behind its place, from -1 to 1, then how high it is lifted, from 0 to 1. It is on the ground at first. */
    protected static float[] step(float stride, float grounded) {
        float part = Mth.positiveModulo(stride / Mth.TWO_PI, 1);
        if (part < grounded) {
            return new float[] {2 * part / grounded - 1, 0};
        }
        float air = (part - grounded) / (1 - grounded);
        return new float[] {Mth.cos(air * Mth.PI), Mth.sin(air * Mth.PI)};
    }

    /**
     * Draws two bones that end there, {@code back} and {@code down} from here, and stays at their end, level.
     *
     * @param a    length of the upper one
     * @param b    length of the lower one
     * @param knee 1 when it bends forwards, -1 backwards
     */
    protected final void bones(String upper, float a, String lower, float b, float back, float down, int knee) {
        float far = Mth.clamp(Mth.sqrt(back * back + down * down), Math.abs(a - b) + 0.5f, a + b - 0.01f);
        float one = (float) Math.acos((a * a + far * far - b * b) / (2 * a * far));
        float two = (float) Math.acos((a * a + b * b - far * far) / (2 * a * b));
        float first = (float) (Mth.atan2(back, down) - knee * one) * Mth.RAD_TO_DEG;
        float second = knee * (Mth.PI - two) * Mth.RAD_TO_DEG;
        turnX(first);
        part(upper, 0, 0, 0);
        pose.translate(0, -a, 0);
        turnX(second);
        part(lower, 0, 0, 0);
        pose.translate(0, -b, 0);
        turnX(-first - second);
    }

    protected final void part(String part, float x, float y, float z) {
        pose.pushPose();
        pose.translate(x, y, z);
        pose.scale(16, 16, 16);
        Minecraft game = Minecraft.getInstance();
        VertexConsumer out = through(buffers.getBuffer(look()));
        game.getBlockRenderer().getModelRenderer().renderModel(pose.last(), ownLight() > 0 ? new Lit(out, ownLight()) : out, null,
                game.getModelManager().getModel(model(folder, part)), 1, 1, 1, light, overlay, ModelData.EMPTY, null);
        pose.popPose();
    }
}
