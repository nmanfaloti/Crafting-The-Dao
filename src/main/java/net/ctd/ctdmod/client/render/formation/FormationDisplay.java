package net.ctd.ctdmod.client.render.formation;

import com.mojang.blaze3d.vertex.PoseStack;

import net.ctd.ctdmod.blockentity.formation.FormationAnimation;
import net.ctd.ctdmod.client.multiblock.GhostVertexConsumer;
import net.ctd.ctdmod.formation.DomeShape;
import net.ctd.ctdmod.formation.FormationCenter;
import net.ctd.ctdmod.formation.FormationSight;
import net.ctd.ctdmod.formation.brief.BriefCenter;
import net.ctd.ctdmod.formation.effect.SwordOrbit;
import net.ctd.ctdmod.formation.rune.RuneValues;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;

/** Draws the great circle and the dome around the centre of a formation, whatever it is built with. */
final class FormationDisplay {
    private static final float BREACHED_LIGHT = 0.6f;
    private static final float BREACHED_ALPHA = 0.85f;
    /** The edge of the zone appears from this share of the activation on. */
    private static final float LIMIT_START = 0.5f;

    private FormationDisplay() {}

    /** Draws what the animation shows now, around the origin of the pose. */
    static void draw(BlockEntity center, FormationAnimation animation, float partialTick, PoseStack poseStack,
            MultiBufferSource buffers) {
        followSight(center, animation);
        if (animation.isClosed()) {
            return;
        }
        PoseStack place = new PoseStack(); // The other one will have moved
        place.last().pose().set(poseStack.last().pose());
        place.last().normal().set(poseStack.last().normal());
        FormationBatches.drawLight(buffers, () -> drawLight(center, animation, partialTick, place, buffers));
    }

    private static void drawLight(BlockEntity center, FormationAnimation animation, float partialTick,
            PoseStack poseStack, MultiBufferSource buffers) {
        CirclePainter painter = painter(center, animation, partialTick, poseStack, buffers);
        FormationCircle circle = FormationCircles.of(animation.look());
        RuneLayers runes = new RuneLayers(painter, animation.runes(), animation.radius(), center.getLevel());
        if (animation.isShown()) {
            circle.draw(painter, animation.radius(), animation.circle(partialTick));
            float limit = CirclePainter.part(animation.circle(partialTick), LIMIT_START, 1);
            painter.limitLine(circle.limitLine(), animation.zone().form(), limit, FusionRibbon.holeIn(center));
            runes.draw();
            LinkLayer.draw(painter, center, animation.circle(partialTick));
            FusionRibbon.draw(painter, center, animation.circle(partialTick));
            if (animation.isBreached()) {
                CrackLayer.draw(painter, animation.radius(), center.getBlockPos());
            }
        }
        if (animation.isVisible()) {
            circle.drawDangers(painter, animation.radius(), animation.height(), animation.circle(partialTick));
            DoorLayer.draw(painter, center, animation.zone().form(), animation.circle(partialTick));
            WarningLayer.draw(painter, animation.warnings(), center.getBlockPos(), warningAlpha(center));
        }
        SwordSight swords = SwordSight.from(Vec3.atBottomCenterOf(center.getBlockPos()), animation.swordDistance());
        SwordLayer.draw(painter, animation.swords(), animation.radius(), center.getBlockPos(), center.getLevel(),
                runes.mixedColor(), animation.circle(partialTick),
                animation.sight() != FormationSight.DANGERS, swords);
        GiantSwordLayer.draw(painter, center, animation.radius(), animation.circle(partialTick), swords);
        if (animation.look().dome() && animation.isShown()) {
            Vec3 camera = Minecraft.getInstance().gameRenderer.getMainCamera().getPosition();
            Vec3 origin = Vec3.atBottomCenterOf(center.getBlockPos()).add(0, RunePicture.HEIGHT, 0);
            new FormationDome(painter, animation, camera.subtract(origin).toVector3f(), runes.mixedColor()).draw();
        }
    }

    /** A breached formation is dull and does not move. */
    private static CirclePainter painter(BlockEntity center, FormationAnimation animation, float partialTick,
            PoseStack poseStack, MultiBufferSource buffers) {
        long time = animation.time(center.getLevel().getGameTime());
        float limit = (float) animation.zone().reach();
        return animation.isBreached()
                ? new CirclePainter(poseStack, type -> new GhostVertexConsumer(buffers.getBuffer(type), BREACHED_LIGHT,
                        BREACHED_LIGHT, BREACHED_LIGHT, BREACHED_ALPHA), time, 0, 0, limit, null)
                : new CirclePainter(poseStack, buffers, time, partialTick, animation.ready(partialTick), limit,
                        center instanceof BriefCenter brief ? Countdown.of(brief, partialTick) : null);
    }

    /** Runes may make the warnings harder to see. */
    private static float warningAlpha(BlockEntity center) {
        return center instanceof FormationCenter formation
                ? formation.runner().runes().change(RuneValues.WARNING_VISIBILITY, 1, 1) : 1;
    }

    /** Runes may hide it from strangers, and its friends may mask it. */
    static void followSight(BlockEntity center, FormationAnimation animation) {
        if (center instanceof FormationCenter formation
                && (formation.runner().isActive() || formation.runner().isBreached())) {
            Player player = Minecraft.getInstance().player;
            animation.setSight(FormationSight.of(formation.runner(), player),
                    FormationSight.swordDistance(formation.runner(), player));
        }
    }

    /**
     * Whether it is drawn from where the camera is. The distance counts from the edge of the zone: a large formation
     * must not vanish in front of someone who stands near its edge.
     */
    static boolean isNear(BlockEntity center, FormationAnimation animation, Vec3 camera, int viewDistance) {
        return center.getBlockPos().getCenter().closerThan(camera, viewDistance + animation.zone().reach());
    }

    /** Space taken by the circle, the edge of the zone and the dome. */
    static AABB bounds(BlockEntity center, FormationAnimation animation) {
        return animation.bounds(center.getLevel().getGameTime(), () -> measure(center, animation));
    }

    private static AABB measure(BlockEntity center, FormationAnimation animation) {
        DomeShape dome = DomeShape.of(animation.zone());
        boolean hasDome = animation.look().dome();
        float circle = Math.max(FormationCircles.of(animation.look()).reach(animation.radius()),
                (float) animation.zone().reach() + CirclePainter.LIMIT_WIDTH / 2);
        float reach = hasDome ? Math.max(circle, dome.reach()) : circle;
        float height = hasDome ? dome.height() : FormationCircles.of(animation.look()).height(animation.height());
        if (animation.swords().count() > 0) {
            height = Math.max(height, SwordOrbit.TOP);
        }
        if (!animation.runes().runes().isEmpty()) {
            height = Math.max(height, RuneLayers.TOP);
        }
        return FusionRibbon.extend(LinkLayer.extend(new AABB(center.getBlockPos()).inflate(reach, 0, reach)
                .expandTowards(0, height, 0), center), center);
    }
}
