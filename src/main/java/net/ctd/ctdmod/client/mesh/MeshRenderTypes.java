package net.ctd.ctdmod.client.mesh;

import net.ctd.ctdmod.client.vfx.CTDShaders;
import java.util.function.Function;

import com.mojang.blaze3d.vertex.DefaultVertexFormat;
import com.mojang.blaze3d.vertex.VertexFormat;

import net.minecraft.Util;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.resources.ResourceLocation;

/** How meshes are drawn: lit by the world, or as light added on top (engravings that shine). */
final class MeshRenderTypes extends RenderType {
    private static final int BUFFER = 1 << 18;

    /** @param smooth blended texels, or sharp pixels */
    record Skin(ResourceLocation texture, boolean smooth) {
    }

    static final Function<Skin, RenderType> LIT = Util.memoize(skin -> create("ctdmod_mesh",
            DefaultVertexFormat.NEW_ENTITY, VertexFormat.Mode.QUADS, BUFFER, true, false,
            CompositeState.builder()
                    .setShaderState(RENDERTYPE_ENTITY_CUTOUT_NO_CULL_SHADER)
                    .setTextureState(new TextureStateShard(skin.texture(), skin.smooth(), skin.smooth()))
                    .setCullState(NO_CULL)
                    .setLightmapState(LIGHTMAP)
                    .setOverlayState(OVERLAY)
                    .createCompositeState(true)));

    static final Function<Skin, RenderType> GLOW = Util.memoize(skin -> create("ctdmod_mesh_glow",
            DefaultVertexFormat.NEW_ENTITY, VertexFormat.Mode.QUADS, BUFFER, false, false,
            CompositeState.builder()
                    .setShaderState(RENDERTYPE_EYES_SHADER)
                    .setTextureState(new TextureStateShard(skin.texture(), skin.smooth(), skin.smooth()))
                    .setTransparencyState(ADDITIVE_TRANSPARENCY)
                    .setCullState(NO_CULL)
                    .setWriteMaskState(COLOR_WRITE)
                    .createCompositeState(false)));

    /** For a {@link MeshBuffer}: like {@link #LIT} with the shade of blocks, and {@link #GLOW} in the same pass. */
    static final Function<Skin, RenderType> KEPT = Util.memoize(skin -> create("ctdmod_mesh_kept",
            MeshBuffer.FORMAT, VertexFormat.Mode.QUADS, 0, false, false,
            CompositeState.builder()
                    .setShaderState(new ShaderStateShard(CTDShaders::mesh))
                    .setTextureState(new TextureStateShard(skin.texture(), skin.smooth(), skin.smooth()))
                    .setCullState(NO_CULL)
                    .setLightmapState(LIGHTMAP)
                    .createCompositeState(false)));

    private MeshRenderTypes(String name, VertexFormat format, VertexFormat.Mode mode, int size, boolean crumbling,
            boolean sort, Runnable setup, Runnable clear) {
        super(name, format, mode, size, crumbling, sort, setup, clear);
    }
}
