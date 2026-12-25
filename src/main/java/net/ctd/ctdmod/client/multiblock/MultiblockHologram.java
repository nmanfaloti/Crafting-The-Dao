package net.ctd.ctdmod.client.multiblock;

import java.util.List;

import javax.annotation.Nullable;

import com.mojang.blaze3d.platform.InputConstants;
import com.mojang.blaze3d.vertex.PoseStack;

import net.ctd.ctdmod.insight.InsightSources;
import net.ctd.ctdmod.multiblock.MultiblockController;
import net.ctd.ctdmod.multiblock.MultiblockInsight;
import net.ctd.ctdmod.multiblock.MultiblockPartEntity;
import net.ctd.ctdmod.multiblock.MultiblockPattern;
import net.ctd.ctdmod.multiblock.MultiblockState;
import net.minecraft.client.KeyMapping;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Holder;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.HitResult;
import net.minecraft.world.phys.Vec3;
import net.neoforged.neoforge.client.event.ClientTickEvent;
import net.neoforged.neoforge.client.event.RegisterKeyMappingsEvent;
import net.neoforged.neoforge.client.event.RenderLevelStageEvent;
import net.neoforged.neoforge.client.settings.KeyConflictContext;

/**
 * Shows the missing blocks of a multiblock structure as see-through ghosts, like Schematica: a
 * key (H by default, set in the controls) toggles it on the structure the player looks at, with
 * the insight. Spots taken by a wrong block are outlined in red. Client only.
 */
public final class MultiblockHologram {
    private static final String CATEGORY = "key.categories.ctdmod";
    public static final KeyMapping KEY = new KeyMapping(MultiblockInsight.HOLOGRAM_KEY, KeyConflictContext.IN_GAME,
            InputConstants.Type.KEYSYM, InputConstants.KEY_H, CATEGORY);

    /** The hologram goes away when the player is farther than this from the structure. */
    private static final double MAX_DISTANCE_SQR = 32 * 32;

    /** The controller whose structure is shown, or {@code null}. */
    @Nullable
    private static BlockPos target;

    private MultiblockHologram() {
    }

    public static void registerKey(RegisterKeyMappingsEvent event) {
        event.register(KEY);
    }

    // TOGGLE

    public static void onClientTick(ClientTickEvent.Post event) {
        Minecraft minecraft = Minecraft.getInstance();
        while (KEY.consumeClick()) {
            toggle(minecraft);
        }
        if (target != null && (minecraft.level == null || minecraft.player == null || structureDone(minecraft.level)
                || minecraft.player.distanceToSqr(target.getCenter()) > MAX_DISTANCE_SQR)) {
            target = null;
        }
    }

    private static void toggle(Minecraft minecraft) {
        if (minecraft.player == null || minecraft.level == null || !InsightSources.hasInsight(minecraft.player)) {
            return;
        }
        BlockPos controller = lookedAtController(minecraft);
        target = controller == null || controller.equals(target) ? null : controller;
    }

    /** The controller of the structure the player looks at (its core or one of its parts). */
    @Nullable
    private static BlockPos lookedAtController(Minecraft minecraft) {
        if (!(minecraft.hitResult instanceof BlockHitResult hit) || hit.getType() != HitResult.Type.BLOCK) {
            return null;
        }
        BlockEntity blockEntity = minecraft.level.getBlockEntity(hit.getBlockPos());
        if (blockEntity instanceof MultiblockPartEntity part && part.controller() != null) {
            return part.controller();
        }
        return blockEntity instanceof MultiblockController controller && controller.structure() != null
                ? hit.getBlockPos().immutable()
                : null;
    }

    private static boolean structureDone(Level level) {
        MultiblockState structure = structure(level);
        return structure == null || structure.isFormed();
    }

    @Nullable
    private static MultiblockState structure(Level level) {
        return target != null && level.getBlockEntity(target) instanceof MultiblockController controller
                ? controller.structure()
                : null;
    }

    // RENDER

    public static void onRenderLevel(RenderLevelStageEvent event) {
        Minecraft minecraft = Minecraft.getInstance();
        if (event.getStage() != RenderLevelStageEvent.Stage.AFTER_TRANSLUCENT_BLOCKS || target == null
                || minecraft.level == null) {
            return;
        }
        MultiblockState structure = structure(minecraft.level);
        if (structure == null) {
            return;
        }
        List<MultiblockPattern.Missing> missing = structure.missing(minecraft.level, target);
        Vec3 camera = event.getCamera().getPosition();
        PoseStack poseStack = event.getPoseStack();
        MultiBufferSource.BufferSource buffers = minecraft.renderBuffers().bufferSource();
        poseStack.pushPose();
        poseStack.translate(-camera.x, -camera.y, -camera.z);
        for (MultiblockPattern.Missing part : missing) {
            if (minecraft.level.getBlockState(part.pos()).canBeReplaced()) {
                GhostBlocks.draw(part.blocks().stream().map(Holder::value).findFirst().orElseThrow()
                        .defaultBlockState(), part.pos(), poseStack, buffers);
            } else {
                GhostBlocks.drawOccupied(part.pos(), poseStack, buffers);
            }
        }
        poseStack.popPose();
        buffers.endBatch(RenderType.translucent());
        buffers.endBatch(RenderType.lines());
    }
}
