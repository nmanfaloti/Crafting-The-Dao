package net.ctd.ctdmod.client.flame;

import java.util.ArrayList;
import java.util.EnumMap;
import java.util.List;
import java.util.Map;

import org.joml.Vector3f;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.math.Axis;

import net.ctd.ctdmod.alchemy.AlchemyFlame;
import net.ctd.ctdmod.alchemy.flame.FlameForm;
import net.ctd.ctdmod.client.vfx.Aura.Effect;
import net.ctd.ctdmod.client.vfx.Aura;
import net.ctd.ctdmod.client.vfx.BlackHoleLens;
import net.ctd.ctdmod.client.vfx.Blast;
import net.ctd.ctdmod.client.vfx.DragonBody;
import net.ctd.ctdmod.client.vfx.Spirit.Matter;
import net.ctd.ctdmod.client.vfx.Spirit.Shape;
import net.ctd.ctdmod.client.vfx.Spirit;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.core.BlockPos;
import net.minecraft.util.Mth;
import net.minecraft.world.phys.AABB;

/**
 * What the greatest flames do around their brazier: the ground answers a Heavenly one, and a Divine one shows itself all
 * round the cauldron, opening when it is lit. Nothing of it enters the pot.
 */
public final class FlameManifestation {
    /** Ticks it takes to open. */
    private static final float OPENING = 45;
    private static final int PIECES = 4;
    /** Distance from the eye beyond which lighter shapes are enough, in blocks. */
    private static final float FAR = 14;
    /** How far it goes beyond what stands on the brazier, and its height, in blocks. */
    private static final double WIDE = 2.6;
    private static final double HIGH = 3.6;

    /**
     * @param inside radius that must stay free, in blocks
     * @param open   0 to 1
     * @param time   in ticks
     * @param far    whether lighter shapes are enough
     */
    private record Stage(PoseStack pose, MultiBufferSource buffers, AlchemyFlame flame, float inside, float open, float time, int seed, boolean far) {
        int accent() {
            return FlamePainter.accent(flame);
        }

        void at(float angle, float far, float y, Effect effect, float size, int rgb, float strength, int salt) {
            Aura.draw(effect, pose, buffers, Mth.cos(angle) * far, y, Mth.sin(angle) * far, size, 0, rgb, strength * open, seed + salt);
        }
    }

    @FunctionalInterface
    private interface Drawing {
        void draw(Stage stage);
    }

    private static final Map<FlameForm, Drawing> DRAWINGS = new EnumMap<>(Map.of(
            FlameForm.FROST, FlameManifestation::frost,
            FlameForm.STORM, FlameManifestation::storm,
            FlameForm.STARRY, FlameManifestation::stars,
            FlameForm.LIFE, FlameManifestation::life,
            FlameForm.PURITY, FlameManifestation::purity,
            FlameForm.VOID, FlameManifestation::emptiness));

    private FlameManifestation() {
    }

    /**
     * @param pose   in the middle of the brazier, on the ground
     * @param inside radius of what stands on it, in blocks
     * @param age    ticks since it was lit
     */
    public static void render(PoseStack pose, MultiBufferSource buffers, AlchemyFlame flame, float inside, float power, float age, float time, int seed) {
        Drawing drawing = flame.carried().map(AlchemyFlame.Carried::form).map(DRAWINGS::get).orElse(null);
        if (drawing != null) {
            float t = Mth.clamp(age / OPENING, 0, 1);
            float open = (1 - (1 - t) * (1 - t) * (1 - t)) * Mth.lerp(power, 0.6f, 1);
            Stage stage = new Stage(pose, buffers, flame, inside, open, time, seed, pose.last().pose().getTranslation(new Vector3f()).length() > FAR);
            Blast.flat(Effect.GLOW, pose, buffers, 0.03f, (inside + 1.9f) * open, flame.color(), 0.55f * open, seed);
            drawing.draw(stage);
        }
    }

    /** The room it takes, to know whether it is in view. {@code inside}: see {@link #render}. */
    public static AABB bounds(AlchemyFlame flame, BlockPos hearth, float inside) {
        boolean shown = flame.carried().map(AlchemyFlame.Carried::form).filter(DRAWINGS::containsKey).isPresent();
        return shown ? new AABB(hearth).inflate(inside + WIDE - 0.5, 0, inside + WIDE - 0.5).expandTowards(0, HIGH - 1, 0) : new AABB(hearth).inflate(0.5);
    }

    private static void frost(Stage stage) {
        float reach = (stage.inside + 1.3f) * stage.open;
        for (int piece = 0; piece < PIECES; piece++) {
            float from = 2f * piece / PIECES - 1;
            Aura.sheet(Effect.RIME, stage.pose, stage.buffers, 10, 4, (u, v, out) -> {
                float angle = Mth.PI * (from + (u + 1) / PIECES);
                float far = reach * (v * 0.5f + 0.5f);
                out.set(Mth.cos(angle) * far, 0.025f, Mth.sin(angle) * far);
                return 0.85f;
            }, from, 2f / PIECES, stage.accent(), stage.seed);
        }
        int count = Math.round(6 + stage.inside * 3);
        for (int i = 0; i < count; i++) {
            float angle = Mth.TWO_PI * i / count + 0.3f * Mth.sin(i * 5);
            float size = (0.45f + 0.35f * Mth.abs(Mth.sin(i * 2.7f))) * stage.open;
            stage.pose.pushPose();
            stage.pose.mulPose(Axis.YP.rotation(-angle));
            stage.pose.translate(stage.inside + 0.45, 0, 0);
            stage.pose.mulPose(Axis.ZP.rotation(-0.25f));
            stage.pose.mulPose(Axis.YP.rotation(i * 1.7f));
            stage.pose.scale(size, size, size);
            Spirit.render(Shape.CRYSTALS, stage.far, Matter.ICE, stage.pose, stage.buffers, stage.flame.color(), 1);
            stage.pose.popPose();
            stage.at(angle + 0.2f, stage.inside + 0.5f, 0.35f, Effect.MIST, 0.7f, stage.accent(), 0.4f, i);
        }
    }

    private static void storm(Stage stage) {
        float wide = stage.inside + 0.75f;
        float scale = wide * Mth.TWO_PI * 0.62f / Spirit.DRAGON_LENGTH;
        DragonBody.render(stage.pose, stage.buffers, behind -> {                                  // it circles, its head on the watch
            float angle = stage.time * 0.045f - behind / wide;
            return new Vector3f(Mth.cos(angle) * wide, 0.75f + 0.30f * Mth.sin(angle * 2 + stage.time * 0.03f), Mth.sin(angle) * wide);
        }, null, scale, true, stage.flame.color(), stage.open, stage.seed);
        for (int i = 0; i < 6; i++) {
            float angle = Mth.TWO_PI * i / 6 + 0.02f * stage.time;
            stage.at(angle, stage.inside + 0.5f, 0.5f, Effect.THREADS, 0.75f, stage.accent(), 0.6f, i);
        }
    }

    private static void stars(Stage stage) {
        Blast.flat(Effect.NIGHT, stage.pose, stage.buffers, 0.04f, (stage.inside + 2.1f) * stage.open, stage.accent(), stage.open, stage.seed);
        for (int i = 0; i < 7; i++) {
            float angle = Mth.TWO_PI * i / 7 + 0.012f * stage.time;
            stage.at(angle, stage.inside + 0.55f, 0.55f + 0.2f * Mth.sin(stage.time * 0.05f + i), Effect.SPARKS, 0.8f, stage.accent(), 0.9f, i);
            stage.at(angle, stage.inside + 0.45f, 0.42f, Effect.STARRY, 0.42f, stage.accent(), 0.95f, i * 2);
        }
    }

    private static void life(Stage stage) {
        int vines = 9;
        float high = 1.2f + stage.inside * 0.75f;
        for (int i = 0; i < vines; i++) {                                                         // young trees that lean over the pot without touching it
            float start = Mth.TWO_PI * i / vines;
            float grown = stage.open * (0.75f + 0.25f * Mth.sin(i * 4.1f));
            List<Vector3f> points = new ArrayList<>();
            int steps = stage.far ? 7 : 14;
            for (int j = 0; j <= steps; j++) {
                float k = (float) j / steps * grown;
                float angle = start + 0.9f * k + 0.04f * Mth.sin(stage.time * 0.04f + i + k * 4);
                float far = stage.inside + 0.25f + 0.85f * Mth.sin(k * 2.6f);
                points.add(new Vector3f(Mth.cos(angle) * far, high * k, Mth.sin(angle) * far));
            }
            Spirit.tube(Matter.WOOD, stage.pose, stage.buffers, points, along -> 0.10f * (1.1f - along), stage.flame.color(), 1);
            Vector3f tip = points.getLast();
            Aura.draw(Effect.GLOW, stage.pose, stage.buffers, tip.x, tip.y, tip.z, 0.5f, 0, stage.flame.color(), 0.5f * stage.open, stage.seed);
            for (int j = 4; j <= 14; j += 2) {
                petal(stage, points.get(j * steps / 14), i * 3 + j, j == 14 ? 0.42f : 0.28f, j == 14 ? 0xFFB3CE : -1);
            }
            stage.at(start + 0.35f, stage.inside + 0.5f, 0.45f, Effect.LIFE, 0.5f, stage.accent(), 0.9f, i);
        }
        for (int i = 0; i < 12; i++) {
            float fall = Mth.frac(stage.time * 0.006f + i * 0.618f);
            float angle = i * 2.4f + fall;
            float far = stage.inside + 0.5f + 0.9f * Mth.frac(i * 0.37f);
            petal(stage, new Vector3f(Mth.cos(angle) * far, high * 1.3f * (1 - fall), Mth.sin(angle) * far), i, 0.2f, 0xFFB3CE);
        }
    }

    /** @param rgb of a petal, or -1 for a leaf */
    private static void petal(Stage stage, Vector3f at, int turn, float size, int rgb) {
        stage.pose.pushPose();
        stage.pose.translate(at.x, at.y, at.z);
        stage.pose.mulPose(Axis.YP.rotation(turn * 2.4f));
        stage.pose.mulPose(Axis.ZP.rotation(0.5f + 0.25f * Mth.sin(stage.time * 0.06f + turn)));
        stage.pose.scale(size * stage.open, size * stage.open, size * stage.open);
        Spirit.render(Shape.PETAL, true, rgb == -1 ? Matter.LEAF : Matter.PETAL, stage.pose, stage.buffers, rgb == -1 ? stage.accent() : rgb, 1);
        stage.pose.popPose();
    }

    private static void purity(Stage stage) {
        float length = 1.1f + stage.inside * 0.62f;
        float breath = 0.03f * Mth.sin(stage.time * 0.04f);
        stage.pose.pushPose();
        stage.pose.translate(0, 0.08, 0);
        HeavenlyLotus.crown(stage.pose, stage.buffers, stage.inside, length, stage.open + breath, Math.min(1, stage.open * 3), stage.flame.color(), stage.far);
        stage.pose.popPose();
        for (int i = 0; i < 10; i++) {
            float angle = Mth.TWO_PI * i / 10;
            stage.at(angle, stage.inside + 0.15f, 0.55f, Effect.FIRE, 0.5f, stage.flame.color(), 0.6f, i * 2);
            stage.at(angle + 0.3f, stage.inside + length * 0.7f, 0.9f, Effect.SPARKS, 0.8f, stage.accent(), 0.7f, i);
        }
    }

    private static void emptiness(Stage stage) {
        Blast.flat(Effect.NIGHT, stage.pose, stage.buffers, 0.04f, (stage.inside + 1.9f) * stage.open, stage.accent(), stage.open * 0.9f, stage.seed);
        int streams = 10;
        for (int i = 0; i < streams; i++) {                                                       // lights that spiral down to the brazier
            float life = Mth.frac(stage.time * 0.011f + i * 0.618f);
            List<Vector3f> points = new ArrayList<>();
            for (int j = 0; j < 10; j++) {
                float k = Mth.clamp(life * 1.3f - 0.03f * j, 0, 1);
                float angle = i * 2.4f + 3 * k * k;
                float far = Mth.lerp(k, stage.inside + 2.4f, stage.inside + 0.15f);
                points.add(new Vector3f(Mth.cos(angle) * far, 1.9f * (1 - k) * (0.4f + 0.6f * Mth.frac(i * 0.37f)) + 0.12f, Mth.sin(angle) * far));
            }
            Aura.ribbon(Effect.RIBBON, stage.pose, stage.buffers, points, along -> 0.10f * Math.min(1, along * 4) * (1 - along), stage.accent(),
                    along -> stage.open * Mth.sin(life * Mth.PI) * (1 - along), stage.seed + i);
        }
        for (int i = 0; i < 8; i++) {
            stage.at(Mth.TWO_PI * i / 8, stage.inside + 0.45f, 0.62f, Effect.VOID, 0.65f, stage.accent(), 1, i * 2);
        }
        for (int i = 0; i < 3; i++) {                                                             // small holes on watch round the pot
            float angle = stage.time * 0.02f + Mth.TWO_PI * i / 3;
            stage.pose.pushPose();
            stage.pose.translate(Mth.cos(angle) * (stage.inside + 0.9f), 1.35 + 0.15 * Mth.sin(stage.time * 0.05f + i * 2), Mth.sin(angle) * (stage.inside + 0.9f));
            BlackHoleLens.render(stage.pose, stage.buffers, 0.17f * stage.open, stage.accent(), 1);
            stage.pose.popPose();
        }
    }
}
