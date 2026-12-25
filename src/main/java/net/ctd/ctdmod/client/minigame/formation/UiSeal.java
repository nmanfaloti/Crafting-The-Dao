package net.ctd.ctdmod.client.minigame.formation;

import java.util.List;
import java.util.function.Supplier;

import com.mojang.blaze3d.systems.RenderSystem;

import net.ctd.ctdmod.client.render.formation.FormationVertices;
import net.ctd.ctdmod.client.ui.RoundPainter;
import net.ctd.ctdmod.client.ui.UiContext;
import net.ctd.ctdmod.client.ui.UiElement;
import net.ctd.ctdmod.client.ui.UiSkin;
import net.ctd.ctdmod.client.ui.UiTheme;
import net.ctd.ctdmod.formation.breach.BreachGame;
import net.ctd.ctdmod.formation.breach.SealView;
import net.ctd.ctdmod.formation.breach.SealView.Move;
import net.ctd.ctdmod.formation.rune.FormationRune;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.resources.ResourceKey;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.Mth;

/**
 * The seal of a formation: its turning rings, the spark going to its middle, and there its beating heart, the elements
 * to remember and the wheel to choose them on. The time left goes round it.
 */
final class UiSeal extends UiElement {
    // Shares of the radius
    private static final float TIME_RADIUS = 1f;
    private static final float EDGE_RADIUS = 0.9f;
    private static final float MIDDLE_RADIUS = 0.45f;
    private static final float WHEEL_RADIUS = 0.3f;
    private static final float WHEEL_ELEMENT = 0.2f;
    private static final float HEART_RADIUS = 0.12f;
    private static final float SHOWN_ELEMENT = 0.42f;
    /** Of the place between two rings. */
    private static final float WALL_WIDTH = 0.26f;
    private static final float OPENING_WIDTH = 0.6f;
    private static final float TIME_WIDTH = 2;

    private static final int NIGHT = 0xF20A0E26;
    private static final int WALL = 0xFFC9A45C;
    private static final int GLOW = 0xFF9FF3FF;
    private static final int SPARK = 0xFFFFFFFF;
    private static final int SPARK_LIGHT = 0xFF7FE9FF;
    /** Brightness of the rings that are not the next one, and of the crossed ones. */
    private static final float FAR = 0.55f;
    private static final float CROSSED = 0.18f;
    private static final int TRAIL_PIECES = 10;
    private static final float TRAIL_LENGTH = 0.1f;
    /** How long the seal shows a mistake, in ticks. */
    private static final float FLASH_TICKS = 10;
    private static final float SHAKE = 4;
    private static final float HURRY = 0.2f;

    private final Supplier<SealView> view;
    private final Supplier<SealView> previous;
    private final Smoothing smoothing;
    private final List<ResourceLocation> elements;

    /** Value between the previous state and the current one, see {@link BreachScreen}. */
    @FunctionalInterface
    interface Smoothing {
        float between(float previous, float current);
    }

    UiSeal(int side, Supplier<SealView> view, Supplier<SealView> previous, Smoothing smoothing,
            List<ResourceKey<FormationRune>> elements) {
        this.view = view;
        this.previous = previous;
        this.smoothing = smoothing;
        this.elements = elements.stream().map(UiSeal::picture).toList();
        size(side, side);
    }

    private static ResourceLocation picture(ResourceKey<FormationRune> element) {
        return FormationVertices.formationTexture(element.location().withPath(path -> "rune_" + path + "_lit"));
    }

    @Override
    public void render(UiContext context) {
        SealView now = view.get();
        SealView before = previous.get();
        float time = smoothing.between(before.tick(), now.tick());
        float flash = now.lastMove() == Move.NONE ? 0
                : Mth.clamp(1 - (time - now.moveTick()) / FLASH_TICKS, 0, 1);
        float shake = now.lastMove().isMistake() ? flash * SHAKE * Mth.sin(time * 3) : 0;
        RoundPainter painter = new RoundPainter(context.graphics(), x() + width / 2f + shake, y() + height / 2f);
        float radius = width / 2f;

        painter.disc(radius, NIGHT, UiSkin.fade(NIGHT, 0.9f));
        if (now.lastMove().isMistake()) {
            painter.disc(radius, UiSkin.fade(UiTheme.DANGER, 0), UiSkin.fade(UiTheme.DANGER, flash * 0.7f));
        }
        drawTime(painter, radius, now, time);
        for (int i = 0; i < now.rings().size(); i++) {
            drawRing(painter, radius, i, time, flash);
        }
        drawMiddle(painter, radius, time, flash);
        drawSpark(painter, radius, now, before);
        painter.finish();
    }

    /** Beats of the heart so far. */
    private static float beat(float time) {
        return time / BreachGame.BEAT_TICKS;
    }

    /** Light of something that beats, from 0 to 1: short and strong, then nothing. */
    private static float pulse(float beat) {
        float light = 0.5f + 0.5f * Mth.cos(beat * Mth.TWO_PI);
        return light * light * light;
    }

    private static void drawTime(RoundPainter painter, float radius, SealView now, float time) {
        float left = Mth.clamp(1 - time / now.totalTicks(), 0, 1);
        int color = left > HURRY ? UiTheme.PROGRESS : UiSkin.fade(UiTheme.DANGER_TEXT, 0.5f + 0.5f * pulse(time / 10));
        float at = radius * TIME_RADIUS - TIME_WIDTH * 2;
        painter.arc(at, TIME_WIDTH / 2, 0, 1, UiTheme.BORDER_FAINT);
        painter.arc(at, TIME_WIDTH, -0.25f, left - 0.25f, color);
    }

    // RINGS

    /** Room between two rings, where the spark turns. */
    private static float step(float radius, SealView now) {
        return radius * (EDGE_RADIUS - MIDDLE_RADIUS) / now.rings().size();
    }

    /** Distance of the spark from the middle, once it crossed this many rings. */
    private static float track(float radius, SealView now, float crossed) {
        return radius * EDGE_RADIUS - step(radius, now) * crossed;
    }

    private void drawRing(RoundPainter painter, float radius, int index, float time, float flash) {
        SealView now = view.get();
        SealView.Ring ring = now.rings().get(index);
        float angle = smoothing.between(previous.get().rings().get(index).angle(), ring.angle());
        float step = step(radius, now);
        float at = track(radius, now, index + 0.5f);
        boolean isNext = index == now.crossed();
        float light = isNext ? 1 : index < now.crossed() ? CROSSED : FAR;
        if (now.lastMove() == Move.CROSSED && index == now.crossed() - 1) {
            light = Math.max(light, flash);
        }
        List<SealView.Opening> openings = ring.openings();
        float half = now.opening() / 2;
        for (int i = 0; i < openings.size(); i++) {
            SealView.Opening opening = openings.get(i);
            float next = i + 1 < openings.size() ? openings.get(i + 1).place() : openings.getFirst().place() + 1;
            painter.arc(at, step * WALL_WIDTH, angle + opening.place() + half, angle + next - half,
                    UiSkin.fade(WALL, light));
            float glow = pulse(beat(time) - opening.late());
            painter.band(at - step * OPENING_WIDTH / 2, at + step * OPENING_WIDTH / 2, angle + opening.place() - half,
                    angle + opening.place() + half, UiSkin.fade(GLOW, light * glow * 0.9f),
                    UiSkin.fade(GLOW, light * glow * 0.4f));
        }
    }

    // SPARK

    private void drawSpark(RoundPainter painter, float radius, SealView now, SealView before) {
        float angle = smoothing.between(before.spark(), now.spark());
        float at = track(radius, now, smoothing.between(before.crossed(), now.crossed()));
        float way = Math.signum(now.spark() - before.spark());
        float size = Math.max(2, radius * 0.022f);
        for (int i = 0; i < TRAIL_PIECES; i++) {
            float from = angle - way * TRAIL_LENGTH * (i + 1) / TRAIL_PIECES;
            float to = angle - way * TRAIL_LENGTH * i / TRAIL_PIECES;
            painter.arc(at, size * (1 - (float) i / TRAIL_PIECES) / 2, Math.min(from, to), Math.max(from, to),
                    UiSkin.fade(SPARK_LIGHT, 1 - (float) i / TRAIL_PIECES));
        }
        RoundPainter spark = new RoundPainter(painter.graphics(), painter.x(at, angle), painter.y(at, angle));
        spark.disc(size * 4, UiSkin.fade(SPARK_LIGHT, 0.8f), UiSkin.fade(SPARK_LIGHT, 0));
        spark.disc(size, SPARK, SPARK);
    }

    // MIDDLE

    private void drawMiddle(RoundPainter painter, float radius, float time, float flash) {
        SealView now = view.get();
        float pulse = pulse(beat(time));
        float heart = radius * HEART_RADIUS * (0.8f + 0.35f * pulse);
        painter.disc(heart * 2.6f, UiSkin.fade(GLOW, 0.2f + 0.6f * pulse), UiSkin.fade(GLOW, 0));
        painter.disc(heart, UiSkin.fade(SPARK, 0.35f + 0.65f * pulse), UiSkin.fade(GLOW, 0.3f + 0.7f * pulse));
        painter.finish();
        if (now.isInMiddle()) {
            boolean choosing = !now.memory().showing();
            drawWheel(painter, radius, choosing, now.lastMove() == Move.RIGHT_ELEMENT ? flash : 0);
            if (now.memory().shown() >= 0) {
                drawElement(painter, now.memory().shown(), 0, 0, radius * SHOWN_ELEMENT, 1);
            }
        }
    }

    /** The elements turn in front of the spark. The one it would choose is larger. */
    private void drawWheel(RoundPainter painter, float radius, boolean choosing, float flash) {
        SealView now = view.get();
        float wheel = smoothing.between(previous.get().wheel(), now.wheel());
        float spark = smoothing.between(previous.get().spark(), now.spark());
        int faced = BreachGame.elementAt(spark - wheel, elements.size());
        for (int i = 0; i < elements.size(); i++) {
            boolean isFaced = choosing && i == faced;
            float size = radius * WHEEL_ELEMENT * (isFaced ? 1.35f + 0.3f * flash : 1);
            drawElement(painter, i, radius * WHEEL_RADIUS, wheel + (float) i / elements.size(), size,
                    !choosing ? 0.15f : isFaced ? 1 : 0.6f);
        }
    }

    private void drawElement(RoundPainter painter, int element, float distance, float turn, float size, float alpha) {
        GuiGraphics graphics = painter.graphics();
        UiSkin.avecOpacite(graphics, alpha, () -> {
            RenderSystem.enableBlend();
            graphics.pose().pushPose();
            graphics.pose().translate(painter.x(distance, turn) - size / 2, painter.y(distance, turn) - size / 2, 0);
            graphics.pose().scale(size, size, 1);
            graphics.blit(elements.get(element), 0, 0, 1, 1, 0, 0, 1, 1, 1, 1);
            graphics.pose().popPose();
        });
    }
}
