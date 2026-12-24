package net.ctd.ctdmod.client.render.formation;

import com.mojang.blaze3d.vertex.PoseStack;

import net.ctd.ctdmod.blockentity.formation.FormationAnimation;
import net.ctd.ctdmod.formation.DomeShape;
import net.ctd.ctdmod.formation.FormationCenter;
import net.ctd.ctdmod.formation.FormationFriends;
import net.ctd.ctdmod.formation.effect.SwordOrbit;
import net.ctd.ctdmod.formation.rune.RuneValues;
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
        followSight(center, animation);
        if (!animation.isVisible()) {
            return;
        }
        CirclePainter painter = new CirclePainter(poseStack, buffers, center.getLevel().getGameTime(), partialTick,
                animation.ready(partialTick));
        FormationCircles.of(animation.look()).draw(painter, animation.radius(), animation.circle(partialTick));
        RuneLayers runes = new RuneLayers(painter, animation.runes(), animation.radius(), center.getLevel());
        runes.draw();
        SwordLayer.draw(painter, animation.swords(), animation.radius(), center.getBlockPos(), center.getLevel(),
                runes.mixedColor(), animation.circle(partialTick));
        DoorLayer.draw(painter, center, animation.radius(), animation.circle(partialTick));
        GiantSwordLayer.draw(painter, center, animation.radius(), animation.circle(partialTick));
        LinkLayer.draw(painter, center, animation.circle(partialTick));
        WarningLayer.draw(painter, animation.warnings(), center.getBlockPos(), warningAlpha(center));
        if (animation.look().dome()) {
            Vec3 camera = Minecraft.getInstance().gameRenderer.getMainCamera().getPosition();
            Vec3 origin = Vec3.atBottomCenterOf(center.getBlockPos()).add(0, RunePicture.HEIGHT, 0);
            new FormationDome(painter, animation, camera.subtract(origin).toVector3f(), runes.mixedColor()).draw();
        }
    }

    /** Runes may make the warnings harder to see. */
    private static float warningAlpha(BlockEntity center) {
        return center instanceof FormationCenter formation
                ? formation.runner().runes().change(RuneValues.WARNING_VISIBILITY, 1, 1) : 1;
    }

    /** Runes may hide it from strangers. */
    private static void followSight(BlockEntity center, FormationAnimation animation) {
        if (center instanceof FormationCenter formation && formation.runner().isActive()) {
            animation.setHidden(!FormationFriends.seesCircle(formation.runner(), Minecraft.getInstance().player));
        }
    }

    /** Space taken by the circle and the dome. */
    static AABB bounds(BlockEntity center, FormationAnimation animation) {
        int radius = animation.radius();
        DomeShape dome = DomeShape.of(radius);
        boolean hasDome = animation.look().dome();
        float circle = FormationCircles.of(animation.look()).reach(radius);
        float reach = hasDome ? Math.max(circle, dome.reach()) : circle;
        float height = hasDome ? dome.height() : FormationCircles.of(animation.look()).height();
        if (animation.swords().count() > 0) {
            height = Math.max(height, SwordOrbit.TOP);
        }
        if (!animation.runes().runes().isEmpty()) {
            height = Math.max(height, RuneLayers.TOP);
        }
        return LinkLayer.extend(new AABB(center.getBlockPos()).inflate(reach, 0, reach)
                .expandTowards(0, height, 0), center);
    }
}
