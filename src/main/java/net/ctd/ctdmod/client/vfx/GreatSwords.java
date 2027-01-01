package net.ctd.ctdmod.client.vfx;

import com.mojang.blaze3d.vertex.PoseStack;
import net.ctd.ctdmod.CTDMod;
import net.ctd.ctdmod.client.fx.FxBrush;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.resources.ResourceLocation;
import org.joml.Vector3f;

/** The sword of the sky of the Namgung, as large as one wants: that of tools/models3d/azure_sword.py. The graphics card keeps its model. */
public final class GreatSwords {
    /** From its point to its pommel, and to its guard, in blocks. */
    public static final float HIGH = 5.6f;
    public static final float BLADE = 4.1f;
    private static final ResourceLocation MODEL = ResourceLocation.fromNamespaceAndPath(CTDMod.MODID, "azure/sword");
    private static final RenderType SWORDS = SolidMeshes.type("ctdmod_great_swords", CTDShaders::azureSword);

    private GreatSwords() {
    }

    /**
     * Painted at once, under the light that is still being drawn.
     *
     * @param point where its point is, from the camera
     * @param grip  the way from its point to its grip, and {@code wide} the way its guard goes: of length 1, square to each other
     * @param heat  how much of its Qi runs over the blade, 0 to 1
     * @param shown 0 (gone) to 1
     */
    public static void paint(FxBrush fx, Vector3f point, Vector3f grip, Vector3f wide, float size, int rgb, float heat, float shown) {
        paint(fx.pose(), point, grip, wide, size, rgb, heat, shown);
    }

    /** The same, outside of the world: for a pose whose origin is the eye. */
    public static void paint(PoseStack pose, Vector3f point, Vector3f grip, Vector3f wide, float size, int rgb, float heat, float shown) {
        SolidMeshes.paint(pose, SWORDS, MODEL, point, grip, wide, size, rgb, heat, shown);
    }
}
