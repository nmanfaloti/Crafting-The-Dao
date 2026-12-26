package net.ctd.ctdmod.client.render.formation;

import com.mojang.blaze3d.vertex.VertexConsumer;
import net.ctd.ctdmod.client.render.formation.fusion.FusionPair;
import net.ctd.ctdmod.client.render.formation.fusion.FusionScenes;

import net.ctd.ctdmod.formation.FormationCenter;
import net.ctd.ctdmod.formation.FormationRunner;
import net.ctd.ctdmod.formation.FormationSight;
import net.ctd.ctdmod.formation.fusion.FormationFusion;
import net.ctd.ctdmod.formation.fusion.FusionLink;
import net.ctd.ctdmod.formation.fusion.MergedZones;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.resources.ResourceKey;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;

import java.util.HashMap;
import java.util.Map;

import javax.annotation.Nullable;

/**
 * Draws the ribbon of light between two merged formations, and the seal of their fusion where their zones meet. One of
 * them draws it for both. The pictures come from {@code art/formations/fusion_textures.py}.
 */
final class FusionRibbon {
    private static final RenderType STRAND = CirclePainter.glow("fusion_strand");
    private static final RenderType SEAL = CirclePainter.glow("fusion_seal");
    private static final Map<ResourceKey<FormationFusion>, RenderType> NAMES = new HashMap<>();
    private static final float WIDTH = 1.9f;
    /** Blocks covered by the picture of a strand. */
    private static final float LENGTH = 2.6f;
    private static final int FLOW_TICKS = 60;
    private static final float SEAL_RADIUS = 1.75f;
    private static final float NAME_RADIUS = 0.95f;
    private static final int SEAL_TURN_TICKS = 400;
    /** Where the ribbon stops, from the middle of a centre and from the one of the seal. */
    private static final float CENTER_GAP = 1.3f;
    private static final float SEAL_GAP = 1.6f;
    /** Blocks over which it appears and vanishes. */
    private static final double FADE = 0.7;
    /** Over the circles. */
    private static final float HEIGHT = 0.03f;
    /** Ticks for the waves to go from the centres to the seal, then for the seal to open. */
    private static final float WAVE_TICKS = 25;
    private static final float SEAL_TICKS = 15;

    private FusionRibbon() {
    }

    /** @param shown from 0 to 1 */
    static void draw(CirclePainter painter, BlockEntity center, float shown) {
        FormationRunner other = otherSeen(center);
        if (other == null) {
            return;
        }
        FormationRunner runner = ((FormationCenter) center).runner();
        FusionLink link = runner.fusion();
        if (!link.isDrawer()) {
            return;
        }
        FormationFusion fusion = link.value().orElse(null);
        if (fusion == null) {
            return;
        }
        float age = painter.time() - link.since() + painter.partialTick();
        float wave = CirclePainter.part(age, 0, WAVE_TICKS);
        Vec3 origin = Vec3.atBottomCenterOf(runner.core());
        Vec3 way = Vec3.atBottomCenterOf(other.core()).subtract(origin);
        Vec3 middle = MergedZones.of(runner, other).middle().subtract(origin);
        if (wave < 1) {
            drawWave(painter, runner, Vec3.ZERO, wave);
            drawWave(painter, other, way, wave);
        }
        float flow = (painter.time() % FLOW_TICKS + painter.partialTick()) / FLOW_TICKS;
        VertexConsumer buffer = painter.buffers().getBuffer(STRAND);
        for (int strand = 0; strand < 2; strand++) {
            int color = fusion.colorOf(strand == 0 ? runner.planKey() : other.planKey());
            drawStrand(painter, buffer, Vec3.ZERO, middle, wave, strand / 2f - flow, color, shown);
            drawStrand(painter, buffer, way, middle, wave, strand / 2f - flow, color, shown);
        }
        float open = CirclePainter.part(age, WAVE_TICKS, WAVE_TICKS + SEAL_TICKS) * shown;
        if (open > 0) {
            FusionPair pair = new FusionPair(runner, other, MergedZones.of(runner, other));
            drawSeal(painter, middle, link.kind(),
                    FusionScenes.sealColor(pair, fusion.power(), fusion.color().getValue()), open);
            FusionScenes.drawSteady(pair, fusion.power(),
                    painter.poseStack(), painter.buffers(), middle, age, open);
        }
    }

    /** The formation it is merged with, if the player sees the circle of that one too. */
    @Nullable
    private static FormationRunner otherSeen(BlockEntity center) {
        Player player = Minecraft.getInstance().player;
        return player == null || !(center instanceof FormationCenter formation) ? null
                : formation.runner().fusion().other()
                        .filter(other -> FormationSight.of(other, player) == FormationSight.ALL).orElse(null);
    }

    /** Where the edge of the zone leaves room for the seal, or {@code null} if there is none. */
    @Nullable
    static CirclePainter.Hole holeIn(BlockEntity center) {
        FormationRunner other = otherSeen(center);
        if (other == null) {
            return null;
        }
        FormationRunner runner = ((FormationCenter) center).runner();
        Vec3 middle = MergedZones.of(runner, other).middle().subtract(Vec3.atBottomCenterOf(runner.core()));
        return new CirclePainter.Hole((float) middle.x, (float) middle.z, SEAL_RADIUS);
    }

    /** Makes room for the ribbon, and for what a power shows in the other zone, in the space taken by a formation. */
    static AABB extend(AABB bounds, BlockEntity center) {
        if (center instanceof FormationCenter formation && formation.runner().fusion().isDrawer()) {
            FormationRunner other = formation.runner().fusion().other().orElse(null);
            if (other != null) {
                return bounds.minmax(other.shape().bounds());
            }
        }
        return bounds;
    }

    /** The edge of a zone grows from its centre. */
    private static void drawWave(CirclePainter painter, FormationRunner formation, Vec3 place, float progress) {
        CirclePainter.Line line = FormationCircles.of(formation.look()).limitLine();
        painter.poseStack().pushPose();
        painter.poseStack().translate(place.x, place.y + HEIGHT, place.z);
        painter.ring(line.lines(), line.row(), (float) formation.shape().reach() * progress, 1);
        painter.poseStack().popPose();
    }

    /** @param shift where its picture starts */
    private static void drawStrand(CirclePainter painter, VertexConsumer buffer, Vec3 from, Vec3 to, float progress,
            float shift, int color, float alpha) {
        Vec3 way = to.subtract(from);
        double length = way.horizontalDistance();
        double end = Math.min((length - SEAL_GAP) * progress, length);
        if (end <= CENTER_GAP) {
            return;
        }
        Vec3 step = way.scale(1 / length);
        Vec3 side = new Vec3(-step.z, 0, step.x).scale(WIDTH / 2);
        Vec3 origin = from.add(0, HEIGHT, 0);
        double fade = Math.min(FADE, (end - CENTER_GAP) / 2);
        double[] places = {CENTER_GAP, CENTER_GAP + fade, end - fade, end};
        for (int part = 0; part + 1 < places.length; part++) { // It appears, goes on, then vanishes
            Vec3 start = origin.add(step.scale(places[part]));
            Vec3 stop = origin.add(step.scale(places[part + 1]));
            float u0 = shift + (float) places[part] / LENGTH;
            float u1 = shift + (float) places[part + 1] / LENGTH;
            float alpha0 = part == 0 ? 0 : alpha;
            float alpha1 = part == places.length - 2 ? 0 : alpha;
            point(painter, buffer, start.add(side), u0, 0, color, alpha0);
            point(painter, buffer, start.subtract(side), u0, 1, color, alpha0);
            point(painter, buffer, stop.subtract(side), u1, 1, color, alpha1);
            point(painter, buffer, stop.add(side), u1, 0, color, alpha1);
        }
    }

    private static void point(CirclePainter painter, VertexConsumer buffer, Vec3 at, float u, float v, int color,
            float alpha) {
        painter.point(buffer, (float) at.x, (float) at.y, (float) at.z, u, v, color, alpha);
    }

    private static void drawSeal(CirclePainter painter, Vec3 place, ResourceKey<FormationFusion> kind, int color,
            float open) {
        painter.poseStack().pushPose();
        painter.poseStack().translate(place.x, place.y + HEIGHT, place.z);
        painter.coloredPicture(SEAL, SEAL_RADIUS, SEAL_TURN_TICKS, open, color);
        painter.poseStack().translate(0, HEIGHT, 0);
        painter.turnedPicture(NAMES.computeIfAbsent(kind, key -> FormationRenderTypes.glow(
                FormationVertices.formationTexture(key.location().withPrefix("fusion_")))), NAME_RADIUS, 0, open);
        painter.poseStack().popPose();
    }
}
