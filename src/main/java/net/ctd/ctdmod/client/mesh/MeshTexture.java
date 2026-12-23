package net.ctd.ctdmod.client.mesh;

import java.io.IOException;
import java.io.InputStream;

import com.mojang.blaze3d.platform.NativeImage;
import com.mojang.blaze3d.platform.TextureUtil;

import net.minecraft.client.renderer.texture.AbstractTexture;
import net.minecraft.client.renderer.texture.MipmapGenerator;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.packs.resources.ResourceManager;

/** The texture of a mesh, smooth up close and without shimmer from afar (it has its own mipmaps). */
final class MeshTexture extends AbstractTexture {
    private static final int LEVELS = 5;

    private final ResourceLocation file;

    MeshTexture(ResourceLocation file) {
        this.file = file;
    }

    @Override
    public void load(ResourceManager resources) throws IOException {
        NativeImage image;
        try (InputStream in = resources.open(file)) {
            image = NativeImage.read(in);
        }
        NativeImage[] levels = MipmapGenerator.generateMipLevels(new NativeImage[] {image}, LEVELS);
        TextureUtil.prepareImage(getId(), LEVELS, image.getWidth(), image.getHeight());
        for (int i = 0; i < levels.length; i++) {
            NativeImage level = levels[i];
            level.upload(i, 0, 0, 0, 0, level.getWidth(), level.getHeight(), true, false, true, true);
        }
    }
}
