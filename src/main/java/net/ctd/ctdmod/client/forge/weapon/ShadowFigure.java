package net.ctd.ctdmod.client.forge.weapon;

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

import org.jetbrains.annotations.Nullable;
import org.joml.Matrix4f;
import org.joml.Vector3f;

import com.mojang.blaze3d.vertex.PoseStack;

import net.ctd.ctdmod.client.combat.anim.BodyPose;
import net.ctd.ctdmod.client.combat.anim.CombatAnimation;
import net.ctd.ctdmod.client.combat.anim.CombatAnimations;
import net.ctd.ctdmod.client.combat.anim.Silhouette;
import net.ctd.ctdmod.client.fx.FxBrush;
import net.ctd.ctdmod.client.fx.WorldEffect;
import net.ctd.ctdmod.client.fx.WorldEffects;
import net.ctd.ctdmod.combat.Fighter;
import net.ctd.ctdmod.combat.boon.Shadows;
import net.ctd.ctdmod.network.ShadowPayload;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.Vec3;

/** A shadow someone left in the pose of a blow. It waits; once sent it goes through the one it was left for, in the time of a blink. */
public final class ShadowFigure implements WorldEffect {
    private static final int DARK = 0x2A2440;
    private static final float SEEN = 0.55f;
    /** Ticks to appear, to go through someone, and to fade behind them. */
    private static final float APPEARS = 4;
    private static final float DASH = 3;
    private static final float FADES = 12;
    /** Ticks one may wait at most: it was never sent. */
    private static final int FORGOTTEN = 220;
    private static final int WAITING = Integer.MAX_VALUE;
    /** How far behind the one it cuts it stops, in blocks. */
    private static final double BEYOND = 3.2;
    /** How long the cuts are, and how steep each may be: seen from the ground, level ones would all be the same. */
    private static final float CUTS = 1.7f;
    private static final float[] STEEP = {0, 0.5f, -0.5f, 0.25f, -0.3f, 0.8f, -0.75f};
    private static final float MODEL_SCALE = 0.9375f;
    private static final float MODEL_FOOT = 1.501f;
    private static final int[] HANDS = {-1, 1};
    private static final int THREADS = 3;

    private static final List<ShadowFigure> STANDING = new ArrayList<>();

    private final LivingEntity owner;
    private final Entity target;
    private final Vec3 at;
    private final float yaw;
    private final BodyPose pose = new BodyPose();
    /** Where it goes, known when it leaves. */
    @Nullable
    private Vec3 end;
    /** Ticks before it strikes. */
    private int falls = WAITING;
    private int age;

    private ShadowFigure(LivingEntity owner, Entity target, CombatAnimation movement, Vec3 at, float yaw) {
        this.owner = owner;
        this.target = target;
        this.at = at;
        this.yaw = yaw;
        movement.sample(movement.cutTo(), pose);
    }

    public static void leave(Level level, ShadowPayload told) {
        CombatAnimation movement = CombatAnimations.get(told.movement());
        Entity target = level.getEntity(told.target());
        if (!(level.getEntity(told.entity()) instanceof LivingEntity owner)) {
            return;
        }
        if (owner == Minecraft.getInstance().player && Fighter.of(owner).boon() instanceof Shadows shadows) {
            shadows.add();
        }
        STANDING.removeIf(one -> one.isOver() || one.owner.level() != level);
        if (target != null && movement != null) {
            ShadowFigure figure = new ShadowFigure(owner, target, movement, told.at(), told.yaw());
            STANDING.add(figure);
            WorldEffects.add(figure);
            WorldEffects.sound(told.at(), SoundEvents.ILLUSIONER_MIRROR_MOVE, 0.5f, 0.7f + 0.05f * STANDING.size());
        }
    }

    /** All those someone left strike together, this many ticks from now. */
    public static void send(int entity, int ticks) {
        STANDING.stream().filter(one -> one.owner.getId() == entity && one.falls == WAITING).forEach(one -> one.falls = Math.max(1, ticks));
    }

    /** Whether some of theirs still stand; or, once sent, are about to strike. */
    static boolean stand(LivingEntity owner, boolean sent) {
        return STANDING.stream().anyMatch(one -> one.owner == owner && !one.isOver() && (!sent || one.falls != WAITING));
    }

    /** The cuts of all those of the same one: they strike at this very tick. */
    private static void open(LivingEntity owner) {
        List<ShadowFigure> all = STANDING.stream().filter(one -> one.owner == owner && one.falls != WAITING).toList();
        STANDING.removeAll(all);
        Map<Entity, List<Vector3f>> cuts = new LinkedHashMap<>();
        for (int i = 0; i < all.size(); i++) {
            ShadowFigure one = all.get(i);
            float turn = one.yaw * Mth.DEG_TO_RAD;
            cuts.computeIfAbsent(one.target, target -> new ArrayList<>()).add(new Vector3f(-Mth.sin(turn), STEEP[i % STEEP.length], Mth.cos(turn)).normalize());
        }
        cuts.forEach((target, ways) -> WorldEffects.add(new ClawCuts(target, ways, CUTS, BladeTrail.light(owner))));
    }

    @Override
    public void tick() {
        age++;
        if (falls == WAITING) {
            return;
        }
        falls--;
        if (falls <= DASH && end == null) {
            Vec3 through = target.position().subtract(at).multiply(1, 0, 1);
            end = target.position().add(through.normalize().scale(BEYOND));
        }
        if (falls <= 0 && STANDING.contains(this)) {
            open(owner);
        }
    }

    @Override
    public boolean isOver() {
        return falls <= -FADES || falls == WAITING && age > FORGOTTEN || owner.isRemoved();
    }

    @Override
    public void render(FxBrush fx, float partialTick) {
        float left = falls == WAITING ? DASH : falls - partialTick;
        float shown = (float) Mth.smoothstep(Math.min(1, (age + partialTick) / APPEARS)) * Mth.clamp(1 + left / FADES, 0, 1);
        float gone = Mth.clamp(1 - left / DASH, 0, 1);
        Matrix4f there = frame(fx, end == null ? at : at.lerp(end, gone));
        PoseStack stack = fx.pose();
        stack.pushPose();
        stack.mulPose(there);
        Silhouette.draw(owner, pose, stack, fx.buffers(), Math.round(255 * SEEN * shown) << 24 | DARK);
        stack.popPose();
        if (fx.buffers() instanceof MultiBufferSource.BufferSource now) {
            now.endBatch();                                                             // the light of the blades goes over it
        }
        blades(fx, there, gone, shown);
    }

    private Matrix4f frame(FxBrush fx, Vec3 feet) {
        float scale = MODEL_SCALE * owner.getScale();
        return new Matrix4f().translation(fx.local(feet)).rotateY((180 - yaw) * Mth.DEG_TO_RAD).scale(-scale, -scale, scale).translate(0, -MODEL_FOOT, 0);
    }

    /** All that is seen of what it holds is the edge; and, on its way, the threads the points draw. */
    private void blades(FxBrush fx, Matrix4f there, float gone, float shown) {
        boolean slim = Silhouette.isSlim(owner);
        int rgb = BladeTrail.light(owner);
        WeaponHold.Edge edge = WeaponHold.edge(owner.getMainHandItem());
        LightBrush light = new LightBrush(new Matrix4f());
        for (int side : HANDS) {
            Matrix4f blade = new Matrix4f(there).mul(pose.weapon(side, slim));
            light.line(LightBrush.Light.CUT, blade.transformPosition(new Vector3f()), blade.transformPosition(new Vector3f(0, edge.to(), 0)), 0.09f, rgb, shown, side + 2);
            if (gone > 0 && end != null) {
                Matrix4f before = frame(fx, at).mul(pose.weapon(side, slim));
                for (int i = 0; i < THREADS; i++) {
                    Vector3f along = new Vector3f(0, Mth.lerp((float) i / THREADS, edge.to(), edge.from()), 0);
                    light.line(LightBrush.Light.CUT, before.transformPosition(new Vector3f(along)), blade.transformPosition(along), 0.03f - 0.006f * i, rgb, shown * shown, i);
                }
            }
        }
        light.paint();
    }

    @Override
    public Vec3 center() {
        return at;
    }

    @Override
    public double reach() {
        return 64;
    }
}
