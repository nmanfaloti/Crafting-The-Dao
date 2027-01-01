package net.ctd.ctdmod.client.forge;

import java.util.HashSet;
import java.util.List;
import java.util.Set;
import java.util.function.BooleanSupplier;
import java.util.function.Consumer;
import java.util.function.Supplier;

import javax.annotation.Nullable;

import net.ctd.ctdmod.client.ui.UiContext;
import net.ctd.ctdmod.client.ui.UiElement;
import net.ctd.ctdmod.client.ui.UiTheme;
import net.ctd.ctdmod.forge.trial.Heating;
import net.ctd.ctdmod.forge.trial.Heating.Circle;
import net.ctd.ctdmod.forge.trial.Trial;
import net.ctd.ctdmod.minigame.MiniGameInput;
import net.minecraft.Util;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.network.chat.Component;
import net.minecraft.util.Mth;

/** The circles of {@link Heating}: each one closes where a metal gives way; the drop of the last one of a metal is followed. */
final class BeatBoard extends UiElement {
    private static final int RADIUS = Heating.RADIUS;
    /** How much further than its edge a circle is still touched, and a drop still led. */
    private static final float EASY = 1.1f;
    private static final float LED = 1.8f;
    /** A click this much too early, compared to the zone that counts, is not meant for the circle. */
    private static final int TOO_EARLY = 3;
    private static final int SHOWN = 14;
    private static final float TICK = 50;
    private static final int[] METALS = {0xFFFFA23C, 0xFFFFD35A, 0xFFFF6A3A, 0xFFE8E2D0, 0xFFFF8AB0, 0xFFBFE36A};

    private final Supplier<Heating.View> view;
    private final Supplier<Float> sinceState;
    private final BooleanSupplier down;
    private final Consumer<MiniGameInput> send;
    private final Set<Integer> touched = new HashSet<>();

    /** The drop being led, when its way began, and for how long it was followed, in milliseconds. */
    @Nullable
    private Circle led;
    private long ledAt;
    private float followed;
    private long lastFrame;

    BeatBoard(Supplier<Heating.View> view, Supplier<Float> sinceState, BooleanSupplier down, Consumer<MiniGameInput> send) {
        this.view = view;
        this.sinceState = sinceState;
        this.down = down;
        this.send = send;
        size(Heating.WIDTH, Heating.HEIGHT + 8);
    }

    /** Ticks before a circle has closed, as it is drawn. */
    private float left(Circle circle) {
        return circle.left() + 1 - sinceState.get();
    }

    /** Touches the circle under the mouse that closes first. */
    void press(double mouseX, double mouseY) {
        Heating.View fire = view.get();
        Circle first = null;
        for (Circle circle : fire.circles()) {
            boolean here = Math.hypot(mouseX - x() - circle.x(), mouseY - y() - circle.y()) <= RADIUS * EASY;
            if (here && !circle.held() && !touched.contains(circle.id()) && left(circle) <= TOO_EARLY * fire.good() && (first == null || circle.left() < first.left())) {
                first = circle;
            }
        }
        if (first == null) {
            return;
        }
        float left = left(first);
        touched.add(first.id());
        send.accept(MiniGameInput.press(MiniGameInput.CHOICE, Heating.tell(first.id(), -left)));
        if (first.hold() > 0 && Math.abs(left) <= fire.good()) {
            led = first;
            ledAt = Util.getMillis() + Math.round(left * TICK);
            followed = 0;
        }
    }

    /** Where the drop is on its way, 0 to 1. */
    private float along() {
        return Mth.clamp((Util.getMillis() - ledAt) / (TICK * led.hold()), 0, 1);
    }

    private void lead(int mouseX, int mouseY, float elapsed) {
        float along = along();
        boolean on = down.getAsBoolean() && Math.hypot(mouseX - x() - Mth.lerp(along, led.x(), led.toX()), mouseY - y() - Mth.lerp(along, led.y(), led.toY())) <= RADIUS * LED;
        followed += on && Util.getMillis() >= ledAt ? elapsed : 0;
        if (along >= 1 || !down.getAsBoolean()) {
            send.accept(MiniGameInput.press(Heating.FOLLOW, Heating.tell(led.id(), followed / (TICK * led.hold()))));
            led = null;
        }
    }

    @Override
    public void render(UiContext context) {
        GuiGraphics graphics = context.graphics();
        Heating.View fire = view.get();
        long now = Util.getMillis();
        if (led != null) {
            lead(context.mouseX(), context.mouseY(), Math.min(100, now - lastFrame));
        }
        lastFrame = now;
        graphics.fillGradient(x(), y(), x() + width, y() + Heating.HEIGHT, 0x38100A08, 0x78301008);
        List<Circle> circles = fire.circles().stream().sorted((a, b) -> Integer.compare(b.left(), a.left())).toList();
        Circle next = null;
        for (Circle circle : circles) {                          // the way to the one before
            if (circle.metal() == Heating.SLAG || touched.contains(circle.id()) && !circle.held()) {
                continue;
            }
            if (next != null) {
                Strokes.line(graphics, x() + circle.toX(), y() + circle.toY(), x() + next.x(), y() + next.y(), 0.5f, 0x50FFE0B0);
            }
            next = circle;
        }
        for (Circle circle : circles) {
            graphics.pose().translate(0, 0, 40);
            if (!touched.contains(circle.id()) || led != null && led.id() == circle.id()) {
                circle(context, fire, circle);
            }
        }
        graphics.pose().translate(0, 0, 40);
        verdict(context, fire);
        graphics.pose().translate(0, 0, -40 * (circles.size() + 1));
        int top = y() + Heating.HEIGHT + 2;
        ForgeBoards.gauge(graphics, x(), top, width, fire.heat(), 1, 0xFFFF9A3C);
        ForgeBoards.time(graphics, x(), top + 5, width, fire.left());
    }

    private void circle(UiContext context, Heating.View fire, Circle circle) {
        GuiGraphics graphics = context.graphics();
        float left = left(circle);
        float born = Mth.clamp((fire.life() - left) / 5, 0, 1);
        float middleX = x() + circle.x();
        float middleY = y() + circle.y();
        if (circle.metal() == Heating.SLAG) {
            Strokes.ring(graphics, middleX, middleY, 0, RADIUS - 2, fade(0xE0241C1A, born));
            Strokes.ring(graphics, middleX, middleY, RADIUS - 2, RADIUS, fade(UiTheme.DANGER, born));
            Strokes.line(graphics, middleX - 5, middleY - 5, middleX + 5, middleY + 5, 1.2f, fade(UiTheme.DANGER, born));
            Strokes.line(graphics, middleX - 5, middleY + 5, middleX + 5, middleY - 5, 1.2f, fade(UiTheme.DANGER, born));
            return;
        }
        int color = METALS[circle.metal() % METALS.length];
        if (circle.hold() > 0) {
            Strokes.line(graphics, middleX, middleY, x() + circle.toX(), y() + circle.toY(), RADIUS - 4, fade(0x60FFFFFF & color, born));
            Strokes.ring(graphics, x() + circle.toX(), y() + circle.toY(), RADIUS - 5, RADIUS - 3, fade(color, born));
        }
        if (led != null && led.id() == circle.id()) {
            float along = along();
            float dropX = Mth.lerp(along, middleX, x() + circle.toX());
            float dropY = Mth.lerp(along, middleY, y() + circle.toY());
            Strokes.ring(graphics, dropX, dropY, 0, 7, 0xFFFFF0B0);
            Strokes.ring(graphics, dropX, dropY, RADIUS * LED - 1.5f, RADIUS * LED, 0xC0FFFFFF & color);
            return;
        }
        boolean now = Math.abs(left) <= fire.perfect();
        Strokes.ring(graphics, middleX, middleY, 0, RADIUS - 2, fade(0xC0301A10, born));
        Strokes.ring(graphics, middleX, middleY, RADIUS - 2, RADIUS, fade(now ? 0xFFFFFFFF : color, born));
        float closing = RADIUS * (1 + 2.4f * Math.max(0, left) / fire.life());
        Strokes.ring(graphics, middleX, middleY, closing - 0.7f, closing + 0.7f, fade(now ? 0xFFFFFFFF : color, born));
        graphics.pose().pushPose();
        graphics.pose().translate(middleX, middleY, 0);
        graphics.pose().scale(0.8f, 0.8f, 0.1f);
        graphics.renderItem(fire.metals().get(circle.metal()), -8, -8);
        graphics.pose().popPose();
    }

    private void verdict(UiContext context, Heating.View fire) {
        GuiGraphics graphics = context.graphics();
        float gone = (fire.since() + sinceState.get()) / SHOWN;
        if (fire.verdict() > 0 && gone < 1) {
            Trial.Event event = Trial.Event.values()[fire.verdict() - 1];
            int color = event == Trial.Event.PERFECT ? 0xFF8FE8FF : event == Trial.Event.GOOD ? 0xFFFFD070 : 0xFFFF5040;
            float size = RADIUS * (1 + gone);
            Strokes.ring(graphics, x() + fire.x(), y() + fire.y(), size - 1.5f, size, fade(color, 1 - gone));
            Component word = Component.translatable("minigame.ctdmod.forging.melting." + event.name().toLowerCase(java.util.Locale.ROOT));
            graphics.drawString(context.font(), word, Math.round(x() + fire.x() - context.font().width(word) / 2f), Math.round(y() + fire.y() - 5 - 8 * gone), fade(color, Math.max(0.1f, 1 - gone)));
        }
        if (fire.combo() > 1) {
            graphics.drawString(context.font(), "x" + fire.combo(), x() + 4, y() + Heating.HEIGHT - 11, 0xFFFFD070);
        }
    }

    private static int fade(int color, float shown) {
        return Math.round((color >>> 24) * shown) << 24 | color & 0xFFFFFF;
    }

    @Override
    public boolean mouseClicked(double mouseX, double mouseY, int button) {
        if (button != 0 || !isMouseOver(mouseX, mouseY)) {
            return false;
        }
        press(mouseX, mouseY);
        return true;
    }

    /** The real place of the mouse, not the one of the last frame. */
    void pressUnderMouse() {
        Minecraft minecraft = Minecraft.getInstance();
        press(minecraft.mouseHandler.xpos() * minecraft.getWindow().getGuiScaledWidth() / minecraft.getWindow().getScreenWidth(),
                minecraft.mouseHandler.ypos() * minecraft.getWindow().getGuiScaledHeight() / minecraft.getWindow().getScreenHeight());
    }
}
