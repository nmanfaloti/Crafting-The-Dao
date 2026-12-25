package net.ctd.ctdmod.client.forge;

import java.util.List;
import java.util.function.IntConsumer;
import java.util.function.Supplier;

import net.ctd.ctdmod.client.forge.weapon.WeaponClient;
import net.ctd.ctdmod.client.ui.UiContext;
import net.ctd.ctdmod.client.ui.UiElement;
import net.ctd.ctdmod.client.ui.UiTheme;
import net.ctd.ctdmod.client.ui.widget.FloatSupplier;
import net.ctd.ctdmod.forge.trial.Pouring;
import net.ctd.ctdmod.forge.trial.Quenching;
import net.ctd.ctdmod.forge.trial.Shaping;
import net.ctd.ctdmod.forge.trial.Veins;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.util.Mth;

/** The board of each trial of the forge. */
final class ForgeBoards {
    static final int WIDTH = 224;
    private static final int PERFECT = 0xFF4FB4FF;

    private ForgeBoards() {
    }

    /** Colour of metal, from black-red to white. */
    static int heat(float t) {
        int low = SpiritAnvilRenderer.mix(Mth.clamp(t * 2, 0, 1), 0x4A1410, 0xF05A18);
        return 0xFF000000 | SpiritAnvilRenderer.mix(Mth.clamp(t * 2 - 1, 0, 1), low, 0xFFF0B0);
    }

    private static int darken(int color) {
        return color & 0xFF000000 | (color & 0xFEFEFE) >> 1;
    }

    /** What is left of the time, as a thin line. */
    static void time(GuiGraphics graphics, int x, int y, int width, float left) {
        graphics.fill(x, y, x + width, y + 2, UiTheme.FRAME);
        graphics.fill(x, y, x + Math.round(width * Mth.clamp(left, 0, 1)), y + 2, left < 0.25f ? UiTheme.DANGER : UiTheme.BORDER);
    }

    /** Something that must not fill up: {@code limit} is where it starts to harm. */
    static void gauge(GuiGraphics graphics, int x, int y, int width, float full, float limit, int color) {
        graphics.fill(x, y, x + width, y + 5, UiTheme.FRAME);
        graphics.fill(x, y, x + Math.round(width * Mth.clamp(full, 0, 1)), y + 5, full >= limit ? UiTheme.DANGER : color);
        int mark = x + Math.round(width * limit);
        graphics.fill(mark, y, mark + 1, y + 5, UiTheme.HIGHLIGHT);
    }

    /** The stream against the one the mould asks for: a path to follow, thick or thin like the weapon. */
    static final class Mould extends UiElement {
        private static final int GRAPH = 46;
        private static final int STEP = 2;

        private final Supplier<Pouring.View> view;
        private final FloatSupplier flow;
        private final FloatSupplier fill;

        Mould(Supplier<Pouring.View> view, FloatSupplier flow, FloatSupplier fill) {
            this.view = view;
            this.flow = flow;
            this.fill = fill;
            size(WIDTH, GRAPH + 8);
        }

        private int up(float value) {
            return y() + Math.round((1 - Mth.clamp(value, 0, 1)) * GRAPH);
        }

        @Override
        public void render(UiContext context) {
            GuiGraphics graphics = context.graphics();
            Pouring.View metal = view.get();
            graphics.fill(x(), y(), x() + width, y() + GRAPH, UiTheme.SLOT_BACKGROUND);
            int now = Math.round(fill.get() * width);
            for (int i = 0; i < width; i += STEP) {
                float wanted = Pouring.wanted(metal.kind(), (float) i / width);
                int top = up(wanted + metal.half());
                int bottom = up(wanted - metal.half());
                graphics.fill(x() + i, top, x() + i + STEP, bottom, i <= now ? heat(0.75f) : 0x993FBF5A);
                graphics.fill(x() + i, up(wanted), x() + i + STEP, up(wanted) + 1, i <= now ? 0xFFFFF0B0 : PERFECT);
            }
            for (float bubble : metal.bubbles()) {
                int middle = x() + Math.round(bubble * width);
                int half = Math.round(Pouring.TAP * width);
                boolean here = Math.abs(bubble - fill.get()) <= Pouring.TAP;
                graphics.fill(middle - half, y(), middle + half, y() + GRAPH, here ? 0x7058C8FF : 0x3058C8FF);
                UiTheme.drawFrame(graphics, middle - 3, y() + 2, 7, 7, here ? UiTheme.HIGHLIGHT : PERFECT, 0xFF10222C);
            }
            int at = x() + now;
            int stream = up(flow.get());
            int color = metal.over() ? UiTheme.DANGER : UiTheme.HIGHLIGHT;
            graphics.fill(at, y(), at + 1, y() + GRAPH, 0x80FFFFFF);
            graphics.fill(at - 4, stream - 1, at + 5, stream + 2, 0xFF000000);
            graphics.fill(at - 3, stream - 2, at + 4, stream + 3, color);
            time(graphics, x(), y() + height - 2, width, metal.left());
        }
    }

    /** The piece from the side and its final outline in gold; a mark closes on each place that can be struck. */
    static final class Piece extends UiElement {
        private static final int UNIT = 3;
        private static final int HIGHEST = 11;
        private static final int MARKS = 5;
        private static final int BEND = 10;

        private final Supplier<Shaping.View> view;
        private final FloatSupplier sinceState;
        private final IntConsumer strike;

        Piece(Supplier<Shaping.View> view, FloatSupplier sinceState, IntConsumer strike) {
            this.view = view;
            this.sinceState = sinceState;
            this.strike = strike;
            size(WIDTH, HIGHEST * UNIT + MARKS + BEND);
        }

        @Override
        public void render(UiContext context) {
            GuiGraphics graphics = context.graphics();
            Shaping.View piece = view.get();
            int places = piece.target().length;
            float wide = (float) width / places;
            int foot = y() + HIGHEST * UNIT;
            for (int i = 0; i < places; i++) {
                int left = x() + Math.round(i * wide) + 1;
                int right = x() + Math.round((i + 1) * wide) - 1;
                int height = Math.clamp(piece.heights()[i], 0, HIGHEST);
                int target = piece.target()[i];
                graphics.fillGradient(left, foot - height * UNIT, right, foot, heat(piece.heat()), darken(heat(piece.heat())));
                if (height > target) {                         // what stands out, to strike
                    graphics.fill(left, foot - height * UNIT, right, foot - target * UNIT, 0x66FFFFFF);
                } else if (height < target) {                  // what is hollow: only a blow beside it fills it
                    graphics.fill(left, foot - target * UNIT, right, foot - height * UNIT, 0x55B8322A);
                }
                graphics.fill(left - 1, foot - target * UNIT - 1, right + 1, foot - target * UNIT + 1, height == target ? UiTheme.GOOD : UiTheme.BORDER);
            }
            for (Shaping.Ring ring : piece.rings()) {
                float middle = x() + (ring.place() + 0.5f) * wide;
                float left = ring.left() + 1 - sinceState.get();
                float half = (wide / 2 - 3) * Mth.clamp(left / piece.life(), 0, 1) + 3;
                int color = piece.guided() && !piece.asks(ring.place()) ? UiTheme.DANGER : Math.abs(left) <= piece.perfect() + 0.5f ? PERFECT : UiTheme.WARNING;
                graphics.fill(Math.round(middle - half), foot + 2, Math.round(middle + half), foot + 2 + MARKS - 2, color);
            }
            int middle = x() + width / 2;                      // how bent the blade is: level in the middle
            int step = 16;
            int bent = piece.bend() * step;
            int top = foot + MARKS + 3;
            graphics.fill(middle - Shaping.MOST_BEND * step, top, middle + Shaping.MOST_BEND * step, top + 4, UiTheme.FRAME);
            graphics.fill(middle + Math.min(0, bent), top, middle + Math.max(0, bent), top + 4, Math.abs(piece.bend()) >= Shaping.MOST_BEND ? UiTheme.DANGER : UiTheme.WARNING);
            graphics.fill(middle, top - 1, middle + 1, top + 5, UiTheme.HIGHLIGHT);
        }

        @Override
        public boolean mouseClicked(double mouseX, double mouseY, int button) {
            if (button != 0 || !isMouseOver(mouseX, mouseY)) {
                return false;
            }
            int places = view.get().target().length;
            strike.accept(Math.clamp((int) ((mouseX - x()) * places / width), 0, places - 1));
            return true;
        }
    }

    /** The weapon turning in space with its points of Qi: only those in front can be touched. */
    static final class Sphere extends UiElement {
        private static final int RADIUS = 78;
        private static final int DOT = 9;

        private final Supplier<Veins.View> view;
        private final FloatSupplier turn;
        private final int weapon;
        private final IntConsumer touch;

        Sphere(Supplier<Veins.View> view, FloatSupplier turn, int weapon, IntConsumer touch) {
            this.view = view;
            this.turn = turn;
            this.weapon = weapon;
            this.touch = touch;
            size(WIDTH, 102);
        }

        private float middle() {
            return x() + width / 2f;
        }

        private int nodeX(Veins.Node node) {
            return Math.round(middle() + RADIUS * Mth.sin(node.angle() + turn.get()));
        }

        /** Seen a little from above, so that what is in front is lower. */
        private int nodeY(Veins.Node node) {
            return Math.round(y() + height - 16 - node.height() * (height - 32) + 8 * Veins.facing(node.angle(), turn.get()));
        }

        private boolean over(Veins.Node node, double mouseX, double mouseY) {
            return !node.lit() && Veins.facing(node.angle(), turn.get()) >= Veins.FACING
                    && Mth.square(mouseX - nodeX(node)) + Mth.square(mouseY - nodeY(node)) <= DOT * DOT * 1.4;
        }

        @Override
        public void render(UiContext context) {
            GuiGraphics graphics = context.graphics();
            Veins.View veins = view.get();
            drawNodes(context, veins, false);
            WeaponClient.drawOnScreen(graphics, weapon, middle(), y() + height / 2f, height - 8, turn.get(), 0.35f + 0.05f * veins.done());
            graphics.pose().pushPose();
            graphics.pose().translate(0, 0, 250);
            drawNodes(context, veins, true);
            graphics.pose().popPose();
            gauge(graphics, x(), y() + height - 8, width, 1 - veins.qi(), 0.7f, 0xFF4FB4FF);
            time(graphics, x(), y() + height - 2, width, veins.left());
        }

        private void drawNodes(UiContext context, Veins.View veins, boolean front) {
            for (Veins.Node node : veins.nodes()) {
                float facing = Veins.facing(node.angle(), turn.get());
                if (facing >= 0 != front) {
                    continue;
                }
                GuiGraphics graphics = context.graphics();
                int size = Math.round(DOT * (0.72f + 0.28f * facing));
                int at = nodeX(node);
                int up = nodeY(node);
                boolean ready = facing >= Veins.FACING;                  // brighter when it may be touched, ringed when right in front
                int color = 0xFF000000 | node.element().color();
                if (node.lit()) {                              // its Qi flows to the weapon
                    int from = Math.min(at, Math.round(middle()));
                    graphics.fill(from, up, Math.max(at, Math.round(middle())), up + 1, color & 0x80FFFFFF);
                }
                boolean hovered = over(node, context.mouseX(), context.mouseY());
                disc(graphics, at, up, size + 1, hovered ? UiTheme.HIGHLIGHT : facing >= Veins.STRAIGHT ? 0xFFFFFFFF : ready ? color : darken(color));
                disc(graphics, at, up, size - 1, node.lit() ? color : front ? UiTheme.SLOT_BACKGROUND : 0xFF100C08);
                if (front || node.lit()) {
                    graphics.pose().pushPose();
                    graphics.pose().translate(at, up, 0);
                    graphics.pose().scale(size / 11f, size / 11f, 1);
                    graphics.renderItem(node.element().icon(), -8, -8);
                    graphics.pose().popPose();
                }
            }
        }

        private static void disc(GuiGraphics graphics, int x, int y, int radius, int color) {
            for (int row = -radius; row <= radius; row++) {
                int half = Math.round(Mth.sqrt(radius * radius - row * row));
                graphics.fill(x - half, y + row, x + half, y + row + 1, color);
            }
        }

        @Override
        public boolean mouseClicked(double mouseX, double mouseY, int button) {
            List<Veins.Node> nodes = view.get().nodes();
            for (int i = 0; i < nodes.size(); i++) {
                if (over(nodes.get(i), mouseX, mouseY)) {
                    touch.accept(i);
                    return true;
                }
            }
            return false;
        }
    }

    /** The colours of the edge and of the back as they cool, the one both must reach, and the steam that must not fill its gauge. */
    static final class Bath extends UiElement {
        private static final int ROW = 13;

        private final Supplier<Quenching.View> view;
        private final FloatSupplier edge;
        private final FloatSupplier back;

        Bath(Supplier<Quenching.View> view, FloatSupplier edge, FloatSupplier back) {
            this.view = view;
            this.edge = edge;
            this.back = back;
            size(WIDTH, 2 * ROW + 14);
        }

        /** Hot on the left: the needle goes right while the blade cools. */
        private int at(float temperature) {
            return x() + Math.round((1 - Mth.clamp(temperature, 0, 1)) * width);
        }

        private void side(GuiGraphics graphics, Quenching.View bath, int top, float temperature, boolean wet) {
            int bottom = top + ROW - 3;
            for (int i = 0; i < width; i += 2) {
                graphics.fill(x() + i, top, x() + i + 2, bottom, darken(heat(1 - (float) i / width)));
            }
            graphics.fill(at(bath.target() + bath.half()), top, at(bath.target() - bath.half()), bottom, UiTheme.GOOD);
            graphics.fill(at(bath.target() + bath.half() / 2), top, at(bath.target() - bath.half() / 2), bottom, PERFECT);
            if (wet) {                                         // the side turned to the water
                graphics.fill(x(), bottom, x() + width, bottom + 1, bath.under() ? PERFECT : UiTheme.BORDER);
                graphics.fill(x(), top - 1, x() + width, top, bath.under() ? PERFECT : UiTheme.BORDER);
            }
            int now = at(temperature);
            graphics.fill(now - 1, top - 1, now + 1, bottom + 1, UiTheme.HIGHLIGHT);
        }

        @Override
        public void render(UiContext context) {
            GuiGraphics graphics = context.graphics();
            Quenching.View bath = view.get();
            side(graphics, bath, y() + 1, edge.get(), !bath.turned());
            side(graphics, bath, y() + 1 + ROW, back.get(), bath.turned());
            gauge(graphics, x(), y() + 2 * ROW + 3, width, bath.steam(), 0.7f, 0xFFDCEAF2);
            time(graphics, x(), y() + height - 2, width, bath.left());
        }
    }
}
