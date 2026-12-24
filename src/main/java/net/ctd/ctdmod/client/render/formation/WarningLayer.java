package net.ctd.ctdmod.client.render.formation;

import net.ctd.ctdmod.blockentity.formation.WarningAnimation;
import net.ctd.ctdmod.blockentity.formation.WarningAnimation.Warning;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.core.BlockPos;
import net.minecraft.util.Mth;
import net.minecraft.world.phys.Vec3;

/**
 * Draws the circles on the ground where something is about to hit: a ring closes on a mark. The picture comes from
 * {@code art/formations/thunder_textures.py}.
 */
final class WarningLayer {
    private static final RenderType MARK = CirclePainter.glow("thunder_mark");
    /** Parts of the picture: the mark, then the ring. */
    private static final int PARTS = 2;
    private static final float SIZE = 3.4f;
    private static final float RING_START = 2;
    /** Over the ground, not to be hidden by it. */
    private static final float HEIGHT = 0.03f;

    private WarningLayer() {
    }

    /** @param alpha how well they are seen */
    static void draw(CirclePainter painter, WarningAnimation warnings, BlockPos center, float alpha) {
        Vec3 origin = Vec3.atBottomCenterOf(center);
        for (Warning warning : warnings.all()) {
            Vec3 place = warning.place().subtract(origin);
            float progress = warning.progress(painter.partialTick());
            float strength = warning.strength(painter.partialTick()) * alpha;
            painter.poseStack().pushPose();
            painter.poseStack().translate(place.x, place.y + HEIGHT, place.z);
            painter.tile(MARK, 0, 0, SIZE, 0, PARTS, strength * Mth.lerp(progress, 0.4f, 1));
            painter.tile(MARK, 0, 0, SIZE * Mth.lerp(progress, RING_START, 1), 1, PARTS, strength * progress);
            painter.poseStack().popPose();
        }
    }
}
