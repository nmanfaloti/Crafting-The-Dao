package net.ctd.ctdmod.client.combat.anim;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

import org.jetbrains.annotations.Nullable;

import net.ctd.ctdmod.CTDMod;
import net.ctd.ctdmod.client.forge.weapon.BladeTrail;
import net.ctd.ctdmod.client.forge.weapon.DaggerTrail;
import net.ctd.ctdmod.client.forge.weapon.FistTrail;
import net.ctd.ctdmod.client.forge.weapon.Shocks;
import net.ctd.ctdmod.client.forge.weapon.SignalGlint;
import net.ctd.ctdmod.client.forge.weapon.WeaponClient;
import net.ctd.ctdmod.client.forge.weapon.WeaponHold;
import net.ctd.ctdmod.client.fx.WorldEffects;
import net.ctd.ctdmod.client.vfx.MeditationClient;
import net.ctd.ctdmod.combat.CombatCue;
import net.ctd.ctdmod.combat.Fighter;
import net.ctd.ctdmod.combat.Signal;
import net.ctd.ctdmod.combat.WeaponTemper;
import net.ctd.ctdmod.combat.style.CombatStyles;
import net.minecraft.client.Minecraft;
import net.minecraft.client.model.PlayerModel;
import net.minecraft.core.particles.BlockParticleOption;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.core.BlockPos;
import net.minecraft.util.Mth;
import net.minecraft.util.RandomSource;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.block.state.BlockState;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.client.event.ClientTickEvent;

/**
 * Which movement each fighter is making, and how their body goes from one to the next. The movements are told by {@link CombatCue}s: from the
 * server for the others, from {@link net.ctd.ctdmod.client.combat.CombatControls} for the player themself.
 */
@EventBusSubscriber(modid = CTDMod.MODID, value = Dist.CLIENT)
public final class CombatAnimator {
    /** Ticks a player stays en garde after a blow. */
    private static final int ALERT = 100;
    /** Ticks to be en garde, or not any more. */
    private static final float ENTER = 3;
    private static final float LEAVE = 10;
    /** Seconds to go from any pose to the first one of a movement. */
    private static final float BLEND = 0.1f;
    /** The same from a blow that was held back to the blow itself. */
    private static final float LET_FLY = 0.05f;
    /** The body turns to where the player looks, this much of the way at each tick. */
    private static final float FACE = 0.6f;
    private static final float WALK = 1.6f;
    /** Ticks to leave the hold of the stance for a movement, and to come back to it. */
    private static final float LET_GO = 2;
    private static final float SETTLE = 6;
    /** Ticks to raise the guard or to lower it. */
    private static final float RAISE = 3;
    /** Ticks for a body that waits to be as tight as it gets, and to let go. */
    private static final float TIGHTEN = 16;
    private static final float LOOSEN = 3;
    /** Ticks to crouch or to stand up. */
    private static final float CROUCH = 3;
    /** Blocks per tick under which someone does not walk. */
    private static final float STILL = 0.02f;
    /** Beyond this angle from where they look, in degrees, they step back. Past a right angle, not to hesitate when they go straight aside. */
    private static final float BACKWARDS = 105;
    /** The legs take a new direction, this much of the way at each tick. */
    private static final float TURN_STEPS = 0.4f;

    /** What a foot that falls throws up, and how far from the body, in blocks. */
    private static final int DUST = 14;
    private static final float DUST_FROM = 0.5f;

    private static final Map<Integer, CombatAnimator> ALL = new HashMap<>();

    private final LivingEntity body;
    private String style = CombatStyles.SWORD;
    private String name = CombatCue.STANCE;
    /** What comes after the movement under way. */
    private String after = CombatCue.STANCE;
    /** Whether the movement waits where the blow is gathered. */
    private boolean held;
    /** Whether it is there, still, until it is released. */
    private boolean waiting;
    /** How long it has been waiting, 0 to 1: the body tightens. */
    private float strain;
    private float strainBefore;
    /** Ticks it has been waiting: some movements go on meanwhile, see {@link #tense}. */
    private float heldFor;
    /** Ticks of the movement that have gone by. */
    private float age;
    private final Pace pace = new Pace();
    /** Seconds of the movement that are skipped: someone whose guard was hit does not raise it again from the stance. */
    private float skipped;
    private int alert;
    /** Where they walk, in radians to the right of where they look; someone who goes back has the legs of someone who goes ahead. */
    private float way;
    private float wayBefore;
    /** From standing, 0, to crouching, 1. */
    private float low;
    private float lowBefore;
    private float before;
    private float weight;
    @Nullable
    private static LivingEntity imposedOn;
    @Nullable
    private static BodyPose imposed;

    private final BodyPose from = new BodyPose();
    /** The movement alone, without the walk nor the look: what the next one starts from. */
    private final BodyPose moving = new BodyPose();
    private final BodyPose towards = new BodyPose();
    private final BodyPose shown = new BodyPose();
    private final BodyPose usual = new BodyPose();
    /** From a blow, 0, to someone who only holds their weapon, 1. */
    private float poise = 1;
    private float poiseBefore = 1;
    /** From the stance, 0, to the guard, 1; it stays up while a blow falls on it. */
    private float guard;
    private float guardBefore;
    private boolean visible;
    private final List<BladeTrail> trails = new ArrayList<>();

    private CombatAnimator(LivingEntity body) {
        this.body = body;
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
    }

    private static CombatAnimator of(LivingEntity body) {
        CombatAnimator animator = ALL.get(body.getId());
        if (animator == null || animator.body != body) {
            animator = new CombatAnimator(body);
            ALL.put(body.getId(), animator);
        }
        return animator;
    }

    /** Whether the blows of someone are drawn here. */
    public static boolean draws(Player player) {
        return CombatStyles.of(player.getMainHandItem()).isPresent() && canFight(player);
    }

    /** Whether someone holds a blow back. */
    public static boolean isHeld(LivingEntity body) {
        CombatAnimator animator = ALL.get(body.getId());
        return animator != null && animator.body == body && animator.waiting;
    }

    /** Whether someone fought not long ago. */
    public static boolean isAlert(LivingEntity body) {
        CombatAnimator animator = ALL.get(body.getId());
        return animator != null && animator.body == body && animator.alert > 0;
    }

    /** Whether all that is seen of someone is their hands: see {@link FirstPersonFight}. */
    public static boolean isOnlyHands(LivingEntity player) {
        Minecraft minecraft = Minecraft.getInstance();
        return player == minecraft.getCameraEntity() && minecraft.options.getCameraType().isFirstPerson();
    }

    /** How much of the usual walk the legs take back, 0 to 1. */
    static float walking(float speed) {
        return Mth.clamp(speed * WALK, 0, 1);
    }

    /** Makes someone show this now. */
    public static void play(LivingEntity body, CombatCue cue) {
        CombatAnimator animator = of(body);
        String before = animator.after;
        animator.style = cue.style();
        animator.after = cue.after();
        animator.held = cue.held();
        if (!cue.movement().isEmpty()) {
            animator.start(cue.movement());
            if (cue.signal() != Signal.NONE) {
                WorldEffects.add(new SignalGlint(body, cue.signal()));
            }
        } else if (animator.name.equals(before)) {
            animator.start(cue.after());
        }
    }

    /** Someone stops for this many ticks, then catches up. */
    public static void stop(@Nullable Entity entity, int ticks) {
        CombatAnimator animator = entity == null ? null : ALL.get(entity.getId());
        if (animator != null && animator.body == entity) {
            animator.pace.stop(ticks);
        }
    }

    /** Time goes slower for someone, for this many ticks. */
    public static void slow(@Nullable Entity entity, int ticks) {
        if (entity instanceof LivingEntity body) {
            of(body).pace.slow(ticks);
        }
    }

    private void start(String movement) {
        from.set(weight > 0 ? moving : usual);
        name = movement;
        age = 0;
        pace.renew();
        skipped = 0;
        waiting = false;
        heldFor = 0;
        alert = ALERT;
        trails.forEach(BladeTrail::replace);
        trails.clear();
        CombatAnimation started = current();
        if (started != null && started.draws()) {
            if (WeaponHold.isPaired(body.getMainHandItem())) {
                trails.addAll(DaggerTrail.of(body, started));
            } else {
                if (started.string() == null) {
                    trails.add(started.fists().length > 0 ? new FistTrail(body, started) : new BladeTrail(body, started));
                }
                started.swings().forEach(swing -> trails.add(swing.fists().length > 0 ? new FistTrail(body, started, swing) : new BladeTrail(body, started, swing)));
            }
            trails.forEach(WorldEffects::add);
        }
    }

    @Nullable
    private CombatAnimation current() {
        return CombatAnimations.get(style + "/" + name);
    }

    /** What the body does while it holds a blow back, if it does not stay still: the movement of the same name, held. */
    @Nullable
    private CombatAnimation tense() {
        return CombatAnimations.get(style + "/" + name + "_held");
    }

    private boolean isPose() {
        return name.equals(after);
    }

    /** Whether a player is in a state to fight, as far as this client knows. */
    public static boolean canFight(Player player) {
        return Fighter.canFight(player) && MeditationClient.assise(player) == 0 && !WeaponClient.casts(player);
    }

    private boolean isDone() {
        Minecraft minecraft = Minecraft.getInstance();
        if (body.isRemoved() || body.level() != minecraft.level) {
            return true;
        }
        CombatAnimation now = current();
        if (now == null) {
            return true;
        }
        float step = pace.step();
        pace.tick();
        waiting = held && (age + step) / 20f > now.hold();
        strainBefore = strain;
        strain = Mth.clamp(strain + (waiting ? 1 / TIGHTEN : -1 / LOOSEN), 0, 1);
        if (waiting) {
            CombatAnimation tense = tense();
            heldFor += step;
            if (tense != null) {
                tense.shocks().stream().filter(shock -> shock.at() * 20 > heldFor - step && shock.at() * 20 <= heldFor).forEach(shock -> Shocks.show(body, shock));
            }
        }
        if (!waiting) {
            age += step;
            if (step != 1) {
                trails.forEach(trail -> trail.hold(1 - step));
            }
            for (float stomp : now.stomps()) {
                if (isNow(stomp, step)) {
                    stomp(now.impact());
                }
            }
            for (Shock shock : now.shocks()) {
                if (isNow(shock.at(), step)) {
                    Shocks.show(body, shock);
                }
            }
        } else {
            trails.forEach(trail -> trail.hold(1));
        }
        alert = isPose() && !name.equals(CombatCue.STANCE) || WeaponTemper.on(body) != null ? ALERT : alert - 1;
        // to a guard one goes back at once, not through the stance
        float end = after.equals(CombatCue.STANCE) ? now.length() : now.rest();
        if (!isPose() && !now.loop() && age / 20f >= end) {
            start(after);
            CombatAnimation pose = after.equals(CombatCue.STANCE) ? null : current();
            skipped = pose == null || pose.loop() ? 0 : pose.rest();
        }
        boolean fights = alert > 0 && fights();
        followSteps();
        poiseBefore = poise;
        guardBefore = guard;
        boolean guards = isPose() && name.equals(CombatCue.GUARD);
        boolean settles = guards || after.equals(CombatCue.STANCE) && (isPose() || !held && age / 20f >= now.rest());
        poise = Mth.clamp(poise + (settles ? 1 / (guards ? RAISE : SETTLE) : -1 / LET_GO), 0, 1);
        guard = Mth.clamp(guard + (after.equals(CombatCue.GUARD) ? 1 : -1) / RAISE, 0, 1);
        lowBefore = low;
        low = Mth.clamp(low + (body.isCrouching() ? 1 : -1) / CROUCH, 0, 1);
        before = weight;
        weight = Mth.clamp(weight + (fights ? 1 / ENTER : -1 / LEAVE), 0, 1);
        if (weight > 0) {
            body.yBodyRot = Mth.rotLerp(FACE * weight, body.yBodyRot, body.yHeadRot);
        }
        return !fights && weight == 0 && before == 0;
    }

    /** Whether this instant of the movement, in seconds, falls in this tick. */
    private boolean isNow(float time, float step) {
        return time * 20 > age - step && time * 20 <= age;
    }

    /** The ground flies from under them. */
    private void stomp(float ahead) {
        float yaw = body.getYRot() * Mth.DEG_TO_RAD;
        double x = body.getX() - Mth.sin(yaw) * ahead;
        double z = body.getZ() + Mth.cos(yaw) * ahead;
        BlockState ground = body.level().getBlockState(BlockPos.containing(x, body.getOnPos().getY(), z));
        if (!ground.isAir()) {
            RandomSource random = body.getRandom();
            for (int i = 0; i < DUST; i++) {
                float angle = Mth.TWO_PI * i / DUST;
                body.level().addParticle(new BlockParticleOption(ParticleTypes.BLOCK, ground), x + Mth.cos(angle) * DUST_FROM, body.getY() + 0.1, z + Mth.sin(angle) * DUST_FROM,
                        Mth.cos(angle) * 0.2, 0.15 + 0.15 * random.nextFloat(), Mth.sin(angle) * 0.2);
            }
            body.level().playLocalSound(x, body.getY(), z, ground.getSoundType().getBreakSound(), body.getSoundSource(), 0.7f, 0.6f, false);
        }
    }

    /** Someone who digs or uses their hand has the usual gestures back. */
    private boolean fights() {
        if (!(body instanceof Player player)) {
            return body.isAlive();
        }
        if (style.equals(net.ctd.ctdmod.skill.SkillGesture.STYLE)) {
            return player.isAlive() && (!isPose() || SwordGuide.holds(player));
        }
        return canFight(player) && !(isPose() && player.swinging) && CombatStyles.of(player.getMainHandItem()).filter(CombatStyles.weapon(style)::equals).isPresent();
    }

    private void followSteps() {
        wayBefore = way;
        double x = body.getX() - body.xo;
        double z = body.getZ() - body.zo;
        float target = 0;
        if (x * x + z * z > STILL * STILL) {
            target = Mth.wrapDegrees((float) (Mth.atan2(z, x) * Mth.RAD_TO_DEG) - 90 - body.getYRot());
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
        if (entity == imposedOn) {
            return imposed;
        }
        BodyPose rider = RiderPose.shown(entity);
        if (rider != null) {
            return rider;
        }
        CombatAnimator animator = ALL.isEmpty() ? null : ALL.get(entity.getId());
        return animator == null || animator.body != entity || !animator.visible ? null : animator.shown;
    }

    /** Someone is drawn in another pose than their own, as long as this lasts: for their images. @param pose nothing for someone who does not fight */
    public static void impose(LivingEntity entity, @Nullable BodyPose pose, Runnable drawing) {
        imposedOn = entity;
        imposed = pose;
        try {
            drawing.run();
        } finally {
            imposedOn = null;
            imposed = null;
        }
    }

    /** Called after the usual pose of a player. Angles in degrees. Tells whether the model was moved. */
    public static boolean pose(LivingEntity entity, PlayerModel<?> model, float walk, float yaw, float pitch) {
        if (entity == imposedOn) {
            if (imposed == null) {
                return false;
            }
            imposed.apply(model);
            CombatBodyLayer.dress(model);
            return true;
        }
        CombatAnimator animator = ALL.isEmpty() ? null : ALL.get(entity.getId());
        boolean moved = animator != null && animator.body == entity && animator.pose(model, walk, yaw * Mth.DEG_TO_RAD, pitch * Mth.DEG_TO_RAD);
        return RiderPose.pose(entity, model, yaw * Mth.DEG_TO_RAD, pitch * Mth.DEG_TO_RAD) || moved;
    }

    /** Brings the movement to this instant, before any walk or look. */
    private void sample(CombatAnimation now, float partialTick) {
        float time = waiting ? now.hold() : (age + partialTick * pace.step()) / 20;
        if (held) {
            time = Math.min(time, Math.max(now.hold(), age / 20f));
        }
        now.sample(time + skipped, moving);
        CombatAnimation tense = heldFor > 0 || waiting ? tense() : null;
        float since = time - now.hold();
        if (tense != null && since < LET_FLY) {
            towards.set(moving);
            tense.sample((heldFor + (waiting ? partialTick * pace.step() : 0)) / 20, moving);
            if (!waiting) {
                moving.mix(towards, Mth.clamp(since / LET_FLY, 0, 1));
            }
        }
        moving.strain((float) Mth.smoothstep(Mth.lerp(partialTick, strainBefore, strain)));
        if (time < BLEND) {
            towards.set(moving);
            moving.set(from);
            moving.mix(towards, (float) Mth.smoothstep(time / BLEND), WeaponHold.edge(body.getMainHandItem()).isDouble());
        }
    }

    /** Whether a skill moves the body of someone: a gesture, or a sword they lead. */
    public static boolean casts(Player player) {
        CombatAnimator animator = ALL.get(player.getId());
        return animator != null && animator.body == player && animator.style.equals(net.ctd.ctdmod.skill.SkillGesture.STYLE) && animator.fights();
    }

    /** How the body of someone was last drawn by its movements, or nothing. */
    @Nullable
    static BodyPose moved(Player player) {
        CombatAnimator animator = ALL.get(player.getId());
        return animator == null || animator.body != player || !animator.visible ? null : animator.shown;
    }

    /** How much someone is in the fight, 0 to 1. */
    static float amount(Player player, float partialTick) {
        CombatAnimator animator = ALL.get(player.getId());
        return animator == null || animator.body != player ? 0 : (float) Mth.smoothstep(Mth.lerp(partialTick, animator.before, animator.weight));
    }

    /** How far someone is from any blow, 0 to 1: see {@link Grip}. */
    static float poise(Player player, float partialTick) {
        CombatAnimator animator = ALL.get(player.getId());
        return animator == null || animator.body != player ? 1 : (float) Mth.smoothstep(Mth.lerp(partialTick, animator.poiseBefore, animator.poise));
    }

    /** How far the guard of someone is up, 0 to 1. */
    static float guard(Player player, float partialTick) {
        CombatAnimator animator = ALL.get(player.getId());
        return animator == null || animator.body != player ? 0 : (float) Mth.smoothstep(Mth.lerp(partialTick, animator.guardBefore, animator.guard));
    }

    /** How someone en garde sees their weapon. */
    static Grip ready(Player player) {
        return grip(player, CombatCue.STANCE, Grip.READY);
    }

    /** The same on guard. */
    static Grip guarding(Player player) {
        return grip(player, CombatCue.GUARD, Grip.GUARD);
    }

    private static Grip grip(Player player, String pose, Grip usual) {
        CombatAnimation told = movement(player, pose);
        return told == null || told.grip() == null ? usual : told.grip();
    }

    /** A movement as someone makes it in their style, or nothing if they do not fight. */
    @Nullable
    static CombatAnimation movement(Player player, String name) {
        CombatAnimator animator = ALL.get(player.getId());
        return animator == null || animator.body != player ? null : CombatAnimations.get(animator.style + "/" + name);
    }

    /** The movement of someone at this instant, before any walk or look. */
    @Nullable
    static BodyPose sampled(Player player, float partialTick) {
        CombatAnimator animator = ALL.get(player.getId());
        CombatAnimation now = animator == null || animator.body != player ? null : animator.current();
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
        usual.read(model, CombatBodyLayer.lean(body, body.getMainHandItem()));
        usual.string(WeaponHold.isBow(body.getMainHandItem()) ? BowString.LOOSE : null);
        visible = now != null && amount > 0 && !isOnlyHands(body);
        if (!visible) {
            return false;
        }
        sample(now, partialTick);
        shown.set(moving);
        shown.look(yaw, pitch);
        shown.walk(model, walking(walk) * (now.legs() ? (float) Mth.smoothstep(Mth.lerp(partialTick, poiseBefore, poise)) : 1), Mth.lerp(partialTick, wayBefore, way));
        shown.crouch((float) Mth.smoothstep(Mth.lerp(partialTick, lowBefore, low)));
        if (amount < 1) {
            BodyPose fighting = new BodyPose();
            fighting.set(shown);
            shown.set(usual);
            shown.mix(fighting, (float) Mth.smoothstep(amount), WeaponHold.edge(body.getMainHandItem()).isDouble());
        }
        shown.apply(model);
        CombatBodyLayer.dress(model);
        return true;
    }
}
