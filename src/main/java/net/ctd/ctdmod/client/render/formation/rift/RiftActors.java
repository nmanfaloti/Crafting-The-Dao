package net.ctd.ctdmod.client.render.formation.rift;

import org.joml.Matrix4f;

import com.mojang.blaze3d.pipeline.RenderTarget;
import com.mojang.blaze3d.platform.Lighting;
import com.mojang.blaze3d.systems.RenderSystem;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexSorting;

import net.minecraft.client.Camera;
import net.minecraft.client.Minecraft;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.client.renderer.LevelRenderer;
import net.minecraft.client.renderer.blockentity.BlockEntityRenderer;
import net.minecraft.client.renderer.culling.Frustum;
import net.minecraft.client.renderer.entity.EntityRenderDispatcher;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.phys.Vec3;

/** Draws who is on the other side of a rift, and the blocks that Minecraft draws like entities. */
final class RiftActors {
    /** The place of the player on the other side. */
    static final class View extends Camera {
        View(Camera real, Vec3 position, float turn) {
            setPosition(position);
            setRotation(real.getYRot() + turn, real.getXRot());
        }
    }

    private final RiftBuffers buffers = new RiftBuffers();

    /**
     * @param frustum what is seen through the opening
     * @param light   picture of the light there, or 0 to use the one of the game
     */
    void draw(RiftWorld world, View camera, Frustum frustum, Matrix4f modelView, Matrix4f projection,
            RenderTarget target, int light, float partialTick) {
        Minecraft minecraft = Minecraft.getInstance();
        EntityRenderDispatcher entities = minecraft.getEntityRenderDispatcher();
        RenderSystem.backupProjectionMatrix();
        RenderSystem.setProjectionMatrix(projection, VertexSorting.DISTANCE_TO_ORIGIN);
        RenderSystem.getModelViewStack().pushMatrix().set(modelView);
        RenderSystem.applyModelViewMatrix();
        setupLight(world);
        entities.prepare(world, camera, null);
        entities.setRenderShadow(false); // Shadows need the ground of the real world
        buffers.begin(target, light);
        try {
            for (Entity actor : world.actors().toArray(Entity[]::new)) {
                if (frustum.isVisible(actor.getBoundingBoxForCulling().inflate(0.5))) {
                    RiftWorld.attempt(() -> drawEntity(entities, actor, camera.getPosition(), partialTick),
                            () -> giveUp(world, actor), actor);
                }
            }
            for (BlockEntity entity : world.blockEntities().toArray(BlockEntity[]::new)) {
                RiftWorld.attempt(() -> drawBlockEntity(entity, camera.getPosition(), frustum, partialTick),
                        () -> giveUp(world, entity), entity);
            }
            buffers.drawAll();
        } finally {
            entities.setRenderShadow(true);
            entities.prepare(minecraft.level, minecraft.gameRenderer.getMainCamera(), minecraft.crosshairPickEntity);
            setupLight(minecraft.level);
            RenderSystem.getModelViewStack().popMatrix();
            RenderSystem.applyModelViewMatrix();
            RenderSystem.restoreProjectionMatrix();
        }
    }

    private static void setupLight(ClientLevel level) {
        if (level.effects().constantAmbientLight()) {
            Lighting.setupNetherLevel();
        } else {
            Lighting.setupLevel();
        }
    }

    private void drawEntity(EntityRenderDispatcher entities, Entity entity, Vec3 camera, float partialTick) {
        Vec3 place = entity.getPosition(partialTick).subtract(camera);
        entities.render(entity, place.x, place.y, place.z, Mth.lerp(partialTick, entity.yRotO, entity.getYRot()),
                partialTick, new PoseStack(), buffers, entities.getPackedLightCoords(entity, partialTick));
    }

    private <E extends BlockEntity> void drawBlockEntity(E entity, Vec3 camera, Frustum frustum, float partialTick) {
        BlockEntityRenderer<E> renderer =
                Minecraft.getInstance().getBlockEntityRenderDispatcher().getRenderer(entity);
        if (renderer == null || !frustum.isVisible(renderer.getRenderBoundingBox(entity))) {
            return;
        }
        PoseStack pose = new PoseStack();
        Vec3 place = Vec3.atLowerCornerOf(entity.getBlockPos()).subtract(camera);
        pose.translate(place.x, place.y, place.z);
        renderer.render(entity, partialTick, pose, buffers,
                LevelRenderer.getLightColor(entity.getLevel(), entity.getBlockPos()), OverlayTexture.NO_OVERLAY);
    }

    private void giveUp(RiftWorld world, Entity actor) {
        buffers.discard();
        world.removeEntity(actor.getId(), Entity.RemovalReason.DISCARDED);
    }

    private void giveUp(RiftWorld world, BlockEntity entity) {
        buffers.discard();
        world.blockEntities().remove(entity);
    }

    void close() {
        buffers.discard();
    }
}
