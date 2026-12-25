package net.ctd.ctdmod.client.combat.anim;

import java.util.HashMap;
import java.util.Map;

import org.jetbrains.annotations.Nullable;

import net.ctd.ctdmod.CTDMod;
import net.ctd.ctdmod.client.forge.weapon.BladeTrail;
import net.ctd.ctdmod.client.forge.weapon.WeaponClient;
import net.ctd.ctdmod.client.fx.WorldEffects;
import net.ctd.ctdmod.client.vfx.MeditationClient;
import net.ctd.ctdmod.combat.style.CombatStyles;
import net.minecraft.client.Minecraft;
import net.minecraft.client.model.PlayerModel;
import net.minecraft.util.Mth;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.HumanoidArm;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.client.event.ClientTickEvent;

/** Which movement each player is making, and how their body goes from one to the next. */
@EventBusSubscriber(modid = CTDMod.MODID, value = Dist.CLIENT)
public final class CombatAnimator {
    private static final String STANCE = "stance";
    private static final String STRIKE = "strike_";
    /** Ticks a player stays en garde after a blow. */
    private static final int ALERT = 100;
    /** Ticks to be en garde, or not any more. */
    private static final float ENTER = 3;
    private static final float LEAVE = 10;
    /** Seconds to go from any pose to the first one of a movement. */
    private static final float BLEND = 0.1f;
    /** A second blow asked for before this share of the first one is the same press of the button. */
    private static final float DELIBERATE = 0.3f;
    /** The body turns to where the player looks, this much of the way at each tick. */
    private static final float FACE = 0.6f;
    private static final float WALK = 1.6f;
    /** Ticks to crouch or to stand up. */
    private static final float CROUCH = 3;
    /** Blocks per tick under which someone does not walk. */
    private static final float STILL = 0.02f;
    /** Beyond this angle from where they look, in degrees, they step back. Past a right angle, not to hesitate when they go straight aside. */
    private static final float BACKWARDS = 105;
    /** The legs take a new direction, this much of the way at each tick. */
    private static final float TURN_STEPS = 0.4f;

    private static final Map<Integer, CombatAnimator> ALL = new HashMap<>();

    private final Player player;
    private String style = CombatStyles.SWORD;
    private String name = STANCE;
    private int combo;
    private boolean again;
    /** Ticks since the movement started. */
    private int age;
    private int alert;
    /** Where they walk, in radians to the right of where they look; someone who goes back has the legs of someone who goes ahead. */
    private float way;
    private float wayBefore;
    /** From standing, 0, to crouching, 1. */
    private float low;
    private float lowBefore;
    private float before;
    private float weight;
    private final BodyPose from = new BodyPose();
    /** The movement alone, without the walk nor the look: what the next one starts from. */
    private final BodyPose moving = new BodyPose();
    private final BodyPose shown = new BodyPose();
    private final BodyPose usual = new BodyPose();
    private boolean visible;

    private CombatAnimator(Player player) {
        this.player = player;
    }

    // ------------------------------------------------------------------ what they do

    @SubscribeEvent
    static void onTick(ClientTickEvent.Post event) {
        Minecraft minecraft = Minecraft.getInstance();
        if (minecraft.level == null) {
            ALL.clear();
            return;
        }
        if (minecraft.isPaused()) {
            return;
        }
        ALL.values().removeIf(CombatAnimator::isDone);
        for (Player player : minecraft.level.players()) {
            if (hasSwung(player, minecraft)) {
                CombatStyles.of(player.getMainHandItem()).ifPresent(style -> of(player).strike(style));
            }
        }
    }

    private static CombatAnimator of(Player player) {
        CombatAnimator animator = ALL.get(player.getId());
        if (animator == null || animator.player != player) {
            animator = new CombatAnimator(player);
            ALL.put(player.getId(), animator);
        }
        return animator;
    }

    /** Whether the blows of someone are drawn here. */
    public static boolean draws(Player player) {
        return CombatStyles.of(player.getMainHandItem()).isPresent() && of(player).canFight();
    }

    /** Whether all that is seen of someone is their hands: see {@link FirstPersonFight}. */
    public static boolean isOnlyHands(Player player) {
        Minecraft minecraft = Minecraft.getInstance();
        return player == minecraft.getCameraEntity() && minecraft.options.getCameraType().isFirstPerson();
    }

    /** How much of the usual walk the legs take back, 0 to 1. */
    static float walking(float speed) {
        return Mth.clamp(speed * WALK, 0, 1);
    }

    private static boolean hasSwung(Player player, Minecraft minecraft) {
        return player.swinging && player.swingTime == 0 && player.swingingArm == InteractionHand.MAIN_HAND
                && !(player == minecraft.player && minecraft.gameMode.isDestroying());
    }

    /** Makes someone do a movement now, whatever they were doing. */
    public static void play(Player player, String movement) {
        int slash = movement.indexOf('/');
        CombatAnimator animator = of(player);
        animator.style = movement.substring(0, slash);
        animator.start(movement.substring(slash + 1));
    }

    private void strike(String with) {
        if (!canFight()) {
            return;
        }
        CombatAnimation now = isStriking() ? current() : null;
        if (now == null || !with.equals(style) || age / 20f >= now.length()) {
            style = with;
            combo = 1;
            start(STRIKE + combo);
        } else if (age / 20f >= now.rest()) {
            next();
        } else if (age / 20f > DELIBERATE * now.rest()) {
            again = true;
        }
        alert = ALERT;
    }

    private void next() {
        combo = CombatAnimations.get(style + "/" + STRIKE + (combo + 1)) == null ? 1 : combo + 1;
        start(STRIKE + combo);
    }

    private void start(String movement) {
        from.set(weight > 0 ? moving : usual);
        name = movement;
        age = 0;
        again = false;
        alert = ALERT;
        CombatAnimation started = current();
        if (started != null && started.cutTo() > 0) {
            WorldEffects.add(new BladeTrail(player, started));
        }
    }

    private boolean isStriking() {
        return name.startsWith(STRIKE);
    }

    @Nullable
    private CombatAnimation current() {
        return CombatAnimations.get(style + "/" + name);
    }

    /** On their feet, the weapon in the right hand, and busy with nothing else. */
    private boolean canFight() {
        return player.isAlive() && !player.isSpectator() && !player.isPassenger() && !player.isFallFlying() && !player.isVisuallySwimming()
                && !player.isSleeping() && player.getMainArm() == HumanoidArm.RIGHT && !player.isUsingItem() && MeditationClient.assise(player) == 0
                && !WeaponClient.casts(player);
    }

    private boolean isDone() {
        Minecraft minecraft = Minecraft.getInstance();
        if (player.isRemoved() || player.level() != minecraft.level) {
            return true;
        }
        age++;
        alert--;
        CombatAnimation now = current();
        if (now == null) {
            return true;
        }
        if (again && age / 20f >= now.rest()) {
            next();
        } else if (!now.loop() && age / 20f >= now.length()) {
            start(STANCE);
        }
        boolean fights = canFight() && alert > 0 && CombatStyles.of(player.getMainHandItem()).filter(style::equals).isPresent();
        followSteps();
        lowBefore = low;
        low = Mth.clamp(low + (player.isCrouching() ? 1 : -1) / CROUCH, 0, 1);
        before = weight;
        weight = Mth.clamp(weight + (fights ? 1 / ENTER : -1 / LEAVE), 0, 1);
        if (weight > 0) {
            player.yBodyRot = Mth.rotLerp(FACE * weight, player.yBodyRot, player.yHeadRot);
        }
        return !fights && weight == 0 && before == 0;
    }

    private void followSteps() {
        wayBefore = way;
        double x = player.getX() - player.xo;
        double z = player.getZ() - player.zo;
        float target = 0;
        if (x * x + z * z > STILL * STILL) {
            target = Mth.wrapDegrees((float) (Mth.atan2(z, x) * Mth.RAD_TO_DEG) - 90 - player.getYRot());
            if (Math.abs(target) > BACKWARDS) {
                target = Mth.wrapDegrees(target + 180);
            }
        }
        way += (target * Mth.DEG_TO_RAD - way) * TURN_STEPS;
    }

    // ------------------------------------------------------------------ how it looks

    /** Whether someone fights, with a body that has elbows and knees. */
    public static boolean animates(Entity entity) {
        return shown(entity) != null;
    }

    /** How the body of someone who fights was last drawn, or nothing for the others and for what is only seen as two hands. */
    @Nullable
    public static BodyPose shown(Entity entity) {
        CombatAnimator animator = ALL.isEmpty() ? null : ALL.get(entity.getId());
        return animator == null || animator.player != entity || !animator.visible ? null : animator.shown;
    }

    /** Called after the usual pose of a player. Angles in degrees. Tells whether the model was moved. */
    public static boolean pose(LivingEntity entity, PlayerModel<?> model, float walk, float yaw, float pitch) {
        CombatAnimator animator = ALL.isEmpty() ? null : ALL.get(entity.getId());
        return animator != null && animator.player == entity && animator.pose(model, walk, yaw * Mth.DEG_TO_RAD, pitch * Mth.DEG_TO_RAD);
    }

    /** Brings the movement to this instant, before any walk or look. */
    private void sample(CombatAnimation now, float partialTick) {
        float time = (age + partialTick) / 20;
        now.sample(time, moving);
        if (time < BLEND) {
            BodyPose target = new BodyPose();
            target.set(moving);
            moving.set(from);
            moving.mix(target, (float) Mth.smoothstep(time / BLEND));
        }
    }

    /** How much someone is in the fight, 0 to 1. */
    static float amount(Player player, float partialTick) {
        CombatAnimator animator = ALL.get(player.getId());
        return animator == null || animator.player != player ? 0 : (float) Mth.smoothstep(Mth.lerp(partialTick, animator.before, animator.weight));
    }

    /** The movement of someone at this instant, before any walk or look. */
    @Nullable
    static BodyPose sampled(Player player, float partialTick) {
        CombatAnimator animator = ALL.get(player.getId());
        CombatAnimation now = animator == null || animator.player != player ? null : animator.current();
        if (now == null) {
            return null;
        }
        animator.sample(now, partialTick);
        return animator.moving;
    }

    private boolean pose(PlayerModel<?> model, float walk, float yaw, float pitch) {
        Minecraft minecraft = Minecraft.getInstance();
        float partialTick = minecraft.getTimer().getGameTimeDeltaPartialTick(false);
        CombatAnimation now = current();
        float amount = Mth.lerp(partialTick, before, weight);
        usual.read(model, CombatBodyLayer.lean(player, player.getMainHandItem()));
        visible = now != null && amount > 0 && !isOnlyHands(player);
        if (!visible) {
            return false;
        }
        sample(now, partialTick);
        shown.set(moving);
        shown.look(yaw, pitch);
        shown.walk(model, walking(walk), Mth.lerp(partialTick, wayBefore, way));
        shown.crouch((float) Mth.smoothstep(Mth.lerp(partialTick, lowBefore, low)));
        if (amount < 1) {
            BodyPose fighting = new BodyPose();
            fighting.set(shown);
            shown.set(usual);
            shown.mix(fighting, (float) Mth.smoothstep(amount));
        }
        shown.apply(model);
        CombatBodyLayer.dress(model);
        return true;
    }
}
