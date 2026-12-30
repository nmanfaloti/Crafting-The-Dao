package net.ctd.ctdmod.client.mesh;

import java.io.BufferedReader;
import java.io.IOException;
import java.util.HashMap;
import java.util.HashSet;
import java.util.IdentityHashMap;
import java.util.Map;
import java.util.Set;
import java.util.stream.Stream;

import com.mojang.blaze3d.vertex.PoseStack;

import net.ctd.ctdmod.CTDMod;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.LightTexture;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.client.renderer.texture.TextureManager;
import net.minecraft.client.resources.metadata.texture.TextureMetadataSection;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.packs.resources.Resource;
import net.minecraft.server.packs.resources.ResourceManager;
import net.neoforged.fml.ModList;
import net.neoforged.neoforge.client.event.RegisterClientReloadListenersEvent;
import net.minecraft.server.packs.resources.ResourceManagerReloadListener;

/**
 * Every mesh of {@code assets/<namespace>/models/mesh/}, by path without extension: {@code ctdmod:pill/healing}
 * is {@code models/mesh/pill/healing.obj} with {@code textures/mesh/pill/healing.png}, and optionally
 * <ul>
 * <li>{@code healing_glow.png}: what shines (see {@link #renderGlow}),</li>
 * <li>{@code healing_far.obj}: a lighter version drawn from a distance.</li>
 * </ul>
 * Textures are smooth, unless their {@code .mcmeta} says {@code "blur": false}: then their pixels stay sharp,
 * and the mesh is shaded like blocks.
 */
public final class Meshes {
    private static final String FOLDER = "models/mesh";
    private static final String SUFFIX = ".obj";
    private static final String FAR = "_far";
    private static final String GLOW = "_glow";

    private static final Map<ResourceLocation, Mesh> MESHES = new HashMap<>();
    /** Those kept on the graphics card, made when first drawn. */
    private static final Map<Mesh, MeshBuffer> KEPT = new IdentityHashMap<>();
    /** Shader packs replace Minecraft's shaders and do not know ours: solid things would vanish. */
    private static final boolean SHADER_PACKS = Stream.of("iris", "oculus").anyMatch(ModList.get()::isLoaded);
    private static final Set<ResourceLocation> GLOWING = new HashSet<>();
    private static final Set<ResourceLocation> PIXELATED = new HashSet<>();

    private Meshes() {
    }

    public static void register(RegisterClientReloadListenersEvent event) {
        event.registerReloadListener((ResourceManagerReloadListener) Meshes::load);
    }

    private static void load(ResourceManager resources) {
        MESHES.clear();
        KEPT.values().forEach(MeshBuffer::close);
        KEPT.clear();
        GLOWING.clear();
        PIXELATED.clear();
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
            if (isPixelated(resources, texture(id))) {
                PIXELATED.add(texture(id));
            }
        }
        CTDMod.LOGGER.info("Loaded {} meshes", MESHES.size());
    }

    private static boolean isPixelated(ResourceManager resources, ResourceLocation texture) {
        try {
            var file = resources.getResource(texture);
            return file.isPresent() && file.get().metadata().getSection(TextureMetadataSection.SERIALIZER)
                    .map(settings -> !settings.isBlur()).orElse(false);
        } catch (IOException | RuntimeException e) {
            CTDMod.LOGGER.error("Could not read the settings of {}", texture, e);
            return false;
        }
    }

    private static ResourceLocation texture(ResourceLocation id) {
        return id.withPath(path -> "textures/mesh/" + path + ".png");
    }

    /**
     * Draws a big mesh in the world from a block entity renderer: like {@link #render} then {@link #renderHeat}, but the
     * graphics card keeps the mesh.
     */
    public static void renderKept(ResourceLocation id, boolean far, Heat heat, PoseStack pose, MultiBufferSource buffers, int light, int overlay) {
        // Other buffers want the points themselves, to draw the cracks of a block being broken
        boolean plain = buffers instanceof MultiBufferSource.BufferSource;
        if (SHADER_PACKS || !plain || !PIXELATED.contains(texture(id))) {
            render(id, far, pose, buffers, light, overlay);
            renderHeat(id, far, heat, pose, buffers);
            return;
        }
        Mesh mesh = mesh(id, far);
        if (mesh != null) {
            KEPT.computeIfAbsent(mesh, MeshBuffer::new).draw(type(MeshRenderTypes.KEPT, id), pose.last().pose(), light, heat);
        }
    }

    /** The points of a mesh, for who draws them in their own way. */
    public static java.util.Optional<Mesh> find(ResourceLocation id, boolean far) {
        return java.util.Optional.ofNullable(mesh(id, far));
    }

    /** A mesh that the graphics card keeps, for who draws it in their own way. */
    public static java.util.Optional<MeshBuffer> kept(ResourceLocation id, boolean far) {
        return find(id, far).map(mesh -> KEPT.computeIfAbsent(mesh, MeshBuffer::new));
    }

    private static Mesh mesh(ResourceLocation id, boolean far) {
        return far ? MESHES.getOrDefault(id.withSuffix(FAR), MESHES.get(id)) : MESHES.get(id);
    }

    /** Draws a mesh with its origin at the pose's. {@code far}: use the lighter version if there is one. */
    public static void render(ResourceLocation id, boolean far, PoseStack pose, MultiBufferSource buffers, int light, int overlay) {
        Mesh mesh = mesh(id, far);
        if (mesh != null) {
            mesh.render(pose.last(), buffers.getBuffer(type(MeshRenderTypes.LIT, id)), -1, light, overlay,
                    PIXELATED.contains(texture(id)));
        }
    }

    /** Makes the mesh glow like hot metal (see {@link Mesh#renderHeat}), over what {@link #render} drew. */
    private static void renderHeat(ResourceLocation id, boolean far, Heat heat, PoseStack pose, MultiBufferSource buffers) {
        Mesh mesh = mesh(id, far);
        if (mesh != null && heat.strength() > 0) {
            mesh.renderHeat(pose.last(), buffers.getBuffer(type(MeshRenderTypes.GLOW, id)), heat.rgb(), heat.strength(), heat.height());
        }
    }

    /** Adds the light of what shines on the mesh, if anything does. */
    public static void renderGlow(ResourceLocation id, float strength, PoseStack pose, MultiBufferSource buffers) {
        Mesh mesh = MESHES.get(id);
        if (mesh != null && strength > 0 && GLOWING.contains(id)) {
            int level = Math.min(255, Math.round(strength * 255));
            int color = 0xFF000000 | level << 16 | level << 8 | level;
            mesh.render(pose.last(), buffers.getBuffer(type(MeshRenderTypes.GLOW, id.withSuffix(GLOW))), color,
                    LightTexture.FULL_BRIGHT, OverlayTexture.NO_OVERLAY, false);
        }
    }

    private static RenderType type(java.util.function.Function<MeshRenderTypes.Skin, RenderType> kind, ResourceLocation id) {
        ResourceLocation file = texture(id);
        boolean smooth = !PIXELATED.contains(file);
        load(file, smooth);
        return kind.apply(new MeshRenderTypes.Skin(file, smooth));
    }

    private static void load(ResourceLocation file, boolean smooth) {
        TextureManager textures = Minecraft.getInstance().getTextureManager();
        if (!(textures.getTexture(file, null) instanceof MeshTexture)) {
            textures.register(file, new MeshTexture(file, smooth));
        }
    }

    /** Gives mipmaps to a smooth picture that a model made elsewhere uses. To call before drawing it. */
    public static void loadSmooth(ResourceLocation file) {
        load(file, true);
    }
}
