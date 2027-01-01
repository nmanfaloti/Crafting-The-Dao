package net.ctd.ctdmod.client.skill;

import java.util.ArrayDeque;
import java.util.Deque;
import java.util.HashMap;
import java.util.Map;

import org.jetbrains.annotations.Nullable;
import org.joml.Matrix4f;
import org.joml.Vector3f;

import com.mojang.blaze3d.vertex.PoseStack;

import net.ctd.ctdmod.client.combat.anim.CombatAnimator;
import net.ctd.ctdmod.client.fx.FxBrush;
import net.ctd.ctdmod.client.fx.WorldEffect;
import net.ctd.ctdmod.client.fx.WorldEffects;
import net.ctd.ctdmod.combat.CombatCue;
import net.ctd.ctdmod.combat.Signal;
import net.ctd.ctdmod.network.StarDrainPayload;
import net.ctd.ctdmod.network.StarDrainPayload.State;
import net.ctd.ctdmod.skill.SkillGesture;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.ClipContext;
import net.minecraft.world.phys.HitResult;
import net.minecraft.world.phys.Vec3;

/** Ribbons of darkness, with small stars in them, that flow from a body to an open hand. The arm blackens as it drinks, up to the elbow. */
public final class StarDrainLight implements WorldEffect {
    private static final int BLACK = 0x05050B;
    private static final int COLD = 0x4D61C7;
    private static final int PALE = 0xDDE9FF;
    private static final int RIBBONS = 5;
    private static final int KNOTS = 18;
    private static final int STARS = 3;
    private static final float OPENS = 4;
    private static final float CLOSES = 9;
    private static final float BURSTS = 16;
    private static final int THREADS = 9;
    /** The arm around the fist, in blocks: half its width, that of a slim one, and its two ends. */
    private static final float ARM = 2.3f / 16;
    private static final float SLIM_ARM = 1.8f / 16;
    private static final float TIPS = 2.1f / 16;
    private static final float ELBOW = -4.6f / 16;
    /** The cold edge of the blackness, in blocks. */
    private static final float RIM = 0.004f;
    /** Ticks the marks of the heels stay, and how many there are at most. */
    private static final int FURROW = 50;
    private static final int FURROWS = 40;
    /** Farther than this, in blocks, only the ribbons are drawn. */
    private static final double FINE = 24;

    private static final Map<Integer, StarDrainLight> HANDS = new HashMap<>();

    /** Where the heels were, and when. */
    private record Heel(Vec3 at, Vec3 way, int when) {
    }

    private final Player caster;
    private final LivingEntity target;
    private final Deque<Heel> furrows = new ArrayDeque<>();
    private int age;
    private State state = State.HELD;
    /** The age at which it ended. */
    private int end;
    /** As a share of what the caster can stand: the arm is black at 1. */
    private float drunk;
    /** How black the arm is, 0 to 1. */
    private float black;
    private float blackBefore;
    /** Where the wall is that cut it. */
    private Vec3 wall;

    private StarDrainLight(Player caster, LivingEntity target) {
        this.caster = caster;
        this.target = target;
    }

    public static void show(StarDrainPayload told) {
        Minecraft minecraft = Minecraft.getInstance();
        HANDS.values().removeIf(StarDrainLight::isOver);
        if (minecraft.level == null) {
            return;
        }
        StarDrainLight light = HANDS.get(told.caster());
        if (told.state() == State.HELD) {
            if (light == null || light.state != State.HELD || light.target.getId() != told.target()) {
                if (!(minecraft.level.getEntity(told.caster()) instanceof Player caster) || !(minecraft.level.getEntity(told.target()) instanceof LivingEntity target)) {
                    return;
                }
                light = new StarDrainLight(caster, target);
                HANDS.put(told.caster(), light);
                WorldEffects.add(light);
                WorldEffects.sound(caster.getEyePosition(), SoundEvents.SOUL_ESCAPE.value(), 1.2f, 0.6f);
                if (target instanceof Player && target != minecraft.player) {
                    CombatAnimator.play(target, new CombatCue(SkillGesture.STYLE, "star_dragged", CombatCue.STANCE, true, Signal.NONE));
                }
            }
            light.drunk = told.drunk();
        } else if (light != null && light.state == State.HELD) {
            light.drunk = told.drunk();
            light.finish(told.state());
        }
    }

    private void finish(State how) {
        state = how;
        end = age;
        if (target instanceof Player && target != Minecraft.getInstance().player) {
            CombatAnimator.play(target, CombatCue.release(SkillGesture.STYLE));
        }
        if (how == State.EXCESS) {
            CombatAnimator.play(caster, CombatCue.once(SkillGesture.STYLE, "star_excess"));
            WorldEffects.sound(caster.getEyePosition(), SoundEvents.SCULK_SHRIEKER_BREAK, 1, 0.6f);
            WorldEffects.sound(caster.getEyePosition(), SoundEvents.SOUL_ESCAPE.value(), 1.5f, 1.4f);
        } else if (how == State.WALL) {
            Vec3 hand = Hands.at(caster, Hands.RIGHT, 1);
            HitResult hit = caster.level().clip(new ClipContext(target.getBoundingBox().getCenter(), hand, ClipContext.Block.COLLIDER, ClipContext.Fluid.NONE, caster));
            wall = hit.getType() == HitResult.Type.MISS ? null : hit.getLocation();
        }
    }

    // ------------------------------------------------------------------ the arm

    /** Whether the hand of someone else is open. */
    public static boolean opens(Player player) {
        StarDrainLight light = HANDS.isEmpty() ? null : HANDS.get(player.getId());
        return light != null && light.caster == player && light.state == State.HELD && !light.isOver();
    }

    public static boolean blackens(Player player) {
        StarDrainLight light = HANDS.isEmpty() ? null : HANDS.get(player.getId());
        return light != null && light.caster == player && !light.isOver() && (light.black > 0 || light.state == State.HELD);
    }

    /** The hand of someone, as long as it shows. */
    @Nullable
    static StarDrainLight of(Player player) {
        return blackens(player) ? HANDS.get(player.getId()) : null;
    }

    State state() {
        return state;
    }

    /** Ticks since the hand closed. */
    float closedFor(float partialTick) {
        return state == State.HELD ? 0 : age + partialTick - end;
    }

    /** The colour of the fingers, that blacken first. */
    public static int tint(Player player, float partialTick) {
        StarDrainLight light = blackens(player) ? HANDS.get(player.getId()) : null;
        float left = light == null ? 1 : 1 - Math.min(1, 6 * light.blackness(partialTick));
        int part = Math.round(Mth.lerp(left, 14, 255));
        return 0xFF << 24 | part << 16 | part << 8 | Math.min(255, part + 6);
    }

    float blackness(float partialTick) {
        return Mth.lerp(partialTick, blackBefore, black);
    }

    /** @param stack at the middle of the right fist, the arm along y */
    public static void drawArm(Player player, boolean slim, PoseStack stack, MultiBufferSource buffers, float partialTick) {
        if (!blackens(player)) {
            return;
        }
        StarDrainLight light = HANDS.get(player.getId());
        StarInk ink = new StarInk(new Matrix4f(stack.last().pose()), buffers);
        float black = light.blackness(partialTick);
        float wide = slim ? SLIM_ARM : ARM;
        if (black > 0.01f) {
            float down = Mth.lerp(black, TIPS, ELBOW);
            ink.box(new Vector3f(-wide, down, -ARM), new Vector3f(wide, TIPS, ARM), 0, BLACK, 0.96f);
            ink.box(new Vector3f(-wide - RIM, down, -ARM - RIM), new Vector3f(wide + RIM, down + 2 * RIM, ARM + RIM), 0, COLD, 1);
        }
        if (light.state == State.HELD) {
            light.coils(ink, light.age + partialTick);
        }
    }

    private void coils(StarInk ink, float now) {
        for (int i = 0; i < 2; i++) {
            Vector3f[] coil = new Vector3f[KNOTS + 1];
            for (int k = 0; k <= KNOTS; k++) {
                float along = (float) k / KNOTS;
                float angle = Mth.PI * i + 9 * along - 0.35f * now;
                float wide = ARM * (1.55f - 0.2f * along);
                coil[k] = new Vector3f(wide * Mth.cos(angle), Mth.lerp(along, TIPS, ELBOW), wide * Mth.sin(angle));
            }
            ink.ribbon(coil, k -> 0.018f * (1 - 0.7f * k), 0.006f, 1, BLACK, COLD, k -> 1);
            Vector3f at = coil[(int) (Mth.frac(now * 0.06f + 0.5f * i) * KNOTS)];
            ink.star(at, ink.facing(at), 4, 0.05f, 0, 0, 4, PALE, 1);
        }
    }

    // ------------------------------------------------------------------ the ribbons

    @Override
    public void tick() {
        age++;
        blackBefore = black;
        float wanted = state == State.HELD || state == State.EXCESS && age - end < 4 ? Math.min(1, drunk) : 0;
        black = Mth.approach(black, wanted, state == State.HELD ? 0.06f : 0.09f);
        if (state == State.HELD) {
            if (age % 12 == 1) {
                WorldEffects.sound(caster.getEyePosition(), SoundEvents.SOUL_ESCAPE.value(), 0.5f, 1.1f);
            }
            Vec3 way = target.position().subtract(target.xo, target.yo, target.zo).multiply(1, 0, 1);
            if (target.onGround() && way.lengthSqr() > 0.0025 && target.position().subtract(caster.position()).dot(way) < 0) {
                furrows.add(new Heel(target.position().add(0, 0.02, 0), way, age));
                if (furrows.size() > FURROWS) {
                    furrows.removeFirst();
                }
            }
        }
        furrows.removeIf(heel -> age - heel.when > FURROW);
    }

    @Override
    public boolean isOver() {
        boolean gone = caster.isRemoved() || caster.level() != Minecraft.getInstance().level;
        return gone || state == State.HELD && (age > 200 || target.isRemoved()) || state != State.HELD && age - end > BURSTS && furrows.isEmpty() && black == 0;
    }

    @Override
    public void render(FxBrush fx, float partialTick) {
        StarInk ink = new StarInk(new Matrix4f(fx.pose().last().pose()), fx.buffers());
        boolean fine = fx.camera().closerThan(caster.position(), FINE);
        if (fine) {
            furrows(fx, ink, partialTick);
        }
        Vector3f hand = fx.local(Hands.at(caster, Hands.RIGHT, partialTick));
        float gone = state == State.HELD ? 0 : age + partialTick - end;
        if (state == State.EXCESS) {
            overflow(ink, hand, gone);
        } else if (gone < CLOSES) {
            float opened = Math.min(1, (age + partialTick) / OPENS);
            ribbons(fx, ink, hand, opened, gone / CLOSES, fine, partialTick);
        }
    }

    /** From the body to the hand; let go in time they turn pale and go home, cut they fall away. */
    private void ribbons(FxBrush fx, StarInk ink, Vector3f hand, float opened, float gone, boolean fine, float partialTick) {
        float now = age + partialTick;
        Vec3 middle = target.getPosition(partialTick).add(0, target.getBbHeight() * 0.62, 0);
        boolean cut = state == State.WALL && wall != null;
        Vector3f from = fx.local(cut ? wall : middle);
        Vector3f way = new Vector3f(hand).sub(from);
        float far = way.length();
        if (far < 0.05f) {
            return;
        }
        way.div(far);
        Vector3f aside = new Vector3f(way).cross(0, 1, 0).normalize();
        Vector3f up = new Vector3f(aside).cross(way);
        int rgb = state == State.LET_GO ? mix(BLACK, PALE, gone) : BLACK;
        float whole = 1 - gone * gone;
        float wide = Math.min(0.32f, 0.08f + 0.05f * far);
        boolean own = CombatAnimator.isOnlyHands(caster);
        for (int i = 0; i < RIBBONS; i++) {
            Vector3f[] line = new Vector3f[KNOTS + 1];
            float place = Mth.TWO_PI * i / RIBBONS;
            for (int k = 0; k <= KNOTS; k++) {
                // they come out of the body, and go in the hand
                float along = Mth.lerp(k / (float) KNOTS, state == State.LET_GO ? gone : 1 - opened, 1);
                float swell = Mth.sin(Mth.PI * Math.min(1, 0.12f + 0.88f * along)) * wide + (1 - along) * target.getBbWidth() * 0.3f;
                float angle = place + 2.4f * along - 0.12f * now;
                float wave = 0.05f * Mth.sin(7 * along - 0.5f * now + 2 * i);
                line[k] = new Vector3f(from).fma(far * along, way).fma(swell * Mth.cos(angle) + wave, aside).fma(swell * 0.8f * Mth.sin(angle), up)
                        .add(0, cut || state == State.BROKEN ? -0.5f * gone * gone * Mth.sin(Mth.PI * along) : 0, 0);
            }
            float thick = 0.032f - 0.003f * i;
            // before the eyes of who drinks, they stay thin: whom they aim at is behind
            StarInk.Along half = k -> thick * (own ? 1 - 0.8f * k : 0.45f + 0.55f * Mth.sin(Mth.PI * k));
            ink.ribbon(line, half, own ? 0.004f : 0.009f, 0, rgb, COLD, k -> whole);
            for (int star = 0; fine && star < STARS && state == State.HELD; star++) {
                float at = Mth.frac(now * 0.045f + (float) star / STARS + 0.21f * i);
                Vector3f there = line[Math.round(at * KNOTS)];
                ink.star(there, ink.facing(there), 4, own ? 0.065f - 0.045f * at : 0.075f, 0, 0, 4, PALE, opened);
            }
        }
        if (cut) {
            // they spread on what stops them
            Vector3f[] plane = ink.facing(from);
            for (int i = 0; i < 10; i++) {
                float angle = Mth.TWO_PI * i / 10 + 0.3f * Mth.sin(i * 7);
                float length = (0.25f + 0.2f * Mth.frac(i * 0.38f)) * Mth.sqrt(gone);
                Vector3f to = new Vector3f(from).fma(length * Mth.cos(angle), plane[0]).fma(length * Mth.sin(angle), plane[1]);
                ink.ribbon(new Vector3f[] {from, new Vector3f(from).lerp(to, 0.5f), to}, k -> 0.03f * (1 - k), 0.008f, 2, BLACK, COLD, k -> whole);
            }
        }
    }

    /** All that was too much comes out of the arm in curls. */
    private static void overflow(StarInk ink, Vector3f hand, float gone) {
        if (gone >= BURSTS) {
            return;
        }
        float out = 1 - (1 - gone / BURSTS) * (1 - gone / BURSTS);
        float left = 1 - Mth.square(gone / BURSTS);
        for (int i = 0; i < THREADS; i++) {
            float turn = Mth.TWO_PI * i / THREADS;
            float rise = -0.4f + 1.5f * Mth.frac(i * 0.618f);
            Vector3f way = new Vector3f(Mth.cos(turn), rise, Mth.sin(turn)).normalize();
            Vector3f aside = new Vector3f(way).cross(0, 1, 0).normalize();
            Vector3f up = new Vector3f(aside).cross(way);
            Vector3f[] curl = new Vector3f[KNOTS + 1];
            float length = (0.55f + 0.5f * Mth.frac(i * 0.37f)) * out;
            for (int k = 0; k <= KNOTS; k++) {
                float along = (float) k / KNOTS;
                // the end winds on itself
                float curled = 5.5f * along * along * (i % 2 == 0 ? 1 : -1);
                float loop = 0.16f * along * out;
                curl[k] = new Vector3f(hand).fma(length * along, way).fma(loop * Mth.sin(curled), aside).fma(loop * (1 - Mth.cos(curled)), up);
            }
            ink.ribbon(curl, k -> 0.028f * (1 - 0.85f * k), 0.007f, 0, BLACK, COLD, k -> left);
        }
    }

    /** Two thin lines where the heels ploughed the ground. */
    private void furrows(FxBrush fx, StarInk ink, float partialTick) {
        for (Heel heel : furrows) {
            Vector3f way = heel.way.toVector3f().normalize();
            Vector3f length = heel.way.toVector3f().mul(0.55f);
            Vector3f aside = new Vector3f(-way.z, 0, way.x);
            float left = 1 - (age + partialTick - heel.when) / FURROW;
            for (int side = -1; side <= 1; side += 2) {
                Vector3f at = fx.local(heel.at).fma(side * 0.13f, aside);
                ink.ribbon(new Vector3f[] {new Vector3f(at).sub(length), new Vector3f(at).add(length)}, k -> 0.035f, 0, 0x1A1712, k -> 0.55f * Math.max(0, left));
            }
        }
    }

    private static int mix(int from, int to, float share) {
        int mixed = 0;
        for (int shift = 0; shift <= 16; shift += 8) {
            mixed |= Math.round(Mth.lerp(share, from >> shift & 255, to >> shift & 255)) << shift;
        }
        return mixed;
    }

    @Override
    public Vec3 center() {
        return caster.position().lerp(target.position(), 0.5).add(0, 1, 0);
    }

    @Override
    public double reach() {
        return 64;
    }
}
