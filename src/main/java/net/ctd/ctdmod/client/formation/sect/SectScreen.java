package net.ctd.ctdmod.client.formation.sect;

import java.util.List;
import java.util.Optional;
import java.util.OptionalInt;

import javax.annotation.Nullable;

import com.mojang.blaze3d.platform.InputConstants;

import net.ctd.ctdmod.client.formation.FormationKeys;
import net.ctd.ctdmod.client.formation.sect.SectView.Choice;
import net.ctd.ctdmod.client.ui.CTDScreen;
import net.ctd.ctdmod.client.ui.UiAnchor;
import net.ctd.ctdmod.client.ui.UiContainer;
import net.ctd.ctdmod.client.ui.UiElement;
import net.ctd.ctdmod.client.ui.UiTheme;
import net.ctd.ctdmod.client.ui.widget.UiButton;
import net.ctd.ctdmod.client.ui.widget.UiLabel;
import net.ctd.ctdmod.client.ui.widget.UiLive;
import net.ctd.ctdmod.client.ui.widget.UiPanel;
import net.ctd.ctdmod.client.ui.widget.UiTextField;
import net.ctd.ctdmod.formation.FormationAction;
import net.ctd.ctdmod.formation.sect.SectEdit;
import net.ctd.ctdmod.formation.sect.SectGroup;
import net.ctd.ctdmod.formation.sect.SectLine;
import net.ctd.ctdmod.network.SectActionPayload;
import net.ctd.ctdmod.network.SectDetailPayload;
import net.ctd.ctdmod.network.SectEditPayload;
import net.ctd.ctdmod.network.SectPayload;
import net.ctd.ctdmod.network.SectRequestPayload;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.components.EditBox;
import net.minecraft.core.GlobalPos;
import net.minecraft.network.chat.Component;
import net.neoforged.neoforge.network.PacketDistributor;

/**
 * All the formations of the player: the list sorted in groups on the left, what they chose in it on the right. The
 * server sends the list while it is open.
 */
public class SectScreen extends CTDScreen {
    private static final int MARGIN = 8;
    private static final int PADDING = 8;
    private static final int MAX_WIDTH = 460;
    private static final int MAX_HEIGHT = 260;
    private static final int GAP = 5;
    private static final int COLUMN_GAP = 10;
    private static final int BUTTON_GAP = 3;
    private static final int BUTTON_HEIGHT = 14;
    private static final int TOOL_WIDTH = 88;
    private static final int TITLE_HEIGHT = 9;
    private static final int MAX_SEARCH_LENGTH = 40;
    /** Room under the list for why something was not done. */
    private static final int NOTICE_HEIGHT = 20;
    /** Share of the width for the list. */
    private static final float LIST_SHARE = 0.52f;
    /** On a narrower screen, what is chosen takes the place of the list. */
    private static final int MIN_WIDTH_FOR_BOTH = 370;
    /** Ticks between two times the list is asked again. */
    private static final int REFRESH_INTERVAL = 20;

    private final SectView view = new SectView();
    private final SectDrag drag = new SectDrag(view);
    private Component notice = Component.empty();
    private boolean opened = true;
    private int untilRefresh;
    /** What was asked for last, to ask at once when the player chooses something else. */
    private Optional<GlobalPos> asked = Optional.empty();
    /** The highest group there was when a new one was asked for. */
    private OptionalInt groupBefore = OptionalInt.empty();
    @Nullable
    private EditBox searchBox;
    /** Whether there is room for the list and what is chosen in it. */
    private boolean both;
    private SectName name;
    private SectList list;
    private FormationDetail formationDetail;

    public SectScreen() {
        super(text("title"));
    }

    static Component text(String key, Object... args) {
        return SectEdit.text(key, args);
    }

    // THE SERVER

    /** What the server sent. */
    public static void handle(SectPayload payload) {
        if (Minecraft.getInstance().screen instanceof SectScreen screen) {
            screen.view.update(payload.lines(), payload.groups());
            payload.notice().ifPresent(told -> screen.notice = told);
            screen.chooseNewGroup();
        }
    }

    public static void handle(SectDetailPayload payload) {
        if (Minecraft.getInstance().screen instanceof SectScreen screen) {
            screen.view.update(payload);
        }
    }

    static void send(SectEdit edit, SectEdit.Args args) {
        clearNotice();
        PacketDistributor.sendToServer(new SectEditPayload(edit, args));
    }

    static void act(SectLine line, FormationAction action) {
        clearNotice();
        PacketDistributor.sendToServer(new SectActionPayload(line.core(), action));
    }

    private static void clearNotice() {
        if (Minecraft.getInstance().screen instanceof SectScreen screen) {
            screen.notice = Component.empty();
        }
    }

    @Override
    public void tick() {
        Optional<GlobalPos> chosen = view.choice().flatMap(Choice::core);
        if (--untilRefresh <= 0 || !chosen.equals(asked)) {
            if (!chosen.equals(asked)) {
                formationDetail.reset();
            }
            untilRefresh = REFRESH_INTERVAL;
            asked = chosen;
            PacketDistributor.sendToServer(new SectRequestPayload(opened, chosen));
            opened = false;
            if (SectFilter.followsPlayer()) {
                view.sort();
            }
        }
    }

    private void addGroup() {
        groupBefore = OptionalInt.of(highestGroup());
        send(SectEdit.NEW_GROUP, SectEdit.Args.of(SectGroup.NONE,
                text("group.new_name", view.groups().size() + 1).getString()));
    }

    private int highestGroup() {
        return view.groups().stream().mapToInt(SectGroup::id).max().orElse(SectGroup.NONE);
    }

    /** The group that was just made is chosen, ready to be named. */
    private void chooseNewGroup() {
        int highest = highestGroup();
        if (groupBefore.isPresent() && highest > groupBefore.getAsInt()) {
            groupBefore = OptionalInt.empty();
            view.groups().stream().filter(group -> group.id() == highest).findFirst()
                    .ifPresent(group -> view.choose(Choice.of(group)));
            name.follow();
            setFocused(name.box());
            name.box().moveCursorToEnd(false);
            name.box().setHighlightPos(0);
        }
    }

    // LAYOUT

    @Override
    protected void build() {
        int innerWidth = Math.min(width - MARGIN * 2, MAX_WIDTH) - PADDING * 2;
        int innerHeight = Math.min(height - MARGIN * 2, MAX_HEIGHT) - PADDING * 2;
        both = innerWidth >= MIN_WIDTH_FOR_BOTH;
        int toolsHeight = both ? BUTTON_HEIGHT : BUTTON_HEIGHT * 2 + BUTTON_GAP;
        int bodyHeight = innerHeight - TITLE_HEIGHT - toolsHeight - NOTICE_HEIGHT - GAP * 3;
        int listWidth = both ? Math.round((innerWidth - COLUMN_GAP) * LIST_SHARE) : innerWidth;
        int detailWidth = both ? innerWidth - COLUMN_GAP - listWidth : innerWidth;
        list = new SectList(view, drag, font, listWidth, bodyHeight);
        UiElement body = both
                ? UiContainer.row(COLUMN_GAP, list.panel(), buildDetail(detailWidth, bodyHeight))
                : UiContainer.column(0, UiContainer.column(0, list.panel()).visibleWhen(this::showsList),
                        UiContainer.column(GAP, new UiButton(TOOL_WIDTH, BUTTON_HEIGHT, text("back"),
                                view::chooseNothing), buildDetail(detailWidth, bodyHeight + toolsHeight - BUTTON_HEIGHT))
                                .visibleWhen(() -> !showsList()));
        add(UiPanel.column(GAP,
                UiLabel.of(() -> text("title.count", view.lines().size())).color(UiTheme.TEXT_TITLE),
                buildTools(innerWidth, both).visibleWhen(this::showsList), body,
                UiLabel.of(() -> notice).color(UiTheme.WARNING).wrap(innerWidth)), UiAnchor.CENTER, 0);
        name.follow();
    }

    /** On a narrow screen, what is chosen takes the place of the list and of its tools. */
    private boolean showsList() {
        return both || view.choice().isEmpty() || drag.isHolding();
    }

    /** @param inOneRow whether there is room for the search beside the buttons */
    private UiElement buildTools(int width, boolean inOneRow) {
        String written = searchBox == null ? "" : searchBox.getValue();
        int toolWidth = inOneRow ? TOOL_WIDTH : (width - BUTTON_GAP * 2) / 3;
        UiTextField search = new UiTextField(font, inOneRow ? width - (toolWidth + BUTTON_GAP) * 3 : width,
                BUTTON_HEIGHT, text("search"), MAX_SEARCH_LENGTH);
        searchBox = addWidget(search.box());
        searchBox.setValue(written);
        searchBox.setResponder(searched -> {
            view.filter.search(searched);
            view.sort();
        });
        UiContainer buttons = UiContainer.row(BUTTON_GAP,
                new UiButton(toolWidth, BUTTON_HEIGHT, SectFilter::kindName, () -> {
                    SectFilter.nextKind();
                    view.sort();
                }).tooltip(text("filter.tip")),
                new UiButton(toolWidth, BUTTON_HEIGHT, SectFilter::orderName, () -> {
                    SectFilter.nextOrder();
                    view.sort();
                }).tooltip(text("order.tip")),
                new UiButton(toolWidth, BUTTON_HEIGHT, text("group.new"), this::addGroup)
                        .enabledWhen(() -> view.isKnown() && view.groups().size() < SectEdit.MAX_GROUPS)
                        .tooltip(text("group.new.tip", SectEdit.MAX_GROUPS)));
        return (inOneRow ? UiContainer.row(BUTTON_GAP) : UiContainer.column(BUTTON_GAP)).add(search, buttons)
                .batched();
    }

    private UiElement buildDetail(int width, int height) {
        String written = name == null ? "" : name.box().getValue();
        SectName before = name;
        name = new SectName(view, font, width);
        addWidget(name.box());
        if (before != null) {
            name.follow();
            name.box().setValue(written);
        }
        formationDetail = new FormationDetail(view, width);
        UiElement formation = formationDetail.build(height - SectName.HEIGHT - GAP);
        return UiContainer.column(GAP, name.element(),
                formation.visibleWhen(() -> view.chosenLine().isPresent()),
                new UiLive<>(() -> view.chosenGroup().map(group -> new GroupShown(group, view.lines())),
                        shown -> shown.map(one -> GroupDetail.of(one.group(), view, width))
                                .orElseGet(UiContainer.column(0)::add))
                        .visibleWhen(() -> view.chosenGroup().isPresent()),
                UiLabel.of(text("choose")).color(UiTheme.TEXT_HINT).wrap(width)
                        .visibleWhen(() -> view.isKnown() && view.choice().isEmpty()));
    }

    /** What the detail of a group is made from. */
    private record GroupShown(SectGroup group, List<SectLine> lines) {
    }

    @Override
    public void render(GuiGraphics graphics, int mouseX, int mouseY, float partialTick) {
        name.follow();
        searchBox.visible = showsList();
        drag.update(list, mouseX, mouseY);
        super.render(graphics, mouseX, mouseY, partialTick);
        drag.render(graphics, font, list, mouseX, mouseY);
    }

    // INPUT

    @Override
    public boolean mouseClicked(double mouseX, double mouseY, int button) {
        if (!searchBox.isMouseOver(mouseX, mouseY) && !name.box().isMouseOver(mouseX, mouseY)) {
            setFocused(null);
        }
        return super.mouseClicked(mouseX, mouseY, button);
    }

    @Override
    public boolean mouseReleased(double mouseX, double mouseY, int button) {
        boolean dropped = button == InputConstants.MOUSE_BUTTON_LEFT && drag.release(list, mouseX, mouseY);
        return super.mouseReleased(mouseX, mouseY, button) || dropped;
    }

    /** While something is written, the keys only write: they do not close the screen. */
    @Override
    public boolean keyPressed(int keyCode, int scanCode, int modifiers) {
        if (keyCode == InputConstants.KEY_ESCAPE && drag.isMoving()) {
            drag.cancel();
            return true;
        }
        if (getFocused() instanceof EditBox box && box.isFocused() && keyCode != InputConstants.KEY_ESCAPE) {
            if (box == name.box() && (keyCode == InputConstants.KEY_RETURN
                    || keyCode == InputConstants.KEY_NUMPADENTER)) {
                name.apply();
            } else {
                box.keyPressed(keyCode, scanCode, modifiers);
            }
            return true;
        }
        if (super.keyPressed(keyCode, scanCode, modifiers)) {
            return true;
        }
        InputConstants.Key key = InputConstants.getKey(keyCode, scanCode);
        if (minecraft.options.keyInventory.isActiveAndMatches(key) || FormationKeys.SECT.getKey().equals(key)) {
            onClose();
            return true;
        }
        return false;
    }

    @Override
    public boolean isPauseScreen() {
        return false;
    }
}
