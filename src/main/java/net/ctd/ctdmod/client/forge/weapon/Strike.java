package net.ctd.ctdmod.client.forge.weapon;

import static net.ctd.ctdmod.client.forge.weapon.LightBrush.v;
import static net.ctd.ctdmod.client.forge.weapon.Modele.alea;

import com.mojang.blaze3d.systems.RenderSystem;
import com.mojang.blaze3d.vertex.PoseStack;
import java.util.HashMap;
import java.util.Map;
import javax.annotation.Nullable;
import net.ctd.ctdmod.client.forge.weapon.LightBrush.Light;
import net.ctd.ctdmod.client.combat.anim.CombatAnimator;
import net.ctd.ctdmod.client.fx.FxBrush;
import net.ctd.ctdmod.client.fx.WorldEffect;
import net.ctd.ctdmod.client.fx.WorldEffects;
import net.ctd.ctdmod.forge.weapon.SpiritWeaponItem;
import net.ctd.ctdmod.forge.weapon.WeaponKind;
import net.minecraft.client.Minecraft;
import net.minecraft.client.model.PlayerModel;
import net.minecraft.client.model.geom.ModelPart;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.util.Mth;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.HumanoidArm;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.phys.Vec3;
import org.joml.Matrix4f;
import org.joml.Quaternionf;
import org.joml.Vector3f;

/**
 * A usual blow with a forged weapon: one of the gestures of its kind, which follow each other as long as the blows do. It is only
 * drawn, from the swing every client knows of: damage, reach and speed are those of the game.
 */
final class Strike implements WorldEffect {
    /**
     * The arm turns from an angle to another in a plane tilted around the way ahead (0 upright, -90 from right to left, 90 from left
     * to right), or pushes the weapon straight ahead. Degrees, and pixels for the push; the wrist is at 90 when the weapon goes on
     * along the arm.
     */
    private record Gesture(float tilt, float from, float to, float wristFrom, float wristTo, float twistFrom, float twistTo, float pushFrom, float pushTo, float legs) {
        private boolean thrust() {
            return from == to;
        }
    }

    /** What a kind of weapon does; the light comes from the part of its blade between two points of its model. */
    private record Style(boolean twoHands, float sweep, Vector3f inner, Vector3f outer, SoundEvent sound, float pitch, Gesture... combo) {
    }

    private static final Map<WeaponKind, Style> STYLES = Map.of(
            // two quick thrusts, then the shaft sweeps wide
            WeaponKind.SPEAR, new Style(true, 0.13f, v(0, 0.45, 0), v(0, 1.05, 0), SoundEvents.TRIDENT_THROW.value(), 1.35f,
                    new Gesture(-8, -86, -86, 88, 90, 52, -38, -7, 10, 34),
                    new Gesture(10, -98, -98, 84, 88, 40, -46, -8, 11, -30),
                    new Gesture(82, -190, 0, 40, 92, -52, 48, 0, 2, 26)),
            // it never stops: down, up again on the other side, then all the weight from above
            WeaponKind.SABRE, new Style(false, 0.14f, v(0, 0.12, 0), v(0, 0.92, 0), SoundEvents.PLAYER_ATTACK_SWEEP, 1.05f,
                    new Gesture(-58, -190, -5, 20, 105, 42, -44, 0, 3, 26),
                    new Gesture(140, -170, -25, 25, 105, -44, 40, 0, 2, -24),
                    new Gesture(-18, -215, -20, 10, 108, 24, -26, -2, 5, 36)),
            // slow and heavy, both hands on the shaft
            WeaponKind.AXE, new Style(true, 0.17f, v(0, 0.25, 0), v(0, 0.72, 0), SoundEvents.PLAYER_ATTACK_STRONG, 0.65f,
                    new Gesture(-35, -205, -20, 25, 100, 38, -40, -2, 3, 28),
                    new Gesture(88, -185, -10, 35, 98, -52, 46, 0, 2, -26),
                    new Gesture(0, -220, -35, 5, 100, 8, -8, -4, 6, 40)),
            // the string of a bow does not fight, its limbs may push someone away
            WeaponKind.BOW, new Style(false, 0.13f, v(0, 0.10, 0), v(0, 0.55, 0), SoundEvents.PLAYER_ATTACK_WEAK, 0.9f,
                    new Gesture(-75, -175, -20, -12, 12, 34, -36, 0, 2, 20),
                    new Gesture(80, -165, -20, -12, 12, -36, 34, 0, 2, -18)),
            // straight, hook, uppercut
            WeaponKind.GAUNTLETS, new Style(false, 0.10f, v(0, -0.05, 0), v(0, 0.35, 0), SoundEvents.PLAYER_ATTACK_KNOCKBACK, 1.2f,
                    new Gesture(0, -90, -90, 90, 90, 50, -44, -6, 9, 34),
                    new Gesture(-84, -185, -45, 90, 90, 46, -52, 0, 4, 24),
                    new Gesture(-10, 25, -165, 90, 90, 30, -30, -2, 5, -30)),
            // four stings in the time of two blows of another
            WeaponKind.DAGGER, new Style(false, 0.09f, v(0, 0.05, 0), v(0, 0.48, 0), SoundEvents.PLAYER_ATTACK_SWEEP, 1.8f,
                    new Gesture(-60, -160, -35, 40, 100, 30, -34, 0, 4, 20),
                    new Gesture(95, -155, -35, 40, 100, -34, 32, 0, 4, -18),
                    new Gesture(0, -84, -84, 88, 90, 46, -40, -6, 10, 34),
                    new Gesture(-12, -200, -40, 150, 95, 14, -20, 0, 6, -28)),
            // the hand draws curves, the wind does the rest
            WeaponKind.FAN, new Style(false, 0.18f, v(0, 0.10, 0), v(0, 0.55, 0), SoundEvents.BREEZE_SHOOT, 1.5f,
                    new Gesture(-80, -180, -20, 30, 110, 44, -46, 0, 3, 18),
                    new Gesture(96, -175, -15, 30, 110, -46, 44, 0, 3, -16),
                    new Gesture(-10, 20, -135, 110, 60, 20, -20, -2, 5, 30)),
            WeaponKind.SWORD, new Style(false, 0.13f, v(0, 0.12, 0), v(0, 0.95, 0), SoundEvents.PLAYER_ATTACK_SWEEP, 1.35f,
                    new Gesture(-42, -175, -15, 25, 100, 28, -32, 0, 3, 22),
                    new Gesture(78, -165, -20, 30, 100, -38, 34, 0, 3, -18),
                    new Gesture(0, -88, -88, 86, 90, 48, -42, -5, 9, 38)),
            WeaponKind.SCYTHE, new Style(true, 0.18f, v(0, 0.35, 0), v(0, 0.72, 0), SoundEvents.TRIDENT_THROW.value(), 0.75f,
                    new Gesture(-78, -185, -5, 35, 95, 45, -50, 0, 2, 26),
                    new Gesture(100, -180, -15, 40, 95, -50, 45, 0, 2, -24),
                    new Gesture(-14, -205, -25, 20, 105, 12, -14, -2, 5, 36)));

    private static final float WIND = 0.05f;
    private static final float HOLD = 0.30f;
    private static final float END = 0.55f;
    /** After that, the next blow starts the combo again. */
    private static final int COMBO_TICKS = 26;
    /** Digging swings the arm much faster than any blow. */
    private static final int SHORTEST = 4;
    private static final int TRAIL = 14;
    private static final float REACH = 5;
    /** The hand of a player is drawn with that field of view, whatever the settings are. */
    static final float HAND_VIEW = (float) Math.tan(35 * Mth.DEG_TO_RAD);
    /** Before the eyes, the plane of a blow is raised so that its face shows. */
    private static final float PITCH = 16 * Mth.DEG_TO_RAD;
    /** The gust of a fan goes on after the gesture. */
    private static final float GUST = 0.5f;
    private static final Map<Integer, Strike> LAST = new HashMap<>();

    private final LivingEntity striker;
    private final int code;
    private final int rank;
    private final int rgb;
    private final WeaponKind kind;
    private final Style style;
    private final int step;
    private final Gesture gesture;
    private int age;
    private float shoulder = 2;
    private Vec3 hit;
    private float hitAt;

    // where the gesture starts from, and what was last shown for the next one to start from
    private final Quaternionf armFrom = new Quaternionf();
    private final Quaternionf arm = new Quaternionf();
    private final Quaternionf handFrom = new Quaternionf();
    private final Quaternionf hand = new Quaternionf();
    private final Vector3f placeFrom = new Vector3f();
    private final Vector3f place = new Vector3f();
    private float wristFrom;
    private float wrist;
    private float twistFrom;
    private float twist;
    private boolean posed;
    private boolean held;

    private Strike(LivingEntity striker, int code, Style style, int step, @Nullable Strike before) {
        this.striker = striker;
        this.code = code;
        this.rank = code % 6;
        this.rgb = WeaponMeshes.tint(code);
        this.kind = WeaponKind.values()[code / 6];
        this.style = style;
        this.step = step;
        this.gesture = style.combo[step];
        if (before != null && before.seconds(0) < END) {
            armFrom.set(before.arm);
            handFrom.set(before.hand);
            placeFrom.set(before.place);
            wristFrom = before.wrist;
            twistFrom = before.twist;
            posed = before.posed;
            held = before.held;
        }
    }

    // ------------------------------------------------------------------ which blows are under way

    /** Looks for players who have just swung. */
    static void watch(@Nullable ClientLevel level) {
        if (level == null) {
            LAST.clear();
            return;
        }
        LAST.values().removeIf(strike -> strike.striker.isRemoved() || strike.age > COMBO_TICKS);
        Minecraft minecraft = Minecraft.getInstance();
        for (Player player : level.players()) {
            if (!player.swinging || player.swingTime != 0 || player.swingingArm != InteractionHand.MAIN_HAND
                    || !(player.getMainHandItem().getItem() instanceof SpiritWeaponItem weapon) || player.isUsingItem()
                    || WeaponClient.casts(player) || CombatAnimator.draws(player) || player == minecraft.player && minecraft.gameMode.isDestroying()) {
                continue;
            }
            Strike before = LAST.get(player.getId());
            if (before != null && before.age < SHORTEST) {
                continue;
            }
            Style style = STYLES.get(weapon.kind());
            int step = before == null || before.code != weapon.code() ? 0 : (before.step + 1) % style.combo.length;
            Strike strike = new Strike(player, weapon.code(), style, step, before);
            LAST.put(player.getId(), strike);
            WorldEffects.add(strike);
        }
    }

    /** The blow someone gives with this weapon, or gave a moment ago. */
    @Nullable
    static Strike of(LivingEntity entity) {
        Strike strike = LAST.isEmpty() ? null : LAST.get(entity.getId());
        return strike != null && entity.getMainHandItem().getItem() instanceof SpiritWeaponItem weapon && weapon.code() == strike.code ? strike : null;
    }

    private float seconds(float partialTick) {
        return (age + partialTick) / 20;
    }

    /** How far the blade has gone, 0 to 1. */
    private float gone(float t) {
        float k = Mth.clamp((t - WIND) / style.sweep, 0, 1);
        return 1 - (1 - k) * (1 - k);
    }

    /** 0 while the gesture lasts, then up to 1 as the arm goes back to rest. */
    private static float rest(float t) {
        return Anime.lisse((t - HOLD) / (END - HOLD));
    }

    // ------------------------------------------------------------------ the body, seen by all

    private Quaternionf arm(float k) {
        return new Quaternionf().rotateY(Mth.lerp(k, gesture.twistFrom, gesture.twistTo) * Mth.DEG_TO_RAD).rotateZ(gesture.tilt * Mth.DEG_TO_RAD)
                .rotateX(Mth.lerp(k, gesture.from, gesture.to) * Mth.DEG_TO_RAD);
    }

    /** @return the wrist, for what is held */
    float pose(PlayerModel<?> model, float partialTick, float usualWrist) {
        float atRest = kind == WeaponKind.BOW ? -90 : usualWrist;                  // a bow hangs along the arm
        float t = seconds(partialTick);
        Quaternionf usual = new Quaternionf().rotationZYX(model.rightArm.zRot, model.rightArm.yRot, model.rightArm.xRot);
        if (!posed) {
            armFrom.set(usual);
            wristFrom = atRest;
            posed = true;
        }
        float in = Mth.clamp(t / WIND, 0, 1);
        float back = rest(t);
        float k = gone(t);
        armFrom.slerp(arm(k), in, arm).slerp(usual, back);
        wrist = Mth.lerp(back, Mth.lerp(in, wristFrom, Mth.lerp(k, gesture.wristFrom, gesture.wristTo)), atRest);
        twist = Mth.lerp(back, Mth.lerp(in, twistFrom, Mth.lerp(k, gesture.twistFrom, gesture.twistTo)), 0);
        float push = Mth.lerp(k, gesture.pushFrom, gesture.pushTo) * in * (1 - back);
        shoulder = model.rightArm.y;

        float turn = twist * Mth.DEG_TO_RAD;
        model.body.yRot = turn;
        model.rightArm.x = -5 * Mth.cos(turn);
        model.rightArm.z = 5 * Mth.sin(turn) - push;
        set(model.rightArm, arm);
        model.leftArm.x = 5 * Mth.cos(turn);
        model.leftArm.z = -5 * Mth.sin(turn);
        float whole = in * (1 - back);
        if (style.twoHands) {                                                      // the other hand holds the shaft too
            Vector3f to = held(arm, wrist).transformPosition(v(0, 0.22, 0)).mul(16).add(model.rightArm.x - model.leftArm.x, 0, model.rightArm.z - model.leftArm.z).normalize();
            Quaternionf reach = new Quaternionf().rotationZYX(0, (float) Mth.atan2(-to.x, -to.z), (float) -Math.acos(Mth.clamp(to.y, -1, 1)));
            set(model.leftArm, new Quaternionf().rotationZYX(model.leftArm.zRot, model.leftArm.yRot, model.leftArm.xRot).slerp(reach, whole));
        } else {
            model.leftArm.xRot = Mth.lerp(whole, model.leftArm.xRot, 0.35f + 0.4f * k);
            model.leftArm.zRot = Mth.lerp(whole, model.leftArm.zRot, -0.45f);
            model.leftArm.yRot = Mth.lerp(whole, model.leftArm.yRot, turn);
        }
        float legs = gesture.legs * Mth.DEG_TO_RAD * whole * (0.4f + 0.6f * k);
        model.rightLeg.xRot = Mth.lerp(0.8f * whole, model.rightLeg.xRot, legs);
        model.leftLeg.xRot = Mth.lerp(0.8f * whole, model.leftLeg.xRot, -legs);
        return wrist;
    }

    private static void set(ModelPart part, Quaternionf turn) {
        Vector3f angles = turn.getEulerAnglesZYX(new Vector3f());
        part.setRotation(angles.x, angles.y, angles.z);
    }

    /** From the model of a weapon to the shoulder that carries it, as the game and {@link WeaponClient} put it in the hand. */
    private Matrix4f held(Quaternionf arm, float wrist) {
        Matrix4f fist = new Matrix4f().rotate(arm).rotateX(-Mth.HALF_PI).rotateY(Mth.PI).translate(1 / 16f, 0, -0.545f);
        return grip(kind == WeaponKind.GAUNTLETS ? fist.translate(0, 0, 0.06f) : fist, wrist)
                .scale(kind == WeaponKind.DAGGER ? 1.5f : kind == WeaponKind.FAN ? 1.3f : 1.2f);
    }

    /** How a fist closes on a weapon; a gauntlet is worn along the arm. */
    private Matrix4f grip(Matrix4f fist, float wrist) {
        return switch (kind) {
            case GAUNTLETS -> fist.rotateX(-Mth.HALF_PI);
            case FAN -> fist.rotateX(-wrist * Mth.DEG_TO_RAD).rotateY(50 * Mth.DEG_TO_RAD);
            case BOW -> fist.rotateX(-wrist * Mth.DEG_TO_RAD).rotateY(Mth.PI);
            default -> fist.rotateX(-wrist * Mth.DEG_TO_RAD).rotateY(Mth.HALF_PI);
        };
    }

    /** From the model of the weapon to the feet of the one who strikes, in the axes of the world. */
    private Matrix4f weapon(float k, float partialTick) {
        float turn = Mth.lerp(k, gesture.twistFrom, gesture.twistTo) * Mth.DEG_TO_RAD;
        return body(partialTick).translate(-5 * Mth.cos(turn) / 16, shoulder / 16, (5 * Mth.sin(turn) - Mth.lerp(k, gesture.pushFrom, gesture.pushTo)) / 16)
                .mul(held(arm(k), Mth.lerp(k, gesture.wristFrom, gesture.wristTo)));
    }

    private Matrix4f body(float partialTick) {
        return new Matrix4f().rotateY((180 - Mth.rotLerp(partialTick, striker.yBodyRotO, striker.yBodyRot)) * Mth.DEG_TO_RAD)
                .scale(-0.9375f, -0.9375f, 0.9375f).translate(0, -1.501f, 0);
    }

    // ------------------------------------------------------------------ the hand, seen by the player themselves

    /** Where a weapon rests before the eyes, without its size. */
    private Matrix4f resting() {
        return new Matrix4f().translate(0.56f, -0.52f, -0.72f).mul(inHand(kind, 1));
    }

    /** How a weapon is turned in the hand its owner sees, 1 for the right one and -1 for the left one. */
    static Matrix4f inHand(WeaponKind kind, float side) {
        Matrix4f place = new Matrix4f().translate(0, 0.08f, 0);
        if (kind == WeaponKind.GAUNTLETS) {
            return place.rotateX(-35 * Mth.DEG_TO_RAD).rotateY(side * 20 * Mth.DEG_TO_RAD);
        }
        return place.rotateY(side * 12 * Mth.DEG_TO_RAD).rotateX((kind == WeaponKind.BOW ? -8 : -28) * Mth.DEG_TO_RAD)
                .rotateY((kind == WeaponKind.FAN ? 20 : kind == WeaponKind.BOW ? 180 + side * 20 : 90 + side * 40) * Mth.DEG_TO_RAD);
    }

    static float sizeInHand(WeaponKind kind) {
        return kind == WeaponKind.GAUNTLETS ? 0.9f : kind == WeaponKind.DAGGER ? 0.95f : 0.75f;
    }

    private Matrix4f before(float k) {
        // the view follows the head, not the hips: only a part of their turn is seen
        Quaternionf turn = new Quaternionf().rotateY(0.3f * Mth.lerp(k, gesture.twistFrom, gesture.twistTo) * Mth.DEG_TO_RAD).rotateZ(gesture.tilt * Mth.DEG_TO_RAD)
                .rotateX(Mth.lerp(k, gesture.from, gesture.to) * Mth.DEG_TO_RAD);
        return grip(new Matrix4f().translate(0.22f, -0.42f, -0.34f - 0.035f * Mth.lerp(k, gesture.pushFrom, gesture.pushTo)).rotateX(PITCH).rotateZ(Mth.PI).rotate(turn)
                .translate(0, 0.42f, 0).rotateX(-Mth.HALF_PI).rotateY(Mth.PI),
                Mth.lerp(k, gesture.wristFrom, gesture.wristTo));
    }

    void hold(PoseStack pose, float partialTick) {
        float t = seconds(partialTick);
        Matrix4f rest = resting();
        if (!held) {
            handFrom.setFromNormalized(rest);
            rest.getTranslation(placeFrom);
            held = true;
        }
        Matrix4f blow = before(gone(t));
        float in = Mth.clamp(t / WIND, 0, 1);
        float back = rest(t);
        handFrom.slerp(new Quaternionf().setFromNormalized(blow), in, hand).slerp(new Quaternionf().setFromNormalized(rest), back);
        placeFrom.lerp(blow.getTranslation(new Vector3f()), in, place).lerp(rest.getTranslation(new Vector3f()), back);
        pose.mulPose(new Matrix4f().translation(place).rotate(hand).mul(inHand(kind, 1).invert()));
    }

    // ------------------------------------------------------------------ light and sound

    @Override
    public void tick() {
        age++;
        if (age == 1) {
            float pitch = style.pitch + 0.12f * (step - 1) - 0.05f * rank;
            WorldEffects.sound(center(), style.sound, 0.45f + 0.08f * rank, pitch);
            if (rank >= 3) {
                WorldEffects.sound(center(), SoundEvents.BREEZE_SHOOT, 0.35f + 0.1f * (rank - 3), 1.5f - 0.2f * (rank - 3));
            }
        }
        if (hit == null && age <= 6) {
            touch();
        }
    }

    /** Someone right ahead has just been hurt: the blade goes through them. */
    private void touch() {
        Vec3 way = Vec3.directionFromRotation(0, striker.getYRot());
        for (LivingEntity target : striker.level().getEntitiesOfClass(LivingEntity.class, striker.getBoundingBox().inflate(REACH),
                e -> e != striker && e.hurtDuration > 0 && e.hurtTime >= e.hurtDuration - 1)) {
            Vec3 to = target.position().subtract(striker.position());
            if (to.lengthSqr() < REACH * REACH && to.normalize().dot(way) > 0.5) {
                hit = target.position().add(0, 0.6 * target.getBbHeight(), 0).subtract(to.normalize().scale(0.4 * target.getBbWidth()));
                hitAt = Math.max(seconds(0), WIND + 0.4f * style.sweep);
                WorldEffects.sound(hit, style.twoHands ? SoundEvents.PLAYER_ATTACK_STRONG : SoundEvents.PLAYER_ATTACK_CRIT, 0.7f + 0.1f * rank, 1.1f - 0.08f * rank);
                if (rank >= 4) {
                    WorldEffects.sound(hit, SoundEvents.LIGHTNING_BOLT_IMPACT, 0.35f, 1.6f);
                }
                return;
            }
        }
    }

    @Override
    public boolean isOver() {
        return seconds(0) > END + (kind == WeaponKind.FAN ? GUST : 0.1f) || striker.isRemoved();
    }

    @Override
    public Vec3 center() {
        return striker.position().add(0, 1, 0);
    }

    @Override
    public double reach() {
        return 48;
    }

    @Override
    public float shake(float partialTick) {
        return hit == null ? 0 : (0.05f + 0.035f * rank) * LightArt.fade(seconds(partialTick), hitAt, 0.18f);
    }

    @Override
    public void render(FxBrush fx, float partialTick) {
        float t = seconds(partialTick);
        Minecraft minecraft = Minecraft.getInstance();
        Vec3 feet = striker.getPosition(partialTick).subtract(fx.camera());
        LightBrush b = new LightBrush(new Matrix4f().translate((float) feet.x, (float) feet.y, (float) feet.z));
        boolean own = striker == minecraft.getCameraEntity() && minecraft.options.getCameraType().isFirstPerson();
        if (!own) {
            trail(b, t, k -> weapon(k, partialTick));
        }
        waves(b, t, partialTick);
        if (kind == WeaponKind.FAN) {
            gust(b, t - WIND - 0.4f * style.sweep);
        } else if (kind == WeaponKind.AXE && step == 2) {
            quake(b, t - WIND - 0.8f * style.sweep);
        }
        if (hit != null) {
            impact(b, t - hitAt, new Vector3f(hit.subtract(striker.getPosition(partialTick)).toVector3f()));
        }
        b.paint();
        if (own) {
            // before the eyes: drawn farther than the hand, but at the same place of the screen
            float wide = 1 / RenderSystem.getProjectionMatrix().m11() / HAND_VIEW;
            LightBrush eyes = new LightBrush(new Matrix4f().rotate(minecraft.gameRenderer.getMainCamera().rotation()));
            trail(eyes, t, k -> new Matrix4f().scale(1.7f * wide, 1.7f * wide, 1.7f).mul(before(k)).scale(sizeInHand(kind)));
            eyes.paint();
        }
    }

    private interface Path {
        Matrix4f at(float k);
    }

    /** What the edge leaves behind it. */
    private void trail(LightBrush b, float t, Path path) {
        float shown = 1 - Mth.clamp((t - WIND - style.sweep) / (0.14f + 0.025f * rank), 0, 1);
        float head = gone(t);
        if (head <= 0 || shown <= 0) {
            return;
        }
        shown *= shown;
        if (gesture.thrust()) {
            Matrix4f now = path.at(head);
            Vector3f tip = now.transformPosition(new Vector3f(style.outer));
            Vector3f way = now.transformDirection(v(0, 1, 0)).normalize();
            Vector3f back = new Vector3f(tip).fma(-1.3f * head, way);
            Vector3f far = new Vector3f(tip).fma((0.5f + 0.3f * rank) * Anime.vif((t - WIND) / 0.16f), way);
            b.line(Light.CUT, back, far, 0.16f + 0.03f * rank, rgb, 0.95f * shown, 1);
            b.line(Light.SPARK, back, far, 0.22f + 0.04f * rank, rgb, 0.7f * shown, 2);
            for (int i = 0; i < 4 + 2 * rank; i++) {
                Vector3f off = v(alea(i, -1, 1), alea(i + 20, -1, 1), alea(i + 40, -1, 1)).mul(0.22f);
                float ahead = alea(i + 60, 0, 0.9f + 0.3f * rank) * head;
                b.line(Light.SPARK, new Vector3f(back).add(off).fma(ahead, way), new Vector3f(back).add(off).fma(ahead + 0.5f, way), 0.018f, rgb, 0.8f * shown, i);
            }
            return;
        }
        float tail = Mth.clamp(head - 0.9f, 0, 1) + (1 - shown) * 0.5f * head;
        Vector3f[] inner = new Vector3f[TRAIL + 1];
        Vector3f[] outer = new Vector3f[TRAIL + 1];
        for (int i = 0; i <= TRAIL; i++) {
            float along = (float) i / TRAIL;
            Matrix4f at = path.at(Mth.lerp(along, tail, head));
            outer[i] = at.transformPosition(new Vector3f(style.outer));
            inner[i] = at.transformPosition(new Vector3f(style.inner)).lerp(outer[i], 0.8f * (1 - along));
        }
        b.trail(LightBrush.Light.SLASH, inner, outer, rgb, (0.55f + 0.08f * rank) * shown, step);
        // the same, turned to the viewer: seen by its edge, the trail would be but a line
        float lit = (0.45f + 0.07f * rank) * shown;
        b.ribbon(Light.SLASH, outer, k -> (0.10f + 0.035f * rank) * Mth.sin(Mth.PI * (0.08f + 0.84f * k)), rgb, k -> lit, true, step + 3);
        if (rank >= 2) {
            b.ribbon(Light.CUT, outer, k -> 0.05f + 0.012f * rank, rgb, k -> k * 0.9f * shown(t), true, 1);
        }
        for (int i = 0; i < 3 * rank; i++) {                                       // sparks that fly off the edge
            int from = (int) alea(i, 2, TRAIL);
            Vector3f way = new Vector3f(outer[from]).sub(outer[from - 1]).normalize(alea(i + 30, 0.15f, 0.45f));
            Vector3f p = new Vector3f(outer[from]).fma(2.5f * (1 - shown), way).add(0, alea(i + 50, -0.05f, 0.10f), 0);
            b.line(Light.SPARK, new Vector3f(p).sub(way), p, 0.02f, rgb, shown, i);
        }
    }

    private float shown(float t) {
        return 1 - Mth.clamp((t - WIND - style.sweep) / 0.2f, 0, 1);
    }

    /** From the divine rank on, the blow goes on by itself: its curve leaves the blade and widens. */
    private void waves(LightBrush b, float t, float partialTick) {
        if (gesture.thrust()) {
            return;
        }
        for (int n = 0; n < rank - 2; n++) {
            float k = (t - WIND - 0.6f * style.sweep - 0.06f * n) / 0.32f;
            if (k <= 0 || k >= 1) {
                continue;
            }
            float wide = 1.05f + (0.55f + 0.12f * rank) * Anime.vif(k);
            Vector3f centre = body(partialTick).transformPosition(v(0, 0.2, 0));
            Vector3f[] inner = new Vector3f[TRAIL + 1];
            Vector3f[] outer = new Vector3f[TRAIL + 1];
            for (int i = 0; i <= TRAIL; i++) {
                float along = (float) i / TRAIL;
                outer[i] = weapon(0.15f + 0.8f * along, partialTick).transformPosition(new Vector3f(style.outer)).sub(centre).mul(wide).add(centre);
                inner[i] = new Vector3f(outer[i]).lerp(centre, 0.22f * Mth.sin(along * Mth.PI) * (1 - k));
            }
            b.trail(LightBrush.Light.SLASH, inner, outer, rgb, 0.55f * (1 - k) * (1 - k), 7 + n);
        }
    }

    /** A fan pushes the air ahead: a swirl of petals and streaks of wind, longer with the rank. Nobody is hurt by it. */
    private void gust(LightBrush b, float t) {
        float k = t / (GUST + 0.15f);
        if (k <= 0 || k >= 1) {
            return;
        }
        float yaw = -striker.getYRot() * Mth.DEG_TO_RAD;
        float far = (2.6f + 0.55f * rank) * Anime.vif(k);
        float shown = Mth.sin(Mth.PI * Mth.sqrt(k)) * (0.6f + 0.08f * rank);
        float spin = step == 1 ? -1 : 1;
        for (int i = 0; i < 20 + 7 * rank; i++) {
            float ahead = 0.7f + far * alea(i, 0.35f, 1);
            float w = i * 2.399f + spin * (5 * k + 0.8f * ahead);
            float wide = alea(i + 90, 0.25f, 0.45f) * (0.6f + 0.35f * ahead);
            Vector3f p = v(1.3f * wide * Mth.cos(w), 1.15f + 0.8f * wide * Mth.sin(w), ahead).rotateY(yaw);
            Vector3f way = v(-1.3f * wide * spin * Mth.sin(w), 0.8f * wide * spin * Mth.cos(w), 0.5f).normalize().rotateY(yaw);
            if (i % 3 == 0) {
                b.line(Light.SPARK, new Vector3f(p).fma(-0.7f, way), p, 0.03f, 0xE8F4FF, 0.7f * shown, i);
            } else {
                b.line(Light.PETAL, new Vector3f(p).fma(-0.14f, way), new Vector3f(p).fma(0.14f, way), 0.08f, rgb, shown, i);
            }
        }
        for (int n = 0; n < 2 + rank / 2; n++) {                                   // curls of wind that wind up as they go
            Vector3f[] curl = new Vector3f[17];
            for (int i = 0; i < curl.length; i++) {
                float along = i / 16f;
                float ahead = 0.6f + far * Mth.clamp(k * 1.5f - 0.35f * (1 - along), 0, 1);
                float w = n * Mth.TWO_PI / (2 + rank / 2) + spin * (4 * along + 5 * k);
                float wide = 0.25f + 0.22f * ahead;
                curl[i] = v(1.3f * wide * Mth.cos(w), 1.15f + 0.8f * wide * Mth.sin(w), ahead).rotateY(yaw);
            }
            b.ribbon(Light.SLASH, curl, l -> 0.05f + 0.16f * l, 0xDCEBF5, l -> 0.45f * shown, true, n);
        }
    }

    /** The axe falls: the ground takes the light of it. */
    private void quake(LightBrush b, float t) {
        float shown = LightArt.fade(t, 0, 0.4f);
        if (t < 0 || shown <= 0) {
            return;
        }
        Vector3f at = v(0, 0.04f, 1.7f).rotateY(-striker.yBodyRot * Mth.DEG_TO_RAD);
        float open = Anime.vif(t / 0.22f);
        b.ground(Light.SHOCK, at.x, at.y, at.z, (0.8f + 0.28f * rank) * open, rgb, 0.8f * shown, 2);
        b.ground(Light.GROUND, at.x, at.y + 0.01f, at.z, 0.8f + 0.28f * rank, rgb, shown, 5);
        for (int i = 0; i < 5 + 3 * rank; i++) {
            float w = i * 2.399f;
            Vector3f p = new Vector3f(at).add(Mth.cos(w) * open * alea(i, 0.3f, 1.2f), open * alea(i + 9, 0.2f, 0.9f), Mth.sin(w) * open * alea(i, 0.3f, 1.2f));
            b.line(Light.SPARK, new Vector3f(p).sub(0, 0.25f, 0), p, 0.03f, rgb, shown, i);
        }
    }

    private void impact(LightBrush b, float t, Vector3f at) {
        float shown = LightArt.fade(t, 0, 0.22f + 0.02f * rank);
        if (t < 0 || shown <= 0) {
            return;
        }
        float open = Anime.vif(t / 0.18f);
        b.facing(Light.STAR, at, (0.7f + 0.16f * rank) * (0.5f + 0.5f * open), 0.4f * step, rgb, shown, step);
        float turn = (gesture.tilt + 90) * Mth.DEG_TO_RAD;
        b.oval(Light.CUT, at, 0.12f, (0.8f + 0.18f * rank) * open, turn, rgb, shown, 3);
        if (rank >= 4) {
            b.facing(Light.SHOCK, at, 0.2f * rank * open, 0, rgb, 0.45f * shown * shown, 4);
        }
        for (int i = 0; i < 6 + 3 * rank; i++) {
            Vector3f way = v(alea(i, -1, 1), alea(i + 10, -0.5f, 1), alea(i + 20, -1, 1)).normalize();
            float far = open * alea(i + 30, 0.4f, 0.9f + 0.15f * rank);
            b.line(Light.SPARK, new Vector3f(at).fma(0.5f * far, way), new Vector3f(at).fma(far, way), 0.03f, rgb, shown, i);
        }
    }

    // ------------------------------------------------------------------

    /** Before the eyes of the player: the gesture under way, or the weapon at rest while its last blow is recent. */
    static boolean holds(PoseStack pose, LocalPlayer player, HumanoidArm side, float partialTick) {
        Strike strike = side == HumanoidArm.RIGHT && player.getMainArm() == side ? of(player) : null;
        if (strike != null) {
            strike.hold(pose, partialTick);
        }
        return strike != null;
    }
}
