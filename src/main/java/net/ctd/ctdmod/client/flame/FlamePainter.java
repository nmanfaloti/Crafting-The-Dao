package net.ctd.ctdmod.client.flame;

import java.util.EnumMap;
import java.util.Map;

import com.mojang.blaze3d.vertex.PoseStack;

import net.ctd.ctdmod.alchemy.AlchemyFlame;
import net.ctd.ctdmod.alchemy.flame.FlameForm;
import net.ctd.ctdmod.client.vfx.Aura;
import net.ctd.ctdmod.client.vfx.Aura.Effect;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.util.Mth;

/** Draws a flame the same way everywhere: in a brazier, as a seed, in the inner world, or flying at an enemy. */
public final class FlamePainter {
    /**
     * How a {@link FlameForm} is drawn. Sizes are compared to the flame, heights go from 0 at its foot to 2 at its top.
     *
     * @param shape  the effect added to the fire, or null
     * @param size   of the shape in a burning flame
     * @param height of the shape in a burning flame
     * @param core   what flies when the flame is thrown
     */
    private record Style(Effect shape, float size, float height, Effect core) {
    }

    private static final Map<FlameForm, Style> STYLES = new EnumMap<>(Map.of(
            FlameForm.PLAIN, new Style(null, 0, 0, Effect.ORB),
            FlameForm.EMBERS, new Style(Effect.EMBERS, 0.9f, 0.8f, Effect.ORB),
            FlameForm.BEAST, new Style(Effect.BEAST, 0.5f, 0.72f, Effect.BEAST),
            FlameForm.BUTTERFLY, new Style(Effect.BUTTERFLY, 0.42f, 1.25f, Effect.BUTTERFLY)));

    private static final float FIRE_STRENGTH = 0.8f;
    private static final float GLOW_STRENGTH = 0.4f;
    private static final float SPARKS_STRENGTH = 0.7f;
    /** Size of a flame that gives almost nothing, compared to its full size. */
    private static final float WEAKEST = 0.55f;

    /** Receives each effect of a flame: its height above the foot, and its half size, in blocks. */
    @FunctionalInterface
    public interface Canvas {
        void draw(Effect effect, float y, float size, int rgb, float strength, int seed);
    }

    private FlamePainter() {
    }

    private static Style style(AlchemyFlame flame) {
        return STYLES.get(flame.carried().map(AlchemyFlame.Carried::form).orElse(FlameForm.PLAIN));
    }

    private static int accent(AlchemyFlame flame) {
        return flame.carried().map(AlchemyFlame.Carried::accent).orElse(flame.color());
    }

    /** A canvas that draws upright, facing the viewer, with the foot of the flame at this place of the pose. */
    public static Canvas upright(PoseStack pose, MultiBufferSource buffers, float x, float y, float z) {
        return (effect, height, size, rgb, strength, seed) ->
                Aura.draw(effect, pose, buffers, x, y + height, z, size, 0, rgb, strength, seed);
    }

    /**
     * A burning flame.
     *
     * @param size     half its height, in blocks, at full power
     * @param power    share of its power it gives, 0 to 1
     * @param strength of its light, 0 to 1
     */
    public static void burning(AlchemyFlame flame, Canvas canvas, float size, float power, float strength, int seed) {
        float half = size * Mth.lerp(power, WEAKEST, 1);
        Style style = style(flame);
        canvas.draw(Effect.GLOW, half * 0.6f, half * 1.1f, flame.color(), GLOW_STRENGTH * strength, seed);
        canvas.draw(Effect.FLAME, half, half, flame.color(), FIRE_STRENGTH * strength, seed);
        canvas.draw(Effect.SPARKS, half, half, flame.color(), SPARKS_STRENGTH * strength * power, seed);
        if (style.shape() != null) {
            canvas.draw(style.shape(), half * style.height(), half * style.size(), accent(flame), strength, seed);
        }
    }

    /** A flame gathered into a missile, centred on the pose. */
    public static void gathered(AlchemyFlame flame, PoseStack pose, MultiBufferSource buffers, float size, float strength, int seed) {
        Effect core = style(flame).core();
        Aura.draw(Effect.GLOW, pose, buffers, 0, 0, 0, size * 1.9f, 0, flame.color(), 0.6f * strength, seed);
        Aura.draw(core, pose, buffers, 0, 0, 0, size, 0, core == Effect.ORB ? flame.color() : accent(flame), strength, seed);
        Aura.draw(Effect.SPARKS, pose, buffers, 0, 0, 0, size * 1.3f, 0, flame.color(), 0.8f * strength, seed);
    }
}
