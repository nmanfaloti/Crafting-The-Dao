package net.ctd.ctdmod.client.flame.field;

import com.mojang.blaze3d.vertex.PoseStack;

import net.ctd.ctdmod.alchemy.AlchemyFlame;
import net.ctd.ctdmod.alchemy.flame.FlameField;
import net.ctd.ctdmod.client.flame.FlamePainter;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.util.Mth;

/** Draws one kind of attack that burns in a field. One is made for each kind, and keeps nothing of a field but what is slow to find. */
public interface FieldPainter<A extends FlameField.Attack> {
    /**
     * An attack being drawn.
     *
     * @param pose    at the field, along the axes of the world
     * @param solid   for what hides what is behind it
     * @param buffers for lights
     */
    record Scene(FlameField field, AlchemyFlame flame, float age, float partialTick, PoseStack pose, MultiBufferSource solid, MultiBufferSource buffers, int seed) {
        public int rgb() {
            return flame.color();
        }

        public int accent() {
            return FlamePainter.accent(flame);
        }

        /** Size of the attack compared to what its JSON says. */
        public float size() {
            return field.size();
        }

        /** A number that is always the same for this field, 0 to 1. */
        public float chance(int index) {
            float n = Mth.sin(index * 91.7f + seed * 13.1f) * 43758.547f;
            return n - Mth.floor(n);
        }
    }

    void paint(A attack, Scene scene);
}
