package net.ctd.ctdmod.client.sect;

import java.io.IOException;
import java.util.function.Function;

import org.joml.Vector3f;

import com.mojang.blaze3d.vertex.DefaultVertexFormat;
import com.mojang.blaze3d.vertex.VertexFormat;

import net.ctd.ctdmod.CTDMod;
import net.minecraft.Util;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.renderer.ShaderInstance;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.FastColor;
import net.minecraft.util.Mth;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.client.event.RegisterShadersEvent;

/** Ink that climbs along painted cloth, and the mist above it, with the {@code moving_ink} shader. The cloth itself stays in pixels. */
final class MovingInk {
    /** What the shader knows the places of, in pixels: this far on each side, and from under the feet to the neck. The same numbers are in the shader. */
    private static final float SIDE = 20;
    private static final float TALL = 26;
    private static final float LOWEST = -1;
    /** From the ground to the neck. */
    private static final float NECK = 24;
    private static final int CHANNEL = 255;

    private static ShaderInstance shader;

    private static final class Type extends RenderType {
        private static final Function<ResourceLocation, RenderType> OVER = Util.memoize(texture -> create("ctdmod_moving_ink", DefaultVertexFormat.NEW_ENTITY, VertexFormat.Mode.QUADS, TRANSIENT_BUFFER_SIZE, true, false,
                CompositeState.builder().setShaderState(new ShaderStateShard(() -> shader)).setTextureState(new TextureStateShard(texture, false, false)).setCullState(NO_CULL).setLightmapState(LIGHTMAP)
                        .setLayeringState(VIEW_OFFSET_Z_LAYERING).createCompositeState(true)));

        private Type() {
            super("", DefaultVertexFormat.NEW_ENTITY, VertexFormat.Mode.QUADS, 0, false, false, () -> { }, () -> { });
        }
    }

    private MovingInk() {
    }

    static RenderType over(ResourceLocation texture) {
        return Type.OVER.apply(texture);
    }

    /** Where a point is on a body at rest, as a colour: the ink is one painting over all the panels, and stays on them when they move. */
    static int place(Vector3f point) {
        return FastColor.ARGB32.color(share((point.x * 16 + SIDE) / (2 * SIDE)), share((NECK - point.y * 16 - LOWEST) / TALL), 0);
    }

    private static int share(float value) {
        return Math.round(Mth.clamp(value, 0, 1) * CHANNEL);
    }

    @EventBusSubscriber(modid = CTDMod.MODID, bus = EventBusSubscriber.Bus.MOD, value = Dist.CLIENT)
    static final class Registration {
        private Registration() {
        }

        @SubscribeEvent
        static void onRegisterShaders(RegisterShadersEvent event) throws IOException {
            event.registerShader(new ShaderInstance(event.getResourceProvider(), ResourceLocation.fromNamespaceAndPath(CTDMod.MODID, "moving_ink"), DefaultVertexFormat.NEW_ENTITY), loaded -> shader = loaded);
        }
    }
}
