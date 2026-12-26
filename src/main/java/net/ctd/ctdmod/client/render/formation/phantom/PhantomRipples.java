package net.ctd.ctdmod.client.render.formation.phantom;

import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.UUID;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;

import net.ctd.ctdmod.CTDMod;
import net.ctd.ctdmod.client.render.formation.FormationVertices;
import net.ctd.ctdmod.client.render.formation.FormationRenderTypes;
import net.ctd.ctdmod.formation.ActiveFormation;
import net.ctd.ctdmod.formation.FormationFriends;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.LightTexture;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.core.BlockPos;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.FastColor;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.phys.Vec3;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.client.event.ClientTickEvent;
import net.neoforged.neoforge.client.event.RenderLevelStageEvent;

/** A ripple around a player who goes through a phantom wall, for them and between friends only. */
@EventBusSubscriber(modid = CTDMod.MODID, value = Dist.CLIENT)
public final class PhantomRipples {
    private static final int TICKS = 14;
    private static final float START_RADIUS = 0.3f;
    private static final float END_RADIUS = 1.5f;
    private static final float WIDTH = 0.35f;
    private static final float ALPHA = 0.45f;
    private static final int SEGMENTS = 32;
    private static final int COLOR = 0xCBB8FF;
    /** The first of the four lines of the picture. */
    private static final float LINE_BOTTOM = 0.25f;
    private static final RenderType LIGHT = FormationRenderTypes.glow(FormationVertices.formationTexture(
            ResourceLocation.fromNamespaceAndPath(CTDMod.MODID, "phantom_lines")));

    /** @param side along the wall, across the way of the player */
    private record Ripple(Vec3 center, Vec3 side, long start) {
    }

    private static final List<Ripple> RIPPLES = new ArrayList<>();
    /** The players who were in a wall at the last tick. */
    private static Set<UUID> inside = Set.of();

    private PhantomRipples() {
    }

    @SubscribeEvent
    public static void onTick(ClientTickEvent.Post event) {
        Minecraft minecraft = Minecraft.getInstance();
        if (minecraft.level == null || PhantomWorld.walls().isEmpty()) {
            RIPPLES.clear();
            inside = Set.of();
            return;
        }
        long time = minecraft.level.getGameTime();
        RIPPLES.removeIf(ripple -> time - ripple.start() >= TICKS || time < ripple.start());
        Set<UUID> now = Set.of();
        for (Map.Entry<ActiveFormation, PhantomWorld.Wall> entry : PhantomWorld.walls().entrySet()) {
            PhantomWorld.Wall wall = entry.getValue();
            if (wall.isPlacing()) {
                continue;
            }
            for (Player player : minecraft.level.players()) {
                if (player.getBoundingBox().intersects(wall.bounds()) && isInBlock(player)) {
                    if (now.isEmpty()) {
                        now = new HashSet<>();
                    }
                    now.add(player.getUUID());
                    if (!inside.contains(player.getUUID()) && shows(entry.getKey(), player, minecraft.player)) {
                        RIPPLES.add(new Ripple(player.getBoundingBox().getCenter(), sideOf(player), time));
                    }
                }
            }
        }
        inside = now;
    }

    private static boolean isInBlock(Player player) {
        return BlockPos.betweenClosedStream(player.getBoundingBox()).anyMatch(pos -> PhantomWorld.cellAt(pos) != null);
    }

    private static boolean shows(ActiveFormation formation, Player player, Player viewer) {
        return player == viewer || FormationFriends.isFriend(formation, player)
                && FormationFriends.isFriend(formation, viewer);
    }

    private static Vec3 sideOf(Player player) {
        Vec3 move = new Vec3(player.getX() - player.xo, 0, player.getZ() - player.zo);
        Vec3 way = move.lengthSqr() > 0 ? move : player.getForward().multiply(1, 0, 1);
        return new Vec3(-way.z, 0, way.x).normalize();
    }

    @SubscribeEvent
    public static void onRenderLevel(RenderLevelStageEvent event) {
        if (event.getStage() != RenderLevelStageEvent.Stage.AFTER_TRANSLUCENT_BLOCKS || RIPPLES.isEmpty()) {
            return;
        }
        Minecraft minecraft = Minecraft.getInstance();
        MultiBufferSource.BufferSource buffers = minecraft.renderBuffers().bufferSource();
        VertexConsumer buffer = buffers.getBuffer(LIGHT);
        for (Ripple ripple : RIPPLES) {
            float age = (minecraft.level.getGameTime() - ripple.start()
                    + event.getPartialTick().getGameTimeDeltaPartialTick(false)) / TICKS;
            draw(ripple, Mth.clamp(age, 0, 1), event.getCamera().getPosition(), event.getPoseStack(), buffer);
        }
        buffers.endBatch(LIGHT);
    }

    private static void draw(Ripple ripple, float age, Vec3 camera, PoseStack poseStack, VertexConsumer buffer) {
        float radius = Mth.lerp(age, START_RADIUS, END_RADIUS);
        int color = FastColor.ARGB32.color(Math.round((1 - age) * ALPHA * 255), COLOR);
        poseStack.pushPose();
        poseStack.translate(ripple.center().x - camera.x, ripple.center().y - camera.y, ripple.center().z - camera.z);
        for (int i = 0; i < SEGMENTS; i++) {
            add(buffer, poseStack.last(), ripple.side(), radius - WIDTH / 2, i, 0, color);
            add(buffer, poseStack.last(), ripple.side(), radius + WIDTH / 2, i, LINE_BOTTOM, color);
            add(buffer, poseStack.last(), ripple.side(), radius + WIDTH / 2, i + 1, LINE_BOTTOM, color);
            add(buffer, poseStack.last(), ripple.side(), radius - WIDTH / 2, i + 1, 0, color);
        }
        poseStack.popPose();
    }

    private static void add(VertexConsumer buffer, PoseStack.Pose pose, Vec3 side, float distance, int segment,
            float across, int color) {
        float turn = Mth.TWO_PI * segment / SEGMENTS;
        float along = distance * Mth.cos(turn);
        FormationVertices.addColored(buffer, pose, (float) side.x * along, distance * Mth.sin(turn),
                (float) side.z * along, segment, across, color, LightTexture.FULL_BRIGHT);
    }
}
