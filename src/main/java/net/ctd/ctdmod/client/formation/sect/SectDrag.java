package net.ctd.ctdmod.client.formation.sect;

import java.util.Optional;

import javax.annotation.Nullable;

import net.ctd.ctdmod.client.formation.sect.SectView.Block;
import net.ctd.ctdmod.client.ui.UiElement;
import net.ctd.ctdmod.client.ui.UiSkin;
import net.ctd.ctdmod.client.ui.UiTheme;
import net.ctd.ctdmod.client.ui.widget.UiScrollPanel;
import net.ctd.ctdmod.formation.sect.SectEdit;
import net.ctd.ctdmod.formation.sect.SectGroup;
import net.ctd.ctdmod.formation.sect.SectLine;
import net.ctd.ctdmod.network.SectEditPayload;
import net.minecraft.Util;
import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.core.GlobalPos;
import net.minecraft.network.chat.Component;
import net.minecraft.util.Mth;
import net.neoforged.neoforge.network.PacketDistributor;

/** What the player drags in the list with the mouse, and where it would go: a formation in a group, or a group. */
final class SectDrag {
    /** How far the mouse goes before what it holds follows it, in pixels. */
    private static final double START_DISTANCE = 4;
    /** How long to stay over a folded group for it to unfold, in milliseconds. */
    private static final long UNFOLD_TIME = 500;
    /** Height of the parts of the list that make it scroll, in pixels. */
    private static final int EDGE = 14;
    /** In pixels per second. */
    private static final double SCROLL_SPEED = 120;
    private static final double MILLIS_PER_SECOND = 1000;

    // How it looks
    private static final int PADDING = 3;
    private static final int MOUSE_GAP = 6;
    private static final int BACKGROUND = 0x90202A58;
    private static final int TEXT = 0xB0F2E6C9;
    private static final int TARGET = 0x407BE38F;
    private static final int PLACE_HEIGHT = 2;
    /** Over the texts and the frames of the screen. */
    private static final float DEPTH = 200;

    /** @param core of a formation, or nothing for a group */
    private record Held(Optional<GlobalPos> core, int group, Component name, double fromX, double fromY) {
    }

    private final SectView view;
    @Nullable
    private Held held;
    private boolean moving;
    /** The group under the mouse, and since when. */
    private Optional<Block> over = Optional.empty();
    private long overSince;
    private long updatedAt;
    /** What is left to scroll, less than a pixel. */
    private double scrollLeft;
    private int place;

    SectDrag(SectView view) {
        this.view = view;
    }

    // HOLDING

    void hold(SectLine line, double mouseX, double mouseY) {
        hold(new Held(Optional.of(line.core()), line.group(), line.name(), mouseX, mouseY));
    }

    /** The place of the formations in no group does not move, and the order is only clear when all the groups show. */
    void hold(SectGroup group, double mouseX, double mouseY) {
        if (group.id() != SectGroup.NONE && view.filter.isOff()) {
            hold(new Held(Optional.empty(), group.id(), Component.literal(group.name()), mouseX, mouseY));
        }
    }

    private void hold(Held taken) {
        held = taken;
        moving = false;
        over = Optional.empty();
        updatedAt = Util.getMillis();
    }

    /** Whether the mouse button is still down on something of the list, even if it did not move yet. */
    boolean isHolding() {
        return held != null;
    }

    boolean isMoving() {
        return held != null && moving;
    }

    void cancel() {
        held = null;
        moving = false;
    }

    private boolean isGone() {
        return held.core().isPresent() ? view.lineAt(held.core().get()).isEmpty()
                : view.groups().stream().noneMatch(group -> group.id() == held.group());
    }

    /** Follows the mouse, at each image. */
    void update(SectList list, double mouseX, double mouseY) {
        if (held == null) {
            return;
        }
        if (isGone()) {
            cancel();
            return;
        }
        moving |= Math.hypot(mouseX - held.fromX(), mouseY - held.fromY()) >= START_DISTANCE;
        long now = Util.getMillis();
        if (moving) {
            scroll(list.panel(), mouseX, mouseY, (now - updatedAt) / MILLIS_PER_SECOND);
            place = list.placeAt(mouseY);
            findGroup(list, mouseX, mouseY, now);
        }
        updatedAt = now;
    }

    private void scroll(UiScrollPanel panel, double mouseX, double mouseY, double seconds) {
        if (mouseX < panel.x() || mouseX >= panel.x() + panel.width()) {
            return;
        }
        int way = mouseY < panel.y() + EDGE ? -1 : mouseY >= panel.y() + panel.height() - EDGE ? 1 : 0;
        scrollLeft = way == 0 ? 0 : scrollLeft + way * SCROLL_SPEED * seconds;
        int pixels = (int) scrollLeft;
        scrollLeft -= pixels;
        panel.scrollBy(pixels);
    }

    private void findGroup(SectList list, double mouseX, double mouseY, long now) {
        Optional<Block> found = list.blockAt(mouseX, mouseY);
        if (!found.map(block -> block.group().id()).equals(over.map(block -> block.group().id()))) {
            overSince = now;
        }
        over = found;
        if (held.core().isPresent() && found.filter(Block::isFolded).isPresent() && now - overSince >= UNFOLD_TIME) {
            view.unfold(found.get().group().id());
        }
    }

    /** The mouse let it go. Returns whether something was dragged. */
    boolean release(SectList list, double mouseX, double mouseY) {
        if (held == null) {
            return false;
        }
        update(list, mouseX, mouseY);
        boolean dropped = isMoving();
        if (dropped && over.isPresent()) {
            drop(over.get().group().id());
        }
        cancel();
        return dropped;
    }

    private void drop(int group) {
        if (held.core().isPresent()) {
            if (group != held.group()) {
                send(SectEdit.PUT_IN_GROUP, SectEdit.Args.of(held.core().get(), group));
            }
            return;
        }
        int before = view.groups().stream().map(SectGroup::id).toList().indexOf(held.group());
        // Once it is taken out, those after it come one place earlier
        int after = place > before ? place - 1 : place;
        if (after != before) {
            send(SectEdit.MOVE_GROUP, SectEdit.Args.moving(held.group(), after));
        }
    }

    private static void send(SectEdit edit, SectEdit.Args args) {
        PacketDistributor.sendToServer(new SectEditPayload(edit, args));
    }

    // DRAWING

    void render(GuiGraphics graphics, Font font, SectList list, int mouseX, int mouseY) {
        if (!isMoving()) {
            return;
        }
        UiScrollPanel panel = list.panel();
        graphics.pose().pushPose();
        graphics.pose().translate(0, 0, DEPTH);
        graphics.enableScissor(panel.x(), panel.y() - PLACE_HEIGHT, panel.x() + panel.width(),
                panel.y() + panel.height() + PLACE_HEIGHT);
        if (over.isPresent() && held.core().isPresent()) {
            list.elementOf(over.get().group().id()).ifPresent(element -> light(graphics, element));
        } else if (over.isPresent()) {
            int y = Mth.clamp(list.lineAt(place), panel.y(), panel.y() + panel.height() - PLACE_HEIGHT);
            graphics.fill(panel.x(), y, panel.x() + panel.width(), y + PLACE_HEIGHT, UiTheme.GOOD_TEXT);
        }
        graphics.disableScissor();
        Component name = UiSkin.noteDePage(held.name());
        int x = mouseX + MOUSE_GAP;
        int y = mouseY - UiTheme.LINE_HEIGHT / 2;
        UiTheme.drawFrame(graphics, x - PADDING, y - PADDING, font.width(name) + PADDING * 2,
                UiTheme.LINE_HEIGHT + PADDING * 2, UiTheme.BORDER_FAINT, BACKGROUND);
        graphics.drawString(font, name, x, y, TEXT, false);
        graphics.pose().popPose();
    }

    private static void light(GuiGraphics graphics, UiElement element) {
        UiTheme.drawFrame(graphics, element.x(), element.y(), element.width(), element.height(), UiTheme.GOOD_TEXT,
                TARGET);
    }
}
