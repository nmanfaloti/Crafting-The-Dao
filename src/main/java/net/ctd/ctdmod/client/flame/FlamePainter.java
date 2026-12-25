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

/** Draws a flame the same way everywhere: in a brazier, as a seed, in the inner world, or gathered in a hand. */
public final class FlamePainter {
    /** Where the fire of a flame is. */
    private enum Fire {
        /** A tongue of fire, with the shape in front of it. */
        TONGUE,
        /** All round the shape, which is its heart. */
        AROUND,
        /** The shape is the fire. */
        SHAPE
    }

    /**
     * How a {@link FlameForm} is drawn. Sizes are compared to the flame, heights go from 0 at its foot to 2 at its top.
     *
     * @param shape  the effect that gives the form, or null
     * @param size   of the shape in a burning flame
     * @param height of the shape in a burning flame
     * @param core   what is seen when the flame is gathered
     */
    private record Style(Fire fire, Effect shape, float size, float height, Effect core) {
    }

    private static final Map<FlameForm, Style> STYLES = new EnumMap<>(Map.ofEntries(
            Map.entry(FlameForm.PLAIN, new Style(Fire.TONGUE, null, 0, 0, Effect.FIRE)),
            Map.entry(FlameForm.EMBERS, new Style(Fire.TONGUE, Effect.EMBERS, 0.9f, 0.8f, Effect.FIRE)),
            Map.entry(FlameForm.BEAST, new Style(Fire.SHAPE, Effect.BEAST, 1, 1, Effect.BEAST)),
            Map.entry(FlameForm.BUTTERFLY, new Style(Fire.AROUND, Effect.BUTTERFLY, 0.4f, 1, Effect.BUTTERFLY)),
            Map.entry(FlameForm.LOTUS, new Style(Fire.AROUND, Effect.BLOSSOM, 0.5f, 0.9f, Effect.BLOSSOM)),
            Map.entry(FlameForm.SEA, new Style(Fire.SHAPE, Effect.SURGE, 1, 1, Effect.SURGE)),
            Map.entry(FlameForm.SERPENT, new Style(Fire.SHAPE, Effect.SERPENT, 1, 1, Effect.SERPENT)),
            Map.entry(FlameForm.FROST, new Style(Fire.SHAPE, Effect.FROST, 1, 1, Effect.FROST)),
            Map.entry(FlameForm.STORM, new Style(Fire.SHAPE, Effect.STORM, 1, 1, Effect.STORM)),
            Map.entry(FlameForm.STARRY, new Style(Fire.SHAPE, Effect.STARRY, 1, 1, Effect.STARRY)),
            Map.entry(FlameForm.LIFE, new Style(Fire.SHAPE, Effect.LIFE, 1, 1, Effect.LIFE)),
            Map.entry(FlameForm.VOID, new Style(Fire.SHAPE, Effect.VOID, 1, 1, Effect.VOID)),
            Map.entry(FlameForm.PURITY, new Style(Fire.AROUND, Effect.PURITY, 0.55f, 0.9f, Effect.PURITY))));

    /** The fire round a gathered flame, compared to it. */
    private static final float GATHERED_FIRE = 1.6f;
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

    public static int accent(AlchemyFlame flame) {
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
        switch (style.fire()) {
            case TONGUE -> canvas.draw(Effect.FIRE, half, half, flame.color(), strength, seed);
            case AROUND -> {
                canvas.draw(Effect.BLAZE, half, half, flame.color(), strength, seed * 2);
                canvas.draw(Effect.BLAZE, half, half, accent(flame), strength, seed * 2 + 1);
            }
            case SHAPE -> { }
        }
        canvas.draw(Effect.SPARKS, half, half, flame.color(), SPARKS_STRENGTH * strength * power, seed);
        if (style.shape() != null) {
            canvas.draw(style.shape(), half * style.height(), half * style.size(), accent(flame), strength, seed);
        }
    }

    /** A flame gathered in a hand, centred on the pose. */
    public static void gathered(AlchemyFlame flame, PoseStack pose, MultiBufferSource buffers, float size, float strength, int seed) {
        Effect core = style(flame).core();
        if (style(flame).fire() == Fire.AROUND) {
            Aura.draw(Effect.BLAZE, pose, buffers, 0, 0, 0, size * GATHERED_FIRE, 0, flame.color(), 0.8f * strength, seed * 2);
            Aura.draw(Effect.BLAZE, pose, buffers, 0, 0, 0, size * GATHERED_FIRE, 0, accent(flame), 0.8f * strength, seed * 2 + 1);
        }
        Aura.draw(Effect.GLOW, pose, buffers, 0, 0, 0, size * 1.9f, 0, flame.color(), 0.6f * strength, seed);
        Aura.draw(core, pose, buffers, 0, 0, 0, size, 0, core == Effect.FIRE ? flame.color() : accent(flame), strength, seed);
        Aura.draw(Effect.SPARKS, pose, buffers, 0, 0, 0, size * 1.3f, 0, flame.color(), 0.8f * strength, seed);
    }
}
