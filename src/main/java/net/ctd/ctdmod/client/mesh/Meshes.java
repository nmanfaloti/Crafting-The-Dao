package net.ctd.ctdmod.client.mesh;

import java.io.BufferedReader;
import java.io.IOException;
import java.util.HashMap;
import java.util.HashSet;
import java.util.Map;
import java.util.Set;

import com.mojang.blaze3d.vertex.PoseStack;

import net.ctd.ctdmod.CTDMod;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.LightTexture;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.renderer.texture.AbstractTexture;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.client.renderer.texture.TextureManager;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.packs.resources.Resource;
import net.minecraft.server.packs.resources.ResourceManager;
import net.neoforged.neoforge.client.event.RegisterClientReloadListenersEvent;
import net.minecraft.server.packs.resources.ResourceManagerReloadListener;

/**
 * Every mesh of {@code assets/<namespace>/models/mesh/}, by path without extension: {@code ctdmod:pill/healing}
 * is {@code models/mesh/pill/healing.obj} with {@code textures/mesh/pill/healing.png}, and optionally
 * <ul>
 * <li>{@code healing_glow.png}: what shines (see {@link #renderGlow}),</li>
 * <li>{@code healing_far.obj}: a lighter version drawn from a distance.</li>
 * </ul>
 */
public final class Meshes {
    private static final String FOLDER = "models/mesh";
    private static final String SUFFIX = ".obj";
    private static final String FAR = "_far";
    private static final String GLOW = "_glow";

    private static final Map<ResourceLocation, Mesh> MESHES = new HashMap<>();
    private static final Set<ResourceLocation> GLOWING = new HashSet<>();

    private Meshes() {
    }

    public static void register(RegisterClientReloadListenersEvent event) {
        event.registerReloadListener((ResourceManagerReloadListener) Meshes::load);
    }

    private static void load(ResourceManager resources) {
        MESHES.clear();
        GLOWING.clear();
        for (Map.Entry<ResourceLocation, Resource> file
                : resources.listResources(FOLDER, path -> path.getPath().endsWith(SUFFIX)).entrySet()) {
            String path = file.getKey().getPath();
            ResourceLocation id = file.getKey().withPath(path.substring(FOLDER.length() + 1, path.length() - SUFFIX.length()));
            try (BufferedReader reader = file.getValue().openAsReader()) {
                MESHES.put(id, Mesh.parse(reader));
            } catch (IOException | RuntimeException e) {
                CTDMod.LOGGER.error("Could not read mesh {}", file.getKey(), e);
            }
            if (resources.getResource(texture(id.withSuffix(GLOW))).isPresent()) {
                GLOWING.add(id);
            }
        }
        CTDMod.LOGGER.info("Loaded {} meshes", MESHES.size());
    }

    private static ResourceLocation texture(ResourceLocation id) {
        return id.withPath(path -> "textures/mesh/" + path + ".png");
    }

    /** Draws a mesh with its origin at the pose's. {@code far}: use the lighter version if there is one. */
    public static void render(ResourceLocation id, boolean far, PoseStack pose, MultiBufferSource buffers, int light, int overlay) {
        Mesh mesh = far ? MESHES.getOrDefault(id.withSuffix(FAR), MESHES.get(id)) : MESHES.get(id);
        if (mesh != null) {
            mesh.render(pose.last(), buffers.getBuffer(type(MeshRenderTypes.LIT, id)), -1, light, overlay);
        }
    }

    /** Adds the light of what shines on the mesh, if anything does. */
    public static void renderGlow(ResourceLocation id, float strength, PoseStack pose, MultiBufferSource buffers) {
        Mesh mesh = MESHES.get(id);
        if (mesh != null && strength > 0 && GLOWING.contains(id)) {
            int level = Math.min(255, Math.round(strength * 255));
            int color = 0xFF000000 | level << 16 | level << 8 | level;
            mesh.render(pose.last(), buffers.getBuffer(type(MeshRenderTypes.GLOW, id.withSuffix(GLOW))), color,
                    LightTexture.FULL_BRIGHT, OverlayTexture.NO_OVERLAY);
        }
    }

    private static RenderType type(java.util.function.Function<ResourceLocation, RenderType> kind, ResourceLocation id) {
        ResourceLocation file = texture(id);
        TextureManager textures = Minecraft.getInstance().getTextureManager();
        AbstractTexture known = textures.getTexture(file, null);
        if (!(known instanceof MeshTexture)) {
            textures.register(file, new MeshTexture(file));
        }
        return kind.apply(file);
    }
}
