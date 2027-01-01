package net.ctd.ctdmod.client.vfx;

import net.ctd.ctdmod.CTDMod;
import net.ctd.ctdmod.client.fx.FxBrush;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.resources.ResourceLocation;
import org.joml.Vector3f;

/** The spears of an army without its soldiers, for the arts of the Yang. The graphics card keeps their models: hundreds of them cost next to nothing. */
public final class WarPikes {
    /** Height of a spear, in blocks. */
    public static final float HIGH = 3.4f;

    /** Those of tools/models3d/war_pikes.py. */
    public enum Model {
        /** Standing on its butt at the origin. */
        PIKE("pike"),
        /** The same with a banner that flies towards X. */
        BANNER("banner"),
        /** Sixteen, points down, over a square of four blocks. The lowest point is at the height of the origin. */
        RAIN("rain"),
        /** The front of a charge towards X, six blocks wide, its points a little ahead of the origin. */
        CHARGE("charge"),
        /** What a battle left on a quarter of the ground around the origin, from X towards Z, 27 to 45 blocks away. */
        FIELD("field");

        private final ResourceLocation id;

        Model(String name) {
            id = ResourceLocation.fromNamespaceAndPath(CTDMod.MODID, "war/" + name);
        }
    }

    private static final RenderType PIKES = SolidMeshes.type("ctdmod_war_pikes", CTDShaders::warPike);

    private WarPikes() {
    }

    /**
     * Painted at once, under the light that is still being drawn.
     *
     * @param at    the origin of the model, from the camera
     * @param along where the points look, and {@code ahead} the X of the model: of length 1, square to each other
     * @param heat  how much the blades burn, 0 to 1
     * @param shown 0 (gone) to 1
     */
    public static void paint(FxBrush fx, Model model, Vector3f at, Vector3f along, Vector3f ahead, float size, int rgb, float heat, float shown) {
        SolidMeshes.paint(fx.pose(), PIKES, model.id, at, along, ahead, size, rgb, heat, shown);
    }
}
