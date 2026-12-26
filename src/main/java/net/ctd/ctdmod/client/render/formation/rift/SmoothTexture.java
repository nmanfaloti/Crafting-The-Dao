package net.ctd.ctdmod.client.render.formation.rift;

import com.mojang.blaze3d.platform.GlStateManager;
import com.mojang.blaze3d.systems.RenderSystem;
import java.io.IOException;
import net.ctd.ctdmod.CTDMod;
import net.ctd.ctdmod.client.render.formation.FormationVertices;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.texture.SimpleTexture;
import net.minecraft.client.renderer.texture.TextureManager;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.packs.resources.ResourceManager;
import org.lwjgl.opengl.GL11;
import org.lwjgl.opengl.GL12;
import org.lwjgl.opengl.GL30;

/** A picture whose pixels are never seen: neither from very close, nor from far away, where it uses smaller copies. */
final class SmoothTexture extends SimpleTexture {
    private static final int SMALLER_COPIES = 5;

    private SmoothTexture(ResourceLocation location) {
        super(location);
    }

    /** Draws next with a picture of the formations. */
    static void use(String name) {
        ResourceLocation location =
                FormationVertices.formationTexture(ResourceLocation.fromNamespaceAndPath(CTDMod.MODID, name));
        TextureManager textures = Minecraft.getInstance().getTextureManager();
        if (!(textures.getTexture(location, null) instanceof SmoothTexture)) {
            textures.register(location, new SmoothTexture(location));
        }
        RenderSystem.setShaderTexture(0, location);
    }

    @Override
    public void load(ResourceManager resources) throws IOException {
        super.load(resources);
        if (RenderSystem.isOnRenderThreadOrInit()) {
            makeSmallerCopies();
        } else {
            RenderSystem.recordRenderCall(this::makeSmallerCopies);
        }
    }

    private void makeSmallerCopies() {
        bind();
        GlStateManager._texParameter(GL11.GL_TEXTURE_2D, GL12.GL_TEXTURE_MAX_LEVEL, SMALLER_COPIES);
        GL30.glGenerateMipmap(GL11.GL_TEXTURE_2D);
        setFilter(true, true);
    }
}
