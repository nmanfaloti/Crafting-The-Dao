package net.ctd.ctdmod.client.skill;

import java.util.HashMap;
import java.util.List;
import java.util.Map;

import org.jetbrains.annotations.Nullable;
import org.joml.Matrix4f;
import org.joml.Vector3f;

import net.ctd.ctdmod.client.combat.anim.CombatAnimator;
import net.ctd.ctdmod.client.combat.anim.SkillFingers;
import net.ctd.ctdmod.client.fx.FxBrush;
import net.ctd.ctdmod.client.fx.WorldEffect;
import net.ctd.ctdmod.client.fx.WorldEffects;
import net.ctd.ctdmod.network.SealPayload;
import net.ctd.ctdmod.skill.Seal;
import net.ctd.ctdmod.skill.effect.SealSpot;
import net.minecraft.client.Minecraft;
import net.minecraft.network.chat.Component;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.phys.Vec3;

/** Points of pale light on a body, that a line joins, and for whoever lights them the empty ring where the next one goes; the last one ties a thread around it, that comes off turn after turn as the seal wears out. */
public final class SealMarks implements WorldEffect {
    private static final int PALE = 0xE4F1FF;
    private static final int NIGHT = 0x22367C;
    private static final float POINT = 0.05f;
    private static final float EDGE = 0.014f;
    private static final float LINE = 0.012f;
    /** Ticks a new point rings for, those the thread takes to go around, and those of the last ones that blink. */
    private static final float RINGS = 9;
    private static final float TIES = 6;
    private static final float LAST = 30;
    private static final float TURNS = 3;
    private static final int KNOTS_A_TURN = 24;
    /** How far from the middle the thread goes, as a share of the width: past the arms. */
    private static final float AROUND = 0.88f;
    private static final float DEEP = 0.5f;
    /** How much nearer to the eyes the points are drawn, in blocks, on a body as wide as a player: neither arm nor head hides them, a wall does. */
    private static final float THROUGH = 0.7f;
    private static final float NEAREST = 0.5f;
    /** The ring to aim at: four arcs and as many short strokes, around nothing. In blocks. */
    private static final int ARCS = 4;
    private static final int ARC_KNOTS = 8;
    private static final float RING = 0.15f;
    private static final float RING_HALF = 0.006f;
    private static final float STROKE = 0.035f;
    /** Half the opening between two arcs, in radians. */
    private static final float OPENING = 0.22f;
    /** Ticks the line behind the finger stays. */
    private static final float TRACE = 5;

    private static final Map<Integer, SealMarks> MARKS = new HashMap<>();

    private final LivingEntity body;
    private List<SealSpot> points = List.of();
    /** Where the player of this game has to aim, once they have lit one. */
    @Nullable
    private SealSpot next;
    private boolean mine;
    private boolean sealed;
    /** Ticks since the last point, and all those it has. */
    private int age;
    private int whole;
    private boolean over;
    private Vec3 finger;

    private SealMarks(LivingEntity body) {
        this.body = body;
    }

    /** What the server tells of a body. */
    public static void show(SealPayload told) {
        Minecraft minecraft = Minecraft.getInstance();
        MARKS.values().removeIf(marks -> marks.isOver());
        if (minecraft.level == null || !(minecraft.level.getEntity(told.target()) instanceof LivingEntity body)) {
            return;
        }
        SealMarks marks = MARKS.get(told.target());
        if (told.points().isEmpty()) {
            if (marks != null) {
                marks.over = true;
                MARKS.remove(told.target());
            }
            Seal.lift(body);
            return;
        }
        if (marks == null) {
            marks = new SealMarks(body);
            MARKS.put(told.target(), marks);
            WorldEffects.add(marks);
        }
        marks.points = told.points();
        marks.mine |= minecraft.player != null && told.caster() == minecraft.player.getId();
        marks.next = told.next().map(place -> new SealSpot(place, 0)).orElse(null);
        marks.sealed = told.sealed();
        marks.age = 0;
        marks.whole = told.ticks();
        marks.finger = null;
        if (minecraft.level.getEntity(told.caster()) instanceof LivingEntity caster) {
            marks.finger = Hands.at(caster, Hands.RIGHT, 1).subtract(caster.getLookAngle().scale(0.5));
            if (caster instanceof Player player) {
                SkillFingers.point(player);
            }
        }
        WorldEffects.sound(marks.center(), SoundEvents.AMETHYST_BLOCK_CHIME, 1.2f, 0.8f + 0.25f * marks.points.size());
        if (told.sealed()) {
            Seal.put(body, told.ticks());
            WorldEffects.sound(marks.center(), SoundEvents.CHAIN_PLACE, 0.8f, 1.5f);
            if (body == minecraft.player) {
                minecraft.player.displayClientMessage(Component.translatable("message.ctdmod.skill.sealed"), true);
            }
        }
    }

    @Override
    public void tick() {
        age++;
    }

    /** The server ends it; it may not be told, if they are far. */
    @Override
    public boolean isOver() {
        return over || !body.isAlive() || body.isRemoved() || age > whole + 1 || body.level() != Minecraft.getInstance().level;
    }

    @Override
    public void render(FxBrush fx, float partialTick) {
        if (CombatAnimator.isOnlyHands(body) || body.isInvisible()) {
            return;
        }
        float now = age + partialTick;
        Vector3f place = fx.local(body.getPosition(partialTick));
        float far = Math.max(0.01f, new Vector3f(place).add(0, body.getBbHeight() * 0.6f, 0).length());
        float front = body.getPreciseBodyRotation(partialTick);
        if (sealed) {
            Matrix4f turned = new Matrix4f().translate(place).rotateY(-(front + points.getLast().turn()) * Mth.DEG_TO_RAD);
            thread(new StarInk(new Matrix4f(fx.pose().last().pose()).mul(turned), fx.buffers()), now);
        }
        StarInk ink = new StarInk(new Matrix4f(fx.pose().last().pose()).scale(Math.max(NEAREST, 1 - THROUGH * SealSpot.size(body) / far)).translate(place), fx.buffers());
        points(ink, front, now);
        Player player = Minecraft.getInstance().player;
        if (mine && next != null && player != null) {
            ring(ink, next.from(body, SealSpot.bearing(body.getPosition(partialTick), player.getPosition(partialTick))), now);
        }
        if (finger != null && now < TRACE) {
            StarInk trace = new StarInk(new Matrix4f(fx.pose().last().pose()), fx.buffers());
            Vector3f to = points.getLast().from(body, front).add(place);
            Vector3f from = fx.local(finger).lerp(to, now / TRACE);
            trace.ribbon(new Vector3f[] {from, new Vector3f(from).lerp(to, 0.5f), to}, k -> 0.014f * k, 0, PALE, k -> 0.9f * (1 - now / TRACE));
        }
    }

    /** The last ones blink. */
    private float shown(float now) {
        float left = whole - now;
        return !sealed && left < LAST ? 0.55f + 0.45f * Mth.cos(left * 0.7f) : 1;
    }

    /** Never like a point that is lit, and it hides nothing. */
    private void ring(StarInk ink, Vector3f at, float now) {
        float shown = shown(now) * Math.min(1, now / 3);
        float size = SealSpot.size(body);
        Vector3f[] plane = ink.facing(at);
        for (int i = 0; i < ARCS; i++) {
            float start = Mth.HALF_PI * i;
            Vector3f[] arc = new Vector3f[ARC_KNOTS + 1];
            for (int k = 0; k <= ARC_KNOTS; k++) {
                arc[k] = around(at, plane, Mth.lerp((float) k / ARC_KNOTS, start + OPENING, start + Mth.HALF_PI - OPENING), RING * size);
            }
            ink.ribbon(arc, k -> RING_HALF * size, 0.6f * EDGE, 0, PALE, NIGHT, k -> shown);
            Vector3f[] stroke = {around(at, plane, start, RING * size), around(at, plane, start, (RING + STROKE) * size)};
            ink.ribbon(stroke, k -> RING_HALF * size, 0.6f * EDGE, 0, PALE, NIGHT, k -> shown);
        }
    }

    private static Vector3f around(Vector3f at, Vector3f[] plane, float angle, float radius) {
        return new Vector3f(at).fma(radius * Mth.cos(angle), plane[0]).fma(radius * Mth.sin(angle), plane[1]);
    }

    private void points(StarInk ink, float front, float now) {
        float shown = shown(now);
        float size = SealSpot.size(body);
        int count = points.size();
        for (int i = 1; i < count; i++) {
            float drawn = i == count - 1 ? Math.min(1, now / 3) : 1;
            Vector3f from = points.get(i - 1).from(body, front);
            Vector3f to = new Vector3f(from).lerp(points.get(i).from(body, front), drawn);
            ink.ribbon(new Vector3f[] {from, new Vector3f(from).lerp(to, 0.5f), to}, k -> LINE * size, 0.6f * EDGE, 0, PALE, NIGHT, k -> shown);
        }
        for (int i = 0; i < count; i++) {
            Vector3f at = points.get(i).from(body, front);
            Vector3f[] plane = ink.facing(at);
            float pop = i == count - 1 ? 1 + 0.6f * Math.max(0, 1 - now / 4) : 1;
            ink.disc(at, plane, (POINT + EDGE) * size * pop, 2, NIGHT, shown);
            ink.disc(at, plane, POINT * size * pop, 3, PALE, shown);
            if (i == count - 1 && now < RINGS) {
                float gone = now / RINGS;
                ink.ring(at, plane, size * (0.09f + 0.2f * Mth.sqrt(gone)), 0.013f * size, 2, PALE, 1 - gone * gone);
            }
        }
    }

    /** From the height of the first point, around the body, to the last one, where it is tied. Its front is the side of that one. */
    private void thread(StarInk ink, float now) {
        float turns = TURNS * Math.min(Math.min(1, now / TIES), 1 - now / whole);
        int knots = Math.max(2, Mth.ceil(turns * KNOTS_A_TURN));
        Vector3f first = new SealSpot(points.getFirst().place(), 0).from(body, 0);
        Vector3f last = new SealSpot(points.getLast().place(), 0).from(body, 0);
        float wide = AROUND * body.getBbWidth();
        Vector3f[] line = new Vector3f[knots + 1];
        for (int i = 0; i <= knots; i++) {
            // the end that comes off is the one of the first point
            float turned = turns * i / knots;
            float angle = Mth.TWO_PI * turned + 0.15f;
            line[i] = new Vector3f(-wide * Mth.sin(angle), Mth.lerp(turned / TURNS, last.y, first.y) + 0.015f * Mth.sin(3 * angle), DEEP * body.getBbWidth() * Mth.cos(angle));
        }
        if (turns > 0.05f) {
            ink.ribbon(line, k -> 0.014f, 0.009f, 0, PALE, NIGHT, k -> 1);
        }
        knot(ink, new Vector3f(last.x, last.y, DEEP * body.getBbWidth() + 0.03f), now);
    }

    /** A small woven square, and two ends that hang. */
    private static void knot(StarInk ink, Vector3f at, float now) {
        float size = 0.075f * Math.min(1, now / TIES);
        for (int i = -1; i <= 1; i += 2) {
            for (int way = 0; way < 2; way++) {
                float x = way == 0 ? 1 : i * 0.4f;
                float y = way == 0 ? i * 0.4f : 1;
                Vector3f a = turn(at, -(way == 0 ? 1 : -x) * size, (way == 0 ? y : -1) * size);
                Vector3f b = turn(at, x * size, y * size);
                ink.ribbon(new Vector3f[] {a, b}, k -> 0.01f, 0.007f, 4 + 2 * way, PALE, NIGHT, k -> 1);
            }
            Vector3f[] end = new Vector3f[5];
            for (int j = 0; j < end.length; j++) {
                end[j] = new Vector3f(at).add(i * (0.03f + 0.022f * j) + 0.008f * Mth.sin(now * 0.3f + j), -size - 0.05f * j, 0.01f);
            }
            ink.ribbon(end, k -> 0.011f * (1.1f - k), 0.006f, 4, PALE, NIGHT, k -> 1);
        }
    }

    /** By an eighth of a turn, on the chest. */
    private static Vector3f turn(Vector3f at, float x, float y) {
        return new Vector3f(at).add((x - y) * Mth.SQRT_OF_TWO / 2, (x + y) * Mth.SQRT_OF_TWO / 2, 0);
    }

    @Override
    public Vec3 center() {
        return body.position().add(0, body.getBbHeight() * 0.6, 0);
    }

    @Override
    public double reach() {
        return 48;
    }
}
