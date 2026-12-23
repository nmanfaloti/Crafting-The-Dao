package net.ctd.ctdmod.client.alchemy;

import java.util.ArrayList;
import java.util.List;
import java.util.Optional;

import javax.annotation.Nullable;

import org.joml.Vector3f;

import com.mojang.blaze3d.vertex.PoseStack;

import net.ctd.ctdmod.alchemy.FusionOrder.Floating;
import net.ctd.ctdmod.blockentity.alchemy.AlchemyCauldronEntity;
import net.ctd.ctdmod.blockentity.alchemy.FloatingIngredients;
import net.ctd.ctdmod.blockentity.alchemy.FloatingIngredients.Falling;
import net.ctd.ctdmod.client.alchemy.fx.AlchemyFx;
import net.ctd.ctdmod.client.alchemy.fx.BrewFx;
import net.ctd.ctdmod.client.render.ItemPileRenderer;
import net.ctd.ctdmod.client.vfx.Aura;
import net.ctd.ctdmod.client.vfx.Aura.Effect;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.LightTexture;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.core.BlockPos;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;

/**
 * The ingredients turning in a circle over the pot during the Fusion: where each one is, which one the player aims at,
 * and how they are drawn. Drawing and aiming share the same positions.
 */
public final class FusionCircle {
    /** Ticks the ingredients take to come out of the pot. */
    private static final float RISE_TIME = 15;
    private static final float TURN_SPEED = 0.018f;
    /** Height over the top of the pot. */
    private static final double HOVER = 0.35;
    private static final double INSIDE = 0.4;
    /** Room for each ingredient along the circle. */
    private static final double SPACING = 1.4;
    private static final double MIN_RADIUS = 0.55;
    private static final double MAX_RADIUS = 1.2;
    private static final float ITEM_SCALE = 0.5f;
    private static final float AIMED_SCALE = 1.35f;
    /** Half the side of the box to aim at. */
    private static final double AIM_SIZE = 0.24;
    private static final double AIM_DISTANCE = 6;
    private static final int TRAIL_POINTS = 12;
    /** Ticks between two points of the trail. */
    private static final float TRAIL_STEP = 2;
    private static final int THREAD_POINTS = 10;

    private FusionCircle() {
    }

    /** The ingredient the player aims at over this cauldron, if any. */
    public static Optional<Floating> aimed(BlockPos cauldronPos, float partialTick) {
        Minecraft minecraft = Minecraft.getInstance();
        if (minecraft.player == null
                || !(minecraft.level.getBlockEntity(cauldronPos) instanceof AlchemyCauldronEntity cauldron)) {
            return Optional.empty();
        }
        return Optional.ofNullable(aimed(cauldron, minecraft.player, partialTick));
    }

    @Nullable
    private static Floating aimed(AlchemyCauldronEntity cauldron, Player player, float partialTick) {
        FloatingIngredients floating = cauldron.floatingIngredients();
        if (floating == null) {
            return null;
        }
        Vec3 eye = player.getEyePosition(partialTick);
        Vec3 look = player.getViewVector(partialTick);
        Vec3 end = eye.add(look.scale(AIM_DISTANCE));
        Floating best = null;
        double straightest = -1;
        for (Floating item : floating.items()) {
            Vec3 at = position(cauldron, floating, item.place(), partialTick).add(Vec3.atLowerCornerOf(cauldron.getBlockPos()));
            // Of those under the crosshair, the best centred: one in front must not hide another
            double straight = at.subtract(eye).normalize().dot(look);
            if (straight > straightest && AABB.ofSize(at, AIM_SIZE * 2, AIM_SIZE * 2, AIM_SIZE * 2).clip(eye, end).isPresent()) {
                straightest = straight;
                best = item;
            }
        }
        return best;
    }

    /** Where an ingredient floats, from the corner of the core block. */
    private static Vec3 position(AlchemyCauldronEntity cauldron, FloatingIngredients floating, int place, float partialTick) {
        PotGeometry pot = PotGeometry.of(cauldron);
        float time = cauldron.getLevel().getGameTime() - floating.since() + partialTick;
        float out = easeOut(Mth.clamp(time / RISE_TIME, 0, 1)); // also for the past, which the trail follows
        double angle = 2 * Math.PI * place / floating.places() + time * TURN_SPEED;
        double radius = radius(pot, floating.places()) * out;
        double height = Mth.lerp(out, INSIDE, pot.top() + HOVER) + 0.05 * Mth.sin(time * 0.12f + place * 2);
        return new Vec3(0.5 + Math.cos(angle) * radius, height, 0.5 + Math.sin(angle) * radius);
    }

    /** Wide enough for the pot, and for the ingredients not to crowd. */
    private static double radius(PotGeometry pot, int places) {
        return Mth.clamp(Math.max(pot.radius() * 0.7, places * SPACING / (2 * Math.PI)), MIN_RADIUS, MAX_RADIUS);
    }

    private static float easeOut(float t) {
        return 1 - (1 - t) * (1 - t) * (1 - t);
    }

    // DRAWING

    public static void render(AlchemyCauldronEntity cauldron, FloatingIngredients floating, float partialTick, PoseStack pose,
            MultiBufferSource buffers) {
        Player player = Minecraft.getInstance().player;
        Floating aimed = player == null ? null : aimed(cauldron, player, partialTick);
        BrewFx brew = AlchemyFx.brew(cauldron.getBlockPos());
        int qi = brew == null ? AlchemyFx.QI : brew.qiColor();
        for (Floating item : floating.items()) {
            Vec3 at = position(cauldron, floating, item.place(), partialTick);
            drawQi(cauldron, floating, item, at, qi, item == aimed, partialTick, pose, buffers);
            drawItem(cauldron, item, at, item == aimed ? AIMED_SCALE : 1, partialTick, pose, buffers);
        }
        for (Falling fall : floating.falling()) {
            float t = (cauldron.getLevel().getGameTime() - fall.since() + partialTick) / FloatingIngredients.FALL_TIME;
            if (t < 1) {
                Vec3 from = position(cauldron, floating, fall.item().place(), partialTick);
                Vec3 into = new Vec3(0.5, INSIDE, 0.5);
                Vec3 at = new Vec3(Mth.lerp(t, from.x, into.x), Mth.lerp(t * t, from.y, into.y), Mth.lerp(t, from.z, into.z));
                Aura.ribbon(Effect.RIBBON, pose, buffers, List.of(from.toVector3f(), from.lerp(at, 0.5).toVector3f(), at.toVector3f()),
                        along -> 0.05f + 0.12f * along, qi, along -> along * (1 - t * 0.5f), fall.item().place());
                Aura.draw(Effect.GLOW, pose, buffers, (float) at.x, (float) at.y, (float) at.z, 0.7f, 0, qi, 1 - t, 9);
                drawItem(cauldron, fall.item(), at, 1 - 0.6f * t, partialTick, pose, buffers);
            }
        }
    }

    /** The Qi that carries an ingredient: a halo whirling round it, a trail behind it, a thread to the pot. */
    private static void drawQi(AlchemyCauldronEntity cauldron, FloatingIngredients floating, Floating item, Vec3 at, int qi,
            boolean aimed, float partialTick, PoseStack pose, MultiBufferSource buffers) {
        int place = item.place();
        float x = (float) at.x;
        float y = (float) at.y;
        float z = (float) at.z;
        float time = cauldron.getLevel().getGameTime() - floating.since() + partialTick;
        float shown = Mth.clamp(time / RISE_TIME, 0, 1);
        float strength = shown * (aimed ? 1 : 0.7f);

        List<Vector3f> trail = new ArrayList<>();
        for (int i = TRAIL_POINTS; i >= 0; i--) {
            trail.add(position(cauldron, floating, place, partialTick - i * TRAIL_STEP).toVector3f());
        }
        Aura.ribbon(Effect.RIBBON, pose, buffers, trail, along -> 0.02f + 0.13f * along, qi, along -> strength * along * along, place);

        Vec3 mouth = new Vec3(0.5, PotGeometry.of(cauldron).mouth() - 0.1, 0.5);
        List<Vector3f> thread = new ArrayList<>();
        for (int i = 0; i <= THREAD_POINTS; i++) {
            float t = (float) i / THREAD_POINTS;
            float bend = Mth.sin(t * Mth.PI);
            thread.add(mouth.lerp(at, t).add(0.10 * bend * Mth.sin(time * 0.09f + t * 5 + place), 0, 0.10 * bend * Mth.cos(time * 0.08f + t * 4 + place)).toVector3f());
        }
        Aura.ribbon(Effect.RIBBON, pose, buffers, thread, along -> 0.045f, qi, along -> 0.5f * strength * Mth.sin(along * Mth.PI), 20 + place);

        Aura.draw(Effect.GLOW, pose, buffers, x, y, z, aimed ? 0.75f : 0.6f, -0.05f, qi, strength, place);
        Aura.draw(Effect.SWIRL, pose, buffers, x, y, z, aimed ? 0.62f : 0.5f, -0.03f, qi, strength, 40 + place);
        Aura.draw(Effect.SPARKS, pose, buffers, x, y, z, 0.6f, 0.25f, qi, strength, 60 + place);
    }

    private static void drawItem(AlchemyCauldronEntity cauldron, Floating item, Vec3 at, float scale, float partialTick,
            PoseStack pose, MultiBufferSource buffers) {
        pose.pushPose();
        pose.translate(at.x, at.y, at.z);
        pose.mulPose(Minecraft.getInstance().getEntityRenderDispatcher().cameraOrientation());
        pose.scale(ITEM_SCALE * scale, ITEM_SCALE * scale, ITEM_SCALE * scale);
        ItemPileRenderer.renderItem(cauldron.getLevel(), item.stack(), pose, buffers, LightTexture.FULL_BRIGHT);
        pose.popPose();
    }
}
