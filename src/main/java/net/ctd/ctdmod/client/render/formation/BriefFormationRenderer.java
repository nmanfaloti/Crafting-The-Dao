package net.ctd.ctdmod.client.render.formation;

import com.mojang.blaze3d.vertex.PoseStack;

import net.ctd.ctdmod.CTDMod;
import net.ctd.ctdmod.formation.brief.BriefCenter;
import net.ctd.ctdmod.formation.brief.BriefFormations;
import net.minecraft.client.Minecraft;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.Vec3;
import net.minecraft.world.phys.shapes.VoxelShape;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.EventPriority;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.client.event.ClientTickEvent;
import net.neoforged.neoforge.client.event.RenderLevelStageEvent;

/** Draws the formations that have no block, as the others. */
@EventBusSubscriber(modid = CTDMod.MODID, value = Dist.CLIENT)
final class BriefFormationRenderer {
    private static final int VIEW_DISTANCE = 64;

    private BriefFormationRenderer() {
    }

    @SubscribeEvent
    static void onTick(ClientTickEvent.Post event) {
        Minecraft minecraft = Minecraft.getInstance();
        if (!minecraft.isPaused()) {
            BriefFormations.tickShown(minecraft.level);
        }
    }

    /** Before {@link FormationBatches} sends the lights of the frame. */
    @SubscribeEvent(priority = EventPriority.HIGHEST)
    static void onRender(RenderLevelStageEvent event) {
        if (event.getStage() != RenderLevelStageEvent.Stage.AFTER_BLOCK_ENTITIES) {
            return;
        }
        Minecraft minecraft = Minecraft.getInstance();
        Vec3 camera = event.getCamera().getPosition();
        for (BriefCenter center : BriefFormations.shown()) {
            if (center.getLevel() != minecraft.level || !FormationDisplay.isNear(center, center.formationAnimation(), camera, VIEW_DISTANCE)
                    || !event.getFrustum().isVisible(FormationDisplay.bounds(center, center.formationAnimation()))) {
                continue;
            }
            BlockPos pos = center.getBlockPos();
            PoseStack pose = new PoseStack();
            pose.translate(pos.getX() + 0.5 - camera.x, pos.getY() + RunePicture.HEIGHT + step(center.getLevel(), pos) - camera.y, pos.getZ() + 0.5 - camera.z);
            FormationDisplay.draw(center, center.formationAnimation(), event.getPartialTick().getGameTimeDeltaPartialTick(false), pose, minecraft.renderBuffers().bufferSource());
        }
    }

    /** How high the ground is in the block of the centre: a slab, some snow. */
    private static double step(Level level, BlockPos pos) {
        VoxelShape ground = level.getBlockState(pos).getCollisionShape(level, pos);
        return ground.isEmpty() ? 0 : ground.max(Direction.Axis.Y);
    }
}
