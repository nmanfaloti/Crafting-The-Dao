package net.ctd.ctdmod.client.render.formation;

import com.mojang.blaze3d.vertex.DefaultVertexFormat;
import com.mojang.blaze3d.vertex.VertexFormat;

import net.minecraft.client.renderer.RenderStateShard;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.resources.ResourceLocation;

/** Render types of the formations that Minecraft does not have. */
final class FormationRenderTypes extends RenderStateShard {
    private static final int BUFFER_SIZE = 1536;

    private FormationRenderTypes() {
        super("", () -> {}, () -> {});
    }

    /** Light drawn over the world: ignores the light level, seen from both sides, with halos fading to nothing. */
    static RenderType glow(ResourceLocation texture) {
        return RenderType.create("ctdmod_formation_glow", DefaultVertexFormat.BLOCK, VertexFormat.Mode.QUADS,
                BUFFER_SIZE, false, true, RenderType.CompositeState.builder()
                        .setShaderState(RENDERTYPE_BEACON_BEAM_SHADER)
                        .setTextureState(new TextureStateShard(texture, true, false))
                        .setTransparencyState(TRANSLUCENT_TRANSPARENCY)
                        .setCullState(NO_CULL)
                        .setWriteMaskState(COLOR_WRITE)
                        .createCompositeState(false));
    }
}
