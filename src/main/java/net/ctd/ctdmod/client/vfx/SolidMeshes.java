package net.ctd.ctdmod.client.vfx;

import com.mojang.blaze3d.platform.GlStateManager;
import com.mojang.blaze3d.systems.RenderSystem;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexFormat;
import java.util.function.Supplier;
import net.ctd.ctdmod.client.fx.FxBrush;
import net.ctd.ctdmod.client.mesh.MeshBuffer;
import net.ctd.ctdmod.client.mesh.Meshes;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.renderer.ShaderInstance;
import net.minecraft.resources.ResourceLocation;
import org.joml.Matrix4f;
import org.joml.Vector3f;

/** Solid models that the graphics card keeps, that come and go whole, as light. Their shader knows Tint and Heat. */
final class SolidMeshes {
    private static final float WHOLE = 0.995f;

    private static final class Type extends RenderType {
        private Type() {
            super("", MeshBuffer.FORMAT, VertexFormat.Mode.QUADS, 0, false, false, () -> { }, () -> { });
        }

        private static RenderType of(String name, Supplier<ShaderInstance> shader) {
            return create(name, MeshBuffer.FORMAT, VertexFormat.Mode.QUADS, 0, false, false,
                    CompositeState.builder()
                            .setShaderState(new ShaderStateShard(shader))
                            .setTransparencyState(new TransparencyStateShard(name, () -> {
                                RenderSystem.enableBlend();
                                RenderSystem.blendFunc(GlStateManager.SourceFactor.ONE, GlStateManager.DestFactor.ONE_MINUS_SRC_ALPHA);
                            }, () -> {
                                RenderSystem.disableBlend();
                                RenderSystem.defaultBlendFunc();
                            }))
                            .setCullState(NO_CULL)
                            .setWriteMaskState(COLOR_DEPTH_WRITE)
                            .createCompositeState(false));
        }
    }

    private SolidMeshes() {
    }

    static RenderType type(String name, Supplier<ShaderInstance> shader) {
        return Type.of(name, shader);
    }

    /**
     * Painted at once, under the light that is still being drawn.
     *
     * @param at    the origin of the model, from the camera
     * @param along the Y of the model, and {@code ahead} its X: of length 1, square to each other
     * @param shown 0 (gone) to 1
     */
    static void paint(FxBrush fx, RenderType type, ResourceLocation model, Vector3f at, Vector3f along, Vector3f ahead, float size, int rgb, float heat, float shown) {
        if (shown <= 0.01f) {
            return;
        }
        Vector3f side = new Vector3f(ahead).cross(along);
        PoseStack stack = fx.pose();
        stack.pushPose();
        stack.mulPose(new Matrix4f(ahead.x, ahead.y, ahead.z, 0, along.x, along.y, along.z, 0, side.x, side.y, side.z, 0, at.x, at.y, at.z, 1).scale(size));
        Matrix4f place = stack.last().pose();
        Meshes.kept(model, false).ifPresent(kept -> {
            if (shown < WHOLE) {
                // its nearest side first, without any colour: then nothing of it is seen through the rest
                RenderSystem.colorMask(false, false, false, false);
                send(kept, type, place, rgb, heat, shown);
                RenderSystem.colorMask(true, true, true, true);
            }
            send(kept, type, place, rgb, heat, Math.min(1, shown));
        });
        stack.popPose();
    }

    private static void send(MeshBuffer model, RenderType type, Matrix4f place, int rgb, float heat, float shown) {
        model.draw(type, place, shader -> {
            shader.safeGetUniform("Tint").set((rgb >> 16 & 0xFF) / 255f, (rgb >> 8 & 0xFF) / 255f, (rgb & 0xFF) / 255f, shown);
            shader.safeGetUniform("Heat").set(heat);
        });
    }
}
