package net.ctd.ctdmod.client.forge.weapon;

import net.ctd.ctdmod.combat.WeaponTemper;
import org.jetbrains.annotations.Nullable;
import org.joml.Matrix4f;
import org.joml.Vector3f;

import com.mojang.blaze3d.systems.RenderSystem;

import net.ctd.ctdmod.client.combat.anim.BodyPose;
import net.ctd.ctdmod.client.combat.anim.CombatAnimation;
import net.ctd.ctdmod.client.combat.anim.CombatAnimator;
import net.ctd.ctdmod.client.combat.anim.FirstPersonFight;
import net.ctd.ctdmod.client.combat.anim.Swing;
import net.ctd.ctdmod.client.fx.FxBrush;
import net.ctd.ctdmod.client.fx.WorldEffect;
import net.ctd.ctdmod.client.fx.WorldEffects;
import net.ctd.ctdmod.forge.weapon.SpiritWeaponItem;
import net.ctd.ctdmod.forge.weapon.WeaponKind;
import net.ctd.ctdmod.forge.weapon.WeaponRank;
import net.minecraft.client.Minecraft;
import net.minecraft.client.player.AbstractClientPlayer;
import net.minecraft.client.resources.PlayerSkin;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.phys.Vec3;

/** The light a blade leaves where it cuts, along the very path of the hand, and its sound. */
public class BladeTrail implements WorldEffect {
    private static final int STEPS = 18;
    /** Seconds the light takes to die. */
    private static final float FADE = 0.28f;
    /** Seconds the blade still draws once it hurts no more: it goes on to where it stops. */
    private static final float FOLLOW = 0.08f;
    private static final int STEEL = 0xDCE6F0;
    /** The primordial sword cuts in the red of its wisps. */
    private static final int DEMON = 0xD0101C;
    private static final int DEMON_RANK = 5;
    /** What the renderer of the players does to their model. */
    private static final float MODEL_SCALE = 0.9375f;
    private static final float MODEL_FOOT = 1.501f;
    private static final float CROUCH = 0.125f;
    private static final float FURTHER = 1.7f;
    /** Half of the width of a thread, with its glow. */
    private static final float THREAD = 0.075f;

    private final LivingEntity player;
    private final CombatAnimation movement;
    /** When it starts to cut, in seconds. */
    private final float cuts;
    /** A point that goes in leaves a line, not the arc of the arm that brings it. */
    private final float start;
    private final float end;
    private final int rgb;
    private final int rank;
    private final WeaponHold.Edge edge;
    private final BodyPose pose = new BodyPose();
    private float age;
    private boolean heard;
    /** Ticks for which its time goes at this pace: what waits does not go on between two ticks either. */
    private int still;
    private float pace;
    private boolean givenUp;

    public BladeTrail(LivingEntity player, CombatAnimation movement) {
        this(player, movement, movement.cutFrom(), movement.cutTo(), movement.pierces());
    }

    /** One of the other blows of the same movement. */
    public BladeTrail(LivingEntity player, CombatAnimation movement, Swing swing) {
        this(player, movement, swing.from(), swing.to(), false);
    }

    private BladeTrail(LivingEntity player, CombatAnimation movement, float from, float to, boolean pierces) {
        this.player = player;
        this.movement = movement;
        cuts = from;
        start = pierces ? (from + to) / 2 : from;
        end = to + FOLLOW;
        SpiritWeaponItem weapon = weapon(player);
        rgb = light(player);
        rank = weapon == null ? 0 : weapon.rank().ordinal();
        edge = WeaponHold.edge(player.getMainHandItem());
    }

    @Nullable
    private static SpiritWeaponItem weapon(LivingEntity player) {
        return player.getMainHandItem().getItem() instanceof SpiritWeaponItem item ? item : null;
    }

    /** Whether all that is seen of its cut is a hair of light. */
    private static boolean isThin(LivingEntity player) {
        SpiritWeaponItem weapon = weapon(player);
        return weapon != null && weapon.kind() == WeaponKind.KATANA;
    }

    /** The colour of the light the weapon of someone leaves. */
    static int light(LivingEntity player) {
        SpiritWeaponItem weapon = weapon(player);
        return TemperFire.color(player, weapon == null ? STEEL : weapon.kind() == WeaponKind.SWORD && weapon.rank().ordinal() == DEMON_RANK ? DEMON : weapon.rank().color());
    }

    /** Whether that weapon has a light of its own: that of a Mortal is plain metal, unless a flame burns on it. */
    static boolean hasLight(LivingEntity player) {
        SpiritWeaponItem weapon = weapon(player);
        return weapon != null && weapon.rank() != WeaponRank.MORTAL || WeaponTemper.on(player) != null;
    }

    /** The movement holds this part of a tick back. */
    public void hold(float part) {
        age -= part;
        pace = 1 - part;
        still = 2;
    }

    /** Another movement takes its place: a blade that has not cut yet leaves nothing. */
    public void replace() {
        givenUp = age / 20f < cuts;
    }

    @Override
    public void tick() {
        age++;
        still = Math.max(0, still - 1);
        if (!heard && !givenUp && age / 20f >= cuts) {
            heard = true;
            WorldEffects.sound(center(), SoundEvents.PLAYER_ATTACK_SWEEP, 0.45f + 0.08f * rank, 1.35f - 0.05f * rank);
        }
    }

    @Override
    public boolean isOver() {
        return givenUp || age / 20f > end + FADE || player.isRemoved();
    }

    /** From the frame of the model of the player to the world, around the camera. */
    static Matrix4f body(LivingEntity player, Vec3 camera, float partialTick) {
        Vec3 feet = player.getPosition(partialTick).subtract(camera);
        float scale = MODEL_SCALE * player.getScale();
        return new Matrix4f().translate((float) feet.x, (float) feet.y - (player.isCrouching() ? CROUCH * player.getScale() : 0), (float) feet.z)
                .rotateY((180 - Mth.rotLerp(partialTick, player.yBodyRotO, player.yBodyRot)) * Mth.DEG_TO_RAD)
                .scale(-scale, -scale, scale).translate(0, -MODEL_FOOT, 0);
    }

    /** The hands are drawn with a view of their own; the trail is drawn further than them, at the same place of the screen. */
    private static Matrix4f beforeEyes() {
        return eyes().mul(FirstPersonFight.view());
    }

    /** The same from where the hands are drawn. */
    static Matrix4f eyes() {
        float wide = 1 / RenderSystem.getProjectionMatrix().m11() / Strike.HAND_VIEW;
        return new Matrix4f().scale(FURTHER * wide, FURTHER * wide, FURTHER);
    }

    @Override
    public void render(FxBrush fx, float partialTick) {
        Minecraft minecraft = Minecraft.getInstance();
        float time = (age + partialTick * (still > 0 ? pace : 1)) / 20;
        if (givenUp || time <= start) {
            return;
        }
        Vector3f further = WeaponHold.further(player.getMainHandItem());
        boolean own = CombatAnimator.isOnlyHands(player);
        float head = Math.min(time, end);
        float shown = 1 - Mth.clamp((time - end) / FADE, 0, 1);
        float tail = Mth.lerp((1 - shown) * 0.7f, start, head);
        boolean slim = player instanceof AbstractClientPlayer client && client.getSkin().model() == PlayerSkin.Model.SLIM;
        float walk = player.walkAnimation.speed(partialTick);
        float pitch = player.getViewXRot(partialTick) * Mth.DEG_TO_RAD;
        Matrix4f body = own ? beforeEyes() : body(player, fx.camera(), partialTick);
        Sampler sampler = place -> {
            Vector3f[] points = new Vector3f[STEPS + 1];
            for (int i = 0; i <= STEPS; i++) {
                movement.sample(Mth.lerp((float) i / STEPS, tail, head), pose);
                points[i] = place.at(body, own ? framed(pose, further) : pose.aimed(pitch, walk, player.isCrouching()));
            }
            return points;
        };
        LightBrush light = new LightBrush(own ? new Matrix4f().rotate(minecraft.gameRenderer.getMainCamera().rotation()) : new Matrix4f());
        draw(light, sampler, slim, rgb, shown);
        light.paint();
    }

    /** How the one who strikes sees their own body. @param further how much further than usual the weapon is shown */
    protected BodyPose framed(BodyPose body, Vector3f further) {
        return FirstPersonFight.framed(body, further);
    }

    protected WeaponHold.Edge edge() {
        return edge;
    }

    protected CombatAnimation movement() {
        return movement;
    }

    /** Where a point of the body, or of what it holds, was at each instant of the trail. */
    protected interface Sampler {
        interface Place {
            Vector3f at(Matrix4f body, BodyPose pose);
        }

        Vector3f[] points(Place place);
    }

    void draw(LightBrush light, Sampler sampler, boolean slim, int rgb, float shown) {
        Vector3f[] outer = sampler.points((body, pose) -> new Matrix4f(body).mul(pose.held(slim)).transformPosition(new Vector3f(edge.aside(), edge.to(), 0)));
        Vector3f[] inner = sampler.points((body, pose) -> new Matrix4f(body).mul(pose.held(slim)).transformPosition(new Vector3f(edge.fromAside(), edge.from(), 0)));
        for (int i = 0; i <= STEPS; i++) {
            inner[i].lerp(outer[i], 0.45f * (1 - (float) i / STEPS));
        }
        if (isThin(player)) {
            Hairline.draw(light, outer, THREAD, rgb, shown);
            return;
        }
        light.trail(LightBrush.Light.VEIL, inner, outer, rgb, (0.75f + 0.05f * rank) * shown * (edge.isDouble() ? 1 : shown), 0);
        if (!edge.isDouble()) {
            Threads.draw(light, inner, outer, rgb, shown);
        }
        // the same, turned to the viewer: seen by its edge, the trail would be but a line
        float lit = (0.22f + 0.05f * rank) * shown * shown;
        light.ribbon(LightBrush.Light.SLASH, outer, k -> (0.05f + 0.015f * rank) * Mth.sin(Mth.PI * (0.08f + 0.84f * k)), rgb, k -> lit, true, 3);
    }

    @Override
    public Vec3 center() {
        return player.position().add(0, player.getBbHeight() * 0.6, 0);
    }

    @Override
    public double reach() {
        return 64;
    }
}
