package net.ctd.ctdmod.client.render.formation;

import java.util.Optional;

import javax.annotation.Nullable;

import com.mojang.blaze3d.vertex.PoseStack;

import net.ctd.ctdmod.CTDMod;
import net.ctd.ctdmod.client.multiblock.GhostBlocks;
import net.ctd.ctdmod.formation.FormationCenter;
import net.ctd.ctdmod.formation.FormationRunner;
import net.ctd.ctdmod.formation.FormationShape;
import net.ctd.ctdmod.formation.FormationSupport;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.core.BlockPos;
import net.minecraft.resources.ResourceKey;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.Vec3;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.client.event.ClientTickEvent;
import net.neoforged.neoforge.client.event.RenderLevelStageEvent;

/**
 * Shows how large a formation could be when its corners are missing: a button of its screen draws them
 * see-through, with the edges of the zone. Once a corner is placed, shows the others at the same distance. Client
 * only, one formation at a time.
 */
@EventBusSubscriber(modid = CTDMod.MODID, value = Dist.CLIENT)
public final class FormationPreview {
    private static final int SHOWN_TICKS = 60 * 20;
    /** It goes away when the player is farther than this from the edge of the zone. */
    private static final double MAX_DISTANCE = 64;
    /** Edges of the zone (ARGB). */
    private static final int ZONE_COLOR = 0xCCFFCC5C;

    /** The centre of the formation shown, or {@code null}. */
    @Nullable
    private static BlockPos target;
    @Nullable
    private static ResourceKey<Level> dimension;
    private static int ticksLeft;

    private FormationPreview() {
    }

    public static boolean isShown(BlockPos core) {
        return core.equals(target);
    }

    /** Shows how large the formation of a centre could be, or hides it. */
    public static void toggle(Level level, BlockPos core) {
        target = isShown(core) ? null : core.immutable();
        dimension = level.dimension();
        ticksLeft = SHOWN_TICKS;
    }

    @SubscribeEvent
    static void onTick(ClientTickEvent.Post event) {
        if (target == null) {
            return;
        }
        Minecraft minecraft = Minecraft.getInstance();
        ticksLeft--;
        if (ticksLeft <= 0 || minecraft.level == null || minecraft.player == null
                || minecraft.level.dimension() != dimension || shape(minecraft.level)
                        .filter(zone -> isNear(zone, minecraft.player.position())).isEmpty()) {
            target = null;
        }
    }

    private static boolean isNear(FormationShape zone, Vec3 position) {
        return zone.bounds().distanceToSqr(position) <= MAX_DISTANCE * MAX_DISTANCE;
    }

    /** The zone to build, until the formation has its corners or is broken. */
    private static Optional<FormationShape> shape(Level level) {
        return FormationCenter.runnerAt(level, target).flatMap(FormationRunner::missingShape);
    }

    @SubscribeEvent
    static void onRender(RenderLevelStageEvent event) {
        Minecraft minecraft = Minecraft.getInstance();
        if (event.getStage() != RenderLevelStageEvent.Stage.AFTER_TRANSLUCENT_BLOCKS || target == null
                || minecraft.level == null) {
            return;
        }
        FormationShape zone = shape(minecraft.level).orElse(null);
        if (zone == null) {
            return;
        }
        FormationSupport support = FormationCenter.runnerAt(minecraft.level, target).orElseThrow().support();
        Vec3 camera = event.getCamera().getPosition();
        PoseStack poseStack = event.getPoseStack();
        MultiBufferSource.BufferSource buffers = minecraft.renderBuffers().bufferSource();
        poseStack.pushPose();
        poseStack.translate(-camera.x, -camera.y, -camera.z);
        for (BlockPos corner : zone.corners()) {
            drawCorner(minecraft.level, support, corner, poseStack, buffers);
        }
        ZoneOutline.draw(zone, poseStack, buffers.getBuffer(RenderType.lines()), ZONE_COLOR);
        poseStack.popPose();
        buffers.endBatch();
    }

    private static void drawCorner(Level level, FormationSupport support, BlockPos corner, PoseStack poseStack,
            MultiBufferSource buffers) {
        BlockState there = level.getBlockState(corner);
        if (!level.isLoaded(corner) || support.isCorner(there)) {
            return;
        }
        BlockState wanted = support.cornerState();
        if (!there.canBeReplaced() || !wanted.canSurvive(level, corner)) {
            GhostBlocks.drawOccupied(corner, poseStack, buffers);
            return;
        }
        poseStack.pushPose();
        poseStack.translate(corner.getX(), corner.getY(), corner.getZ());
        switch (support) {
            case FLAGS -> FormationFlagRenderer.drawGhostCloth(poseStack, buffers, GhostBlocks.ALPHA);
            case RUNES -> FormationRuneRenderer.drawGhost(poseStack, buffers, GhostBlocks.ALPHA);
        }
        poseStack.popPose();
        GhostBlocks.draw(wanted, corner, poseStack, buffers);
    }
}
