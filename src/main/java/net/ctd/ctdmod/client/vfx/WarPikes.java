package net.ctd.ctdmod.client.vfx;

import com.mojang.blaze3d.platform.GlStateManager;
import com.mojang.blaze3d.systems.RenderSystem;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexFormat;
import net.ctd.ctdmod.CTDMod;
import net.ctd.ctdmod.client.fx.FxBrush;
import net.ctd.ctdmod.client.mesh.MeshBuffer;
import net.ctd.ctdmod.client.mesh.Meshes;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.resources.ResourceLocation;
import org.joml.Matrix4f;
import org.joml.Vector3f;

/** The spears of an army without its soldiers, for the arts of the Yang. The graphics card keeps their models: hundreds of them cost next to nothing. */
public final class WarPikes {
    /** Height of a spear, in blocks. */
    public static final float HIGH = 3.4f;
    private static final float WHOLE = 0.995f;

    /** Those of tools/models3d/war_pikes.py. */
    public enum Model {
        /** Standing on its butt at the origin. */
        PIKE("pike"),
        /** The same with a banner that flies towards X. */
        BANNER("banner"),
        /** Sixteen, points down, over a square of four blocks. The lowest point is at the height of the origin. */
        RAIN("rain"),
        /** The front of a charge towards X, six blocks wide, its points a little ahead of the origin. */
        CHARGE("charge"),
        /** What a battle left on a quarter of the ground around the origin, from X towards Z, 27 to 45 blocks away. */
        FIELD("field");

        private final ResourceLocation id;

        Model(String name) {
            id = ResourceLocation.fromNamespaceAndPath(CTDMod.MODID, "war/" + name);
        }
    }

    private static final class Type extends RenderType {
        private static final RenderType PIKES = create("ctdmod_war_pikes", MeshBuffer.FORMAT, VertexFormat.Mode.QUADS, 0, false, false,
                CompositeState.builder()
                        .setShaderState(new ShaderStateShard(CTDShaders::warPike))
                        .setTransparencyState(new TransparencyStateShard("ctdmod_war_pikes", () -> {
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
            super("", MeshBuffer.FORMAT, VertexFormat.Mode.QUADS, 0, false, false, () -> { }, () -> { });
        }
    }

    private WarPikes() {
    }

    /**
     * Painted at once, under the light that is still being drawn.
     *
     * @param at    the origin of the model, from the camera
     * @param along where the points look, and {@code ahead} the X of the model: of length 1, square to each other
     * @param heat  how much the blades burn, 0 to 1
     * @param shown 0 (gone) to 1
     */
    public static void paint(FxBrush fx, Model model, Vector3f at, Vector3f along, Vector3f ahead, float size, int rgb, float heat, float shown) {
        if (shown <= 0.01f) {
            return;
        }
        Vector3f side = new Vector3f(ahead).cross(along);
        PoseStack stack = fx.pose();
        stack.pushPose();
        stack.mulPose(new Matrix4f(ahead.x, ahead.y, ahead.z, 0, along.x, along.y, along.z, 0, side.x, side.y, side.z, 0, at.x, at.y, at.z, 1).scale(size));
        Matrix4f place = stack.last().pose();
        Meshes.kept(model.id, false).ifPresent(kept -> {
            if (shown < WHOLE) {
                // its nearest side first, without any colour: then nothing of it is seen through the rest
                RenderSystem.colorMask(false, false, false, false);
                send(kept, place, rgb, heat, shown);
                RenderSystem.colorMask(true, true, true, true);
            }
            send(kept, place, rgb, heat, Math.min(1, shown));
        });
        stack.popPose();
    }

    private static void send(MeshBuffer model, Matrix4f place, int rgb, float heat, float shown) {
        model.draw(Type.PIKES, place, shader -> {
            shader.safeGetUniform("Tint").set((rgb >> 16 & 0xFF) / 255f, (rgb >> 8 & 0xFF) / 255f, (rgb & 0xFF) / 255f, shown);
            shader.safeGetUniform("Heat").set(heat);
        });
    }
}
