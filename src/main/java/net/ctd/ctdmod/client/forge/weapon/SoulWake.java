package net.ctd.ctdmod.client.forge.weapon;

import java.util.ArrayList;
import java.util.List;

import org.joml.Matrix4f;
import org.joml.Vector3f;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;

import net.ctd.ctdmod.client.fx.FxBrush;
import net.ctd.ctdmod.client.fx.WorldEffect;
import net.ctd.ctdmod.client.fx.WorldEffects;
import net.ctd.ctdmod.client.skill.SoulPaint;
import net.ctd.ctdmod.client.skill.SoulPaint.Shape;
import net.ctd.ctdmod.skill.effect.LooseSoul;
import net.minecraft.core.BlockPos;
import net.minecraft.util.Mth;
import net.minecraft.world.level.ClipContext;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.HitResult;
import net.minecraft.world.phys.Vec3;
import net.minecraft.world.phys.shapes.CollisionContext;

/** A soul: a gaunt pale head, half turned to the viewer, and the thin shreds it draws behind. A white cut where it touches, a ring where it crosses a wall. */
public final class SoulWake implements WorldEffect {
    private static final int WHITE = 0xFFFFFF;
    /** Half its head, in blocks. */
    private static final float HEAD = 0.19f;
    /** Ticks and blocks of its way that are seen. */
    private static final int LENGTH = 9;
    private static final double LONGEST = 2.8;
    private static final int SHREDS = 9;
    /** Farther than this from the viewer it has fewer of them. */
    private static final float FAR = 24;
    private static final int FAR_SHREDS = 4;
    /** Ticks to be whole, a cut is seen, and a ring. */
    private static final float COMES = 4;
    private static final float CUT = 6;
    private static final float RING = 12;
    private static final float CUT_LONG = 0.55f;
    private static final float RING_WIDE = 0.4f;
    /** Nearer than the first to the eyes it is not seen, not to hide what is behind; it is whole from the second on. */
    private static final float UNSEEN = 1.5f;
    private static final float WHOLE = 4;
    private static final int NEVER = -100;

    /** Where it went through a wall. */
    private record Crossing(Vec3 at, Vec3 out, int when) {
    }

    private final LooseSoul soul;
    private final List<Vec3> way = new ArrayList<>();
    private final List<Crossing> crossings = new ArrayList<>();
    private int age;
    private int struck = NEVER;
    private Vec3 struckAt = Vec3.ZERO;

    private SoulWake(LooseSoul soul) {
        this.soul = soul;
    }

    public static void follow(LooseSoul soul) {
        WorldEffects.add(new SoulWake(soul));
    }

    @Override
    public void tick() {
        age++;
        if (!soul.isRemoved()) {
            way.add(soul.position());
            // one that is spent fades wherever it goes
            if (way.size() > 1 && soul.state() != LooseSoul.State.SPENT) {
                cross(way.get(way.size() - 2), way.getLast());
            }
        }
        if (way.size() > LENGTH || soul.isRemoved() && !way.isEmpty()) {
            way.removeFirst();
        }
        crossings.removeIf(crossing -> age - crossing.when > RING);
        if (struck == NEVER && soul.state() == LooseSoul.State.SPENT) {
            struck = age;
            struckAt = soul.position();
        }
    }

    private void cross(Vec3 from, Vec3 to) {
        boolean enters = isWall(to);
        if (isWall(from) != enters) {
            BlockHitResult hit = soul.level().clip(new ClipContext(enters ? from : to, enters ? to : from, ClipContext.Block.COLLIDER, ClipContext.Fluid.NONE, CollisionContext.empty()));
            if (hit.getType() != HitResult.Type.MISS) {
                crossings.add(new Crossing(hit.getLocation(), Vec3.atLowerCornerOf(hit.getDirection().getNormal()), age));
            }
        }
    }

    private boolean isWall(Vec3 at) {
        BlockPos pos = BlockPos.containing(at);
        return !soul.level().getBlockState(pos).getCollisionShape(soul.level(), pos).isEmpty();
    }

    @Override
    public boolean isOver() {
        return soul.isRemoved() && way.isEmpty() && crossings.isEmpty() && age - struck > CUT;
    }

    @Override
    public void render(FxBrush fx, float partialTick) {
        LightBrush light = new LightBrush(new Matrix4f());
        Vec3 now = soul.isRemoved() ? null : soul.getPosition(partialTick);
        float left = Math.min(1, (soul.tickCount + partialTick) / COMES);
        if (struck != NEVER) {
            left *= Mth.clamp(1 - (age + partialTick - struck) / LooseSoul.FADING, 0, 1);
        }
        if (soul.isRemoved()) {
            left *= (float) way.size() / LENGTH;
        }
        List<Vec3> line = WakeLine.through(way, now);
        if (!line.isEmpty()) {
            Vector3f[] points = last(fx, line);
            shreds(light, points, left);
        }
        for (Crossing crossing : crossings) {
            float gone = Math.min(1, (age + partialTick - crossing.when) / RING);
            Vector3f out = crossing.out.toVector3f();
            Vector3f u = new Vector3f(out.y, out.z, out.x).mul(RING_WIDE * (0.6f + 0.6f * gone));
            PalmWave.ring(light, fx.local(crossing.at).fma(0.02f, out), u, new Vector3f(out).cross(u), 0.03f, SoulPaint.BONE, 1 - gone);
        }
        float since = age + partialTick - struck;
        if (since < CUT) {
            cut(light, fx.local(struckAt), since / CUT);
        }
        light.paint();
        if (now != null) {
            head(fx, now, line, left);
        }
    }

    /** The end of its way, no longer than what is seen. */
    private static Vector3f[] last(FxBrush fx, List<Vec3> line) {
        int from = line.size() - 1;
        double far = 0;
        while (from > 0 && far < LONGEST) {
            far += line.get(from).distanceTo(line.get(from - 1));
            from--;
        }
        return line.subList(from, line.size()).stream().map(fx::local).toArray(Vector3f[]::new);
    }

    /** Thin ones around the way, that come together behind the head. */
    private void shreds(LightBrush light, Vector3f[] points, float left) {
        int last = points.length - 1;
        Vector3f ahead = new Vector3f(points[last]).sub(points[Math.max(0, last - 2)]);
        if (last < 2 || ahead.lengthSquared() < 1e-6f) {
            return;
        }
        ahead.normalize();
        Vector3f aside = new Vector3f(ahead).cross(0, 1, 0);
        if (aside.lengthSquared() < 1e-3f) {
            aside.set(1, 0, 0);
        }
        aside.normalize();
        Vector3f above = new Vector3f(aside).cross(ahead);
        int shreds = points[last].length() > FAR ? FAR_SHREDS : SHREDS;
        for (int i = 0; i < shreds; i++) {
            float angle = Mth.TWO_PI * i / shreds + soul.getId();
            float own = 0.5f + 0.5f * Mth.sin(i * 2.4f + soul.getId());
            int from = Math.min(last - 2, Math.round(last * (0.6f - 0.6f * own)));
            Vector3f out = new Vector3f(aside).mul(Mth.cos(angle)).fma(Mth.sin(angle), above);
            Vector3f[] shred = new Vector3f[last - from + 1];
            for (int k = 0; k < shred.length; k++) {
                float along = (float) k / (shred.length - 1);
                float off = HEAD * (0.72f * (float) Math.pow(along, 0.6) + 0.45f * Mth.sin((4 + 5 * own) * along + i - age * 0.25f) * (1 - along));
                shred[k] = new Vector3f(points[from + k]).fma(-0.35f * HEAD, ahead).fma(off, out);
            }
            light.ribbon(LightBrush.Light.CUT, shred, along -> HEAD * 0.75f * (0.35f + 0.65f * along), SoulPaint.SOUL, along -> 0.30f * left * along * away(shred[Math.round(along * (shred.length - 1))]), true, 0);
            if (i % 2 == 1) {
                light.ribbon(LightBrush.Light.CUT, shred, along -> 0.022f, SoulPaint.BONE, along -> 0.75f * left * along * away(shred[Math.round(along * (shred.length - 1))]), true, 0);
            }
        }
    }

    /** @param at from the eyes */
    private static float away(Vector3f at) {
        return Mth.clamp((at.length() - UNSEEN) / (WHOLE - UNSEEN), 0, 1);
    }

    /** A skull wide above, its jaw hanging, and hollows on the side it goes to. */
    private void head(FxBrush fx, Vec3 now, List<Vec3> line, float left) {
        Vector3f at = fx.local(now);
        float alpha = left * away(at);
        Vector3f toEye = new Vector3f(at).negate().normalize();
        Vector3f way = line.size() < 3 ? new Vector3f(toEye) : line.getLast().subtract(line.get(line.size() - 3)).toVector3f();
        way = way.lengthSquared() < 1e-6f ? new Vector3f(toEye) : way.normalize();
        Vector3f looks = new Vector3f(way).mul(0.8f).fma(0.85f, toEye);
        looks = looks.lengthSquared() < 0.05f ? new Vector3f(toEye) : looks.normalize();
        Vector3f right = side(toEye);
        Vector3f up = new Vector3f(toEye).cross(right);
        PoseStack.Pose pose = fx.pose().last();
        VertexConsumer out = fx.buffers().getBuffer(SoulPaint.PALE);
        SoulPaint.lay(pose, out, Shape.HALO, at, new Vector3f(right).mul(2.1f * HEAD), new Vector3f(up).mul(2.3f * HEAD), SoulPaint.SOUL, 0.85f * alpha);
        Vector3f ownRight = side(looks);
        Vector3f ownUp = new Vector3f(looks).cross(ownRight);
        Vector3f jaw = new Vector3f(at).fma(-0.55f * HEAD, ownUp).fma(0.16f * HEAD, looks);
        SoulPaint.lay(pose, out, Shape.DISC, jaw, new Vector3f(right).mul(0.52f * HEAD), new Vector3f(up).mul(0.84f * HEAD), SoulPaint.BONE, 0.85f * alpha);
        SoulPaint.lay(pose, out, Shape.DISC, new Vector3f(at).fma(0.2f * HEAD, ownUp), new Vector3f(right).mul(0.86f * HEAD), new Vector3f(up).mul(0.84f * HEAD), SoulPaint.BONE, 0.9f * alpha);
        for (int side = -1; side <= 1; side += 2) {
            Vector3f eye = new Vector3f(at).fma(0.8f * HEAD, looks).fma(side * 0.36f * HEAD, ownRight).fma(0.18f * HEAD, ownUp);
            Vector3f slant = new Vector3f(ownRight).mul(side).fma(-0.28f, ownUp).normalize();
            hollow(pose, out, eye, slant, new Vector3f(looks).cross(slant), 0.28f, 0.21f, alpha);
        }
        hollow(pose, out, new Vector3f(at).fma(0.75f * HEAD, looks).fma(-0.72f * HEAD, ownUp), ownRight, ownUp, 0.2f, 0.4f, alpha);
    }

    private static void hollow(PoseStack.Pose pose, VertexConsumer out, Vector3f at, Vector3f u, Vector3f v, float wide, float high, float alpha) {
        SoulPaint.lay(pose, out, Shape.DISC, at, new Vector3f(u).mul(wide * HEAD), new Vector3f(v).mul(high * HEAD), SoulPaint.HOLE, 0.95f * alpha);
    }

    /** To the right of who looks at something that faces this way. */
    private static Vector3f side(Vector3f facing) {
        Vector3f side = new Vector3f(0, 1, 0).cross(facing);
        return side.lengthSquared() < 1e-4f ? side.set(1, 0, 0) : side.normalize();
    }

    /** One thin line across the body, that opens at once. */
    private void cut(LightBrush light, Vector3f at, float gone) {
        Vector3f across = side(new Vector3f(at).negate().normalize()).mul(0.6f).add(0, soul.getId() % 2 == 0 ? 0.8f : -0.8f, 0).normalize(CUT_LONG * (0.7f + 0.3f * gone));
        light.line(LightBrush.Light.CUT, new Vector3f(at).sub(across), new Vector3f(at).add(across), 0.11f * (1 - gone), SoulPaint.BONE, 0.7f * (1 - gone), 0);
        light.line(LightBrush.Light.CUT, new Vector3f(at).sub(across), new Vector3f(at).add(across), 0.045f * (1 - gone), WHITE, 1 - gone * gone, 0);
    }

    @Override
    public Vec3 center() {
        return soul.position();
    }

    @Override
    public double reach() {
        return 64;
    }
}
