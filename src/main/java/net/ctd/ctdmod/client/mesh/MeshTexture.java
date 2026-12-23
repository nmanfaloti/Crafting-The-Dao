package net.ctd.ctdmod.client.mesh;

import java.io.IOException;
import java.io.InputStream;

import com.mojang.blaze3d.platform.NativeImage;
import com.mojang.blaze3d.platform.TextureUtil;

import net.minecraft.client.renderer.texture.AbstractTexture;
import net.minecraft.client.renderer.texture.MipmapGenerator;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.packs.resources.ResourceManager;

/**
 * The texture of a mesh. A smooth one has its own mipmaps, not to shimmer from afar; a pixelated one is drawn as it is.
 */
final class MeshTexture extends AbstractTexture {
    private static final int LEVELS = 5;

    private final ResourceLocation file;
    private final boolean smooth;

    MeshTexture(ResourceLocation file, boolean smooth) {
        this.file = file;
        this.smooth = smooth;
    }

    @Override
    public void load(ResourceManager resources) throws IOException {
        NativeImage image;
        try (InputStream in = resources.open(file)) {
            image = NativeImage.read(in);
        }
        if (!smooth) {
            TextureUtil.prepareImage(getId(), image.getWidth(), image.getHeight());
            image.upload(0, 0, 0, 0, 0, image.getWidth(), image.getHeight(), false, false, false, true);
            return;
        }
        NativeImage[] levels = MipmapGenerator.generateMipLevels(new NativeImage[] {image}, LEVELS);
        TextureUtil.prepareImage(getId(), LEVELS, image.getWidth(), image.getHeight());
        for (int i = 0; i < levels.length; i++) {
            NativeImage level = levels[i];
            level.upload(i, 0, 0, 0, 0, level.getWidth(), level.getHeight(), true, false, true, true);
        }
    }
}
