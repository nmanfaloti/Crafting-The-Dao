package net.ctd.ctdmod.client.forge;

import java.util.List;
import java.util.function.IntConsumer;
import java.util.function.Supplier;

import net.ctd.ctdmod.client.forge.weapon.WeaponClient;
import net.ctd.ctdmod.client.ui.UiContext;
import net.ctd.ctdmod.client.ui.UiElement;
import net.ctd.ctdmod.client.ui.UiTheme;
import net.ctd.ctdmod.client.ui.widget.FloatSupplier;
import net.ctd.ctdmod.forge.trial.Melting;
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

    /** What is left of the time, as a thin line. */
    private static void time(GuiGraphics graphics, int x, int y, int width, float left) {
        graphics.fill(x, y, x + width, y + 2, UiTheme.FRAME);
        graphics.fill(x, y, x + Math.round(width * Mth.clamp(left, 0, 1)), y + 2, left < 0.25f ? UiTheme.DANGER : UiTheme.BORDER);
    }

    /** The fire as a bar, each material above the heat at which it melts. */
    static final class Fire extends UiElement {
        private static final int BAR = 26;
        private static final int BAR_HEIGHT = 16;
        private static final int ITEM = 16;

        private final Supplier<Melting.View> view;
        private final FloatSupplier needle;
        private final IntConsumer pour;

        Fire(Supplier<Melting.View> view, FloatSupplier needle, IntConsumer pour) {
            this.view = view;
            this.needle = needle;
            this.pour = pour;
            size(WIDTH, BAR + BAR_HEIGHT + 8);
        }

        private int at(float heat) {
            return x() + Math.round(Mth.clamp(heat, 0, 1) * width);
        }

        @Override
        public void render(UiContext context) {
            GuiGraphics graphics = context.graphics();
            Melting.View fire = view.get();
            int top = y() + BAR;
            for (int i = 0; i < width; i += 2) {
                graphics.fill(x() + i, top, x() + i + 2, top + BAR_HEIGHT, UiTheme.darken(heat((float) i / width)));
            }
            for (int i = 0; i < fire.slots().size(); i++) {
                Melting.Slot slot = fire.slots().get(i);
                int middle = at(slot.heat());
                boolean active = i == fire.active();
                boolean melted = slot.quality() >= 0;
                if (!melted && (active || fire.active() < 0)) {
                    graphics.fill(at(slot.heat() - fire.half()), top, at(slot.heat() + fire.half()), top + BAR_HEIGHT, active ? UiTheme.GOOD : 0x883FBF5A);
                }
                int left = middle - ITEM / 2;
                boolean hovered = !melted && fire.active() < 0 && over(slot, context.mouseX(), context.mouseY());
                UiTheme.drawFrame(graphics, left - 1, y(), ITEM + 2, ITEM + 2, active ? UiTheme.GOOD : hovered ? UiTheme.HIGHLIGHT : UiTheme.SLOT_BORDER, UiTheme.SLOT_BACKGROUND);
                graphics.renderItem(slot.stack(), left, y() + 1);
                graphics.renderItemDecorations(context.font(), slot.stack(), left, y() + 1);
                if (active) {
                    graphics.fill(left, y() + ITEM + 3, left + Math.round(ITEM * fire.progress()), y() + ITEM + 6, UiTheme.GOOD);
                } else if (melted) {
                    graphics.pose().pushPose();
                    graphics.pose().translate(0, 0, 200);
                    graphics.fill(left, y() + 1, left + ITEM, y() + 1 + ITEM, 0xB0140F0A);
                    String percent = Integer.toString(Math.round(slot.quality() * 100));
                    graphics.drawString(context.font(), percent, middle - context.font().width(percent) / 2, y() + 5, slot.quality() > 0.8f ? UiTheme.GOOD_TEXT : UiTheme.TEXT);
                    graphics.pose().popPose();
                } else {
                    graphics.fill(middle, y() + ITEM + 3, middle + 1, top, UiTheme.BORDER);
                }
            }
            int now = at(needle.get());
            graphics.fill(now - 1, top - 3, now + 1, top + BAR_HEIGHT + 3, UiTheme.HIGHLIGHT);
            time(graphics, x(), y() + height - 2, width, fire.left());
        }

        private boolean over(Melting.Slot slot, double mouseX, double mouseY) {
            return Math.abs(mouseX - at(slot.heat())) <= ITEM / 2 && mouseY >= y() && mouseY < y() + ITEM + 2;
        }

        @Override
        public boolean mouseClicked(double mouseX, double mouseY, int button) {
            List<Melting.Slot> slots = view.get().slots();
            for (int i = 0; i < slots.size(); i++) {
                if (slots.get(i).quality() < 0 && over(slots.get(i), mouseX, mouseY)) {
                    pour.accept(i);
                    return true;
                }
            }
            return false;
        }
    }

    /** The piece from the side, its final outline in gold, and the hammer going along it. */
    static final class Piece extends UiElement {
        private static final int UNIT = 4;
        private static final int HIGHEST = 11;
        private static final int HAMMER = 12;

        private final Supplier<Shaping.View> view;
        private final FloatSupplier needle;

        Piece(Supplier<Shaping.View> view, FloatSupplier needle) {
            this.view = view;
            this.needle = needle;
            size(WIDTH, HAMMER + HIGHEST * UNIT + 5);
        }

        @Override
        public void render(UiContext context) {
            GuiGraphics graphics = context.graphics();
            Shaping.View piece = view.get();
            int places = piece.target().length;
            float wide = (float) width / places;
            int foot = y() + HAMMER + HIGHEST * UNIT;
            for (int i = 0; i < places; i++) {
                int left = x() + Math.round(i * wide) + 1;
                int right = x() + Math.round((i + 1) * wide) - 1;
                int height = Math.clamp(piece.heights()[i], 0, HIGHEST);
                int target = piece.target()[i];
                graphics.fillGradient(left, foot - height * UNIT, right, foot, heat(piece.heat()), UiTheme.darken(heat(piece.heat())));
                if (height > target) {                         // what stands out, to strike
                    graphics.fill(left, foot - height * UNIT, right, foot - target * UNIT, 0x66FFFFFF);
                } else if (height < target) {                  // what is hollow: only a blow beside it fills it
                    graphics.fill(left, foot - target * UNIT, right, foot - height * UNIT, 0x55B8322A);
                }
                graphics.fill(left - 1, foot - target * UNIT - 1, right + 1, foot - target * UNIT + 1, height == target ? UiTheme.GOOD : UiTheme.BORDER);
                // where the hammer is good, and perfect
                float middle = x() + (i + 0.5f) * wide;
                int good = Math.round(wide * piece.good() / 2);
                int perfect = Math.round(wide * piece.perfect() / 2);
                graphics.fill(Math.round(middle) - good, foot + 1, Math.round(middle) + good, foot + 4, i == piece.hint() ? UiTheme.WARNING : UiTheme.GOOD);
                graphics.fill(Math.round(middle) - perfect, foot + 1, Math.round(middle) + perfect, foot + 4, PERFECT);
            }
            if (piece.ready()) {
                int at = x() + Math.round(needle.get() * width);
                graphics.fill(at - 1, y() + 6, at + 1, foot + 5, UiTheme.HIGHLIGHT);
                graphics.fill(at - 6, y(), at + 6, y() + 7, UiTheme.HIGHLIGHT);
                graphics.fill(at - 5, y() + 1, at + 5, y() + 6, 0xFF4A5568);
            }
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
            size(WIDTH, 96);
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
            return !node.lit() && Veins.facing(node.angle(), turn.get()) >= 0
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
                int color = 0xFF000000 | node.element().color();
                if (node.lit()) {                              // its Qi flows to the weapon
                    int from = Math.min(at, Math.round(middle()));
                    graphics.fill(from, up, Math.max(at, Math.round(middle())), up + 1, color & 0x80FFFFFF);
                }
                boolean hovered = over(node, context.mouseX(), context.mouseY());
                disc(graphics, at, up, size + 1, hovered ? UiTheme.HIGHLIGHT : front ? color : UiTheme.darken(color));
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

    /** The colour of the blade as it cools, the one to reach, and the steam that must not fill its gauge. */
    static final class Bath extends UiElement {
        private final Supplier<Quenching.View> view;
        private final FloatSupplier needle;

        Bath(Supplier<Quenching.View> view, FloatSupplier needle) {
            this.view = view;
            this.needle = needle;
            size(WIDTH, 38);
        }

        /** Hot on the left: the needle goes right while the blade cools. */
        private int at(float temperature) {
            return x() + Math.round((1 - Mth.clamp(temperature, 0, 1)) * width);
        }

        @Override
        public void render(UiContext context) {
            GuiGraphics graphics = context.graphics();
            Quenching.View bath = view.get();
            int top = y() + 3;
            int bottom = top + 16;
            for (int i = 0; i < width; i += 2) {
                graphics.fill(x() + i, top, x() + i + 2, bottom, UiTheme.darken(heat(1 - (float) i / width)));
            }
            graphics.fill(at(bath.target() + bath.half()), top - 2, at(bath.target() - bath.half()), bottom + 2, UiTheme.GOOD);
            graphics.fill(at(bath.target() + bath.half() / 2), top - 2, at(bath.target() - bath.half() / 2), bottom + 2, PERFECT);
            int now = at(needle.get());
            graphics.fill(now - 1, y(), now + 1, bottom + 3, bath.under() ? PERFECT : UiTheme.HIGHLIGHT);
            graphics.fill(x(), bottom + 6, x() + width, bottom + 12, UiTheme.FRAME);
            graphics.fill(x(), bottom + 6, x() + Math.round(width * Math.min(1, bath.steam())), bottom + 12, bath.steam() > 0.7f ? UiTheme.DANGER : 0xFFDCEAF2);
            time(graphics, x(), y() + height - 2, width, bath.left());
        }
    }
}
