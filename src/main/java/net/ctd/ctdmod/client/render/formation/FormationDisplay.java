package net.ctd.ctdmod.client.render.formation;

import com.mojang.blaze3d.vertex.PoseStack;

import net.ctd.ctdmod.blockentity.formation.FormationAnimation;
import net.ctd.ctdmod.formation.DomeShape;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;

/** Draws the great circle and the dome around the centre of a formation, whatever it is built with. */
final class FormationDisplay {
    private FormationDisplay() {}

    /** Draws what the animation shows now, around the origin of the pose. */
    static void draw(BlockEntity center, FormationAnimation animation, float partialTick, PoseStack poseStack,
            MultiBufferSource buffers) {
        if (!animation.isVisible()) {
            return;
        }
        CirclePainter painter = new CirclePainter(poseStack, buffers, center.getLevel().getGameTime(), partialTick,
                animation.ready(partialTick));
        FormationCircles.of(animation.look()).draw(painter, animation.radius(), animation.circle(partialTick));
        if (animation.look().dome()) {
            Vec3 camera = Minecraft.getInstance().gameRenderer.getMainCamera().getPosition();
            Vec3 origin = Vec3.atBottomCenterOf(center.getBlockPos()).add(0, RunePicture.HEIGHT, 0);
            new FormationDome(painter, animation, camera.subtract(origin).toVector3f()).draw();
        }
    }

    /** Space taken by the circle and the dome. */
    static AABB bounds(BlockEntity center, FormationAnimation animation) {
        int radius = animation.radius();
        DomeShape dome = DomeShape.of(radius);
        boolean hasDome = animation.look().dome();
        float circle = FormationCircles.of(animation.look()).reach(radius);
        float reach = hasDome ? Math.max(circle, dome.reach()) : circle;
        float height = hasDome ? dome.height() : CirclePainter.LIGHT_HEIGHT;
        return new AABB(center.getBlockPos()).inflate(reach, 0, reach).expandTowards(0, height, 0);
    }
}
