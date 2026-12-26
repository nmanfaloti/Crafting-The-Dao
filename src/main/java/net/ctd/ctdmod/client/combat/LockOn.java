package net.ctd.ctdmod.client.combat;

import java.util.Comparator;

import org.jetbrains.annotations.Nullable;

import com.mojang.blaze3d.platform.InputConstants;

import net.ctd.ctdmod.CTDMod;
import net.ctd.ctdmod.alchemy.flame.FlameTargets;
import net.ctd.ctdmod.client.combat.anim.CombatAnimator;
import net.ctd.ctdmod.combat.foe.CombatFoe;
import net.ctd.ctdmod.skill.LockedSlot;
import net.minecraft.client.CameraType;
import net.minecraft.client.KeyMapping;
import net.minecraft.client.Minecraft;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.level.ClipContext;
import net.minecraft.world.phys.HitResult;
import net.minecraft.world.phys.Vec3;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.client.event.CalculateDetachedCameraDistanceEvent;
import net.neoforged.neoforge.client.event.ClientTickEvent;
import net.neoforged.neoforge.client.event.InputEvent;
import net.neoforged.neoforge.client.event.RegisterKeyMappingsEvent;
import net.neoforged.neoforge.client.event.RenderFrameEvent;
import net.neoforged.neoforge.client.event.ViewportEvent;
import net.neoforged.neoforge.client.settings.KeyConflictContext;

/** The eyes kept on one enemy, seen from over the shoulder. Only when the player asks for it, and until they ask again or lose it. */
@EventBusSubscriber(modid = CTDMod.MODID, value = Dist.CLIENT)
public final class LockOn {
    private static final KeyMapping LOCK = new KeyMapping("key.ctdmod.lock", KeyConflictContext.IN_GAME, InputConstants.Type.MOUSE, InputConstants.MOUSE_BUTTON_MIDDLE,
            "key.categories.ctdmod");
    /** From how far an enemy is chosen, and from how far it is lost, in blocks. */
    private static final double SEES = 20;
    private static final double LOSES = 28;
    /** Cosine of how far from the middle of the view an enemy may be chosen, and how much an angle weighs against a distance. */
    private static final double CONE = 0.7;
    private static final double ASIDE = 30;
    /** Ticks an enemy may be hidden. */
    private static final int HIDDEN = 60;
    /** Ticks to come to the shoulder, or back. */
    private static final float SETTLE = 6;
    /** To the right and up, and how far behind, in blocks. */
    private static final float SIDE = 1.45f;
    private static final float UP = 0.3f;
    private static final float BEHIND = 3.1f;
    /** Room left before a wall. */
    private static final double WALL = 0.2;
    /** How fast the view turns to the enemy: share of the way, per tick. */
    private static final float TURNS = 0.45f;
    /** What is looked at, as a share of the height of the enemy. */
    private static final double AIM = 0.7;
    private static final float DOWN_MOST = 40;
    private static final float UP_MOST = -35;

    @Nullable
    private static LivingEntity target;
    private static CameraType before = CameraType.FIRST_PERSON;
    private static int hidden;
    private static float shoulder;
    private static float shoulderBefore;
    /** How far the enemy is, or was when it was let go, in blocks. */
    private static float far;

    private LockOn() {
    }

    public static void register(RegisterKeyMappingsEvent event) {
        event.register(LOCK);
    }

    @Nullable
    public static LivingEntity target() {
        return target;
    }

    // ------------------------------------------------------------------ who

    /** The enemy nearest to the middle of the view. */
    @Nullable
    private static LivingEntity choose(LocalPlayer player) {
        Vec3 eyes = player.getEyePosition();
        Vec3 look = player.getLookAngle();
        return player.level().getEntitiesOfClass(LivingEntity.class, player.getBoundingBox().inflate(SEES), other -> isEnemy(player, other) && player.distanceTo(other) < SEES
                && way(eyes, other).dot(look) > CONE && player.hasLineOfSight(other)).stream()
                .min(Comparator.comparingDouble(other -> player.distanceTo(other) + ASIDE * (1 - way(eyes, other).dot(look)))).orElse(null);
    }

    private static boolean isEnemy(LocalPlayer player, LivingEntity other) {
        return other != player && !other.isInvisibleTo(player) && (other instanceof CombatFoe || FlameTargets.isFoe(player, other));
    }

    private static Vec3 way(Vec3 eyes, LivingEntity other) {
        return other.getBoundingBox().getCenter().subtract(eyes).normalize();
    }

    private static void lock(Minecraft minecraft, LivingEntity enemy) {
        target = enemy;
        hidden = 0;
        before = minecraft.options.getCameraType();
        minecraft.options.setCameraType(CameraType.THIRD_PERSON_BACK);
    }

    /** The view goes back to what it was, unless the player changed it meanwhile. */
    private static void release(Minecraft minecraft) {
        target = null;
        if (minecraft.options.getCameraType() == CameraType.THIRD_PERSON_BACK) {
            minecraft.options.setCameraType(before);
        }
    }

    private static boolean keeps(LocalPlayer player, LivingEntity enemy) {
        hidden = player.hasLineOfSight(enemy) ? 0 : hidden + 1;
        return enemy.isAlive() && !enemy.isRemoved() && enemy.level() == player.level() && player.isAlive() && player.distanceTo(enemy) < LOSES && hidden < HIDDEN
                && isArmed(player);
    }

    /** A weapon in hand, or one of this hand that flies. */
    private static boolean isArmed(LocalPlayer player) {
        return CombatAnimator.draws(player) || LockedSlot.isInHand(player);
    }

    // ------------------------------------------------------------------ when

    @SubscribeEvent
    static void onTick(ClientTickEvent.Post event) {
        Minecraft minecraft = Minecraft.getInstance();
        LocalPlayer player = minecraft.player;
        if (player == null) {
            target = null;
            shoulder = shoulderBefore = 0;
            return;
        }
        while (LOCK.consumeClick()) {
            if (target != null) {
                release(minecraft);
            } else if (isArmed(player)) {
                LivingEntity enemy = choose(player);
                if (enemy != null) {
                    lock(minecraft, enemy);
                }
            }
        }
        if (target != null && !keeps(player, target)) {
            release(minecraft);
        }
        shoulderBefore = shoulder;
        shoulder = Mth.clamp(shoulder + (target != null ? 1 : -1) / SETTLE, 0, 1);
    }

    /** The same button copies a block in creative: not when it is for an enemy. */
    @SubscribeEvent
    static void onPick(InputEvent.InteractionKeyMappingTriggered event) {
        LocalPlayer player = Minecraft.getInstance().player;
        if (event.isPickBlock() && player != null && LOCK.same(Minecraft.getInstance().options.keyPickItem)
                && (target != null || isArmed(player) && choose(player) != null)) {
            event.setCanceled(true);
        }
    }

    // ------------------------------------------------------------------ the view

    /** At each frame, or the enemy would shake on the screen. */
    @SubscribeEvent
    static void onFrame(RenderFrameEvent.Pre event) {
        Minecraft minecraft = Minecraft.getInstance();
        LocalPlayer player = minecraft.player;
        if (target == null || player == null || minecraft.screen != null || minecraft.isPaused()) {
            return;
        }
        float partialTick = event.getPartialTick().getGameTimeDeltaPartialTick(false);
        Vec3 way = target.getPosition(partialTick).add(0, target.getBbHeight() * AIM, 0).subtract(player.getEyePosition(partialTick));
        far = (float) way.horizontalDistance();
        float yaw = (float) (Mth.atan2(way.z, way.x) * Mth.RAD_TO_DEG) - 90;
        float pitch = Mth.clamp((float) -(Mth.atan2(way.y, way.horizontalDistance()) * Mth.RAD_TO_DEG), UP_MOST, DOWN_MOST);
        float share = 1 - (float) Math.pow(1 - TURNS, event.getPartialTick().getRealtimeDeltaTicks());
        float turn = Mth.wrapDegrees(yaw - player.getYRot()) * share;
        float nod = (pitch - player.getXRot()) * share;
        player.setYRot(player.getYRot() + turn);
        player.yRotO += turn;
        player.setXRot(player.getXRot() + nod);
        player.xRotO += nod;
    }

    @SubscribeEvent
    static void onDistance(CalculateDetachedCameraDistanceEvent event) {
        float amount = amount(event.getCamera().getPartialTickTime());
        event.setDistance(Mth.lerp(amount, event.getDistance(), BEHIND * event.getEntityScalingFactor()));
    }

    /** From the side, the view turns back a little: the enemy stays in its middle. */
    @SubscribeEvent
    static void onAngles(ViewportEvent.ComputeCameraAngles event) {
        float amount = amount((float) event.getPartialTick());
        if (amount > 0 && Minecraft.getInstance().options.getCameraType() == CameraType.THIRD_PERSON_BACK) {
            event.setYaw(event.getYaw() - (float) Math.atan2(SIDE * amount, far + BEHIND) * Mth.RAD_TO_DEG);
        }
    }

    private static float amount(float partialTick) {
        return (float) Mth.smoothstep(Mth.lerp(partialTick, shoulderBefore, shoulder));
    }

    /** Where the camera goes from behind the player: over their shoulder, as far as the walls allow. */
    @Nullable
    public static Vec3 overShoulder(Vec3 camera, Vec3 up, Vec3 left, float partialTick) {
        float amount = amount(partialTick);
        LocalPlayer player = Minecraft.getInstance().player;
        if (amount <= 0 || player == null || Minecraft.getInstance().options.getCameraType() != CameraType.THIRD_PERSON_BACK) {
            return null;
        }
        Vec3 way = left.scale(-SIDE * amount).add(up.scale(UP * amount));
        Vec3 room = way.add(way.normalize().scale(WALL));
        HitResult hit = player.level().clip(new ClipContext(camera, camera.add(room), ClipContext.Block.VISUAL, ClipContext.Fluid.NONE, player));
        double free = hit.getType() == HitResult.Type.MISS ? 1 : Math.max(0, (hit.getLocation().distanceTo(camera) - WALL) / way.length());
        return camera.add(way.scale(Math.min(1, free)));
    }
}
