package net.ctd.ctdmod.client.formation.sect;

import java.util.List;
import java.util.Optional;
import java.util.OptionalInt;

import javax.annotation.Nullable;

import net.ctd.ctdmod.client.formation.sect.SectView.Choice;
import net.ctd.ctdmod.client.page.Page;
import net.ctd.ctdmod.client.ui.UiContainer;
import net.ctd.ctdmod.client.ui.UiElement;
import net.ctd.ctdmod.client.ui.widget.UiLive;
import net.ctd.ctdmod.client.ui.widget.UiTextField;
import net.ctd.ctdmod.formation.sect.SectEdit;
import net.ctd.ctdmod.formation.sect.SectGroup;
import net.ctd.ctdmod.formation.sect.SectLine;
import net.ctd.ctdmod.network.SectDetailPayload;
import net.ctd.ctdmod.network.SectPayload;
import net.ctd.ctdmod.network.SectRequestPayload;
import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.components.EditBox;
import net.minecraft.core.GlobalPos;
import net.minecraft.network.chat.Component;
import net.neoforged.neoforge.network.PacketDistributor;

/** All the formations of the player: the list sorted in groups on the left, what they chose in it on the right. */
final class FormationsTab implements SectTab {
    private static final int GAP = SectColumns.GAP;
    private static final int BUTTON_GAP = 3;
    private static final int TOOL_WIDTH = 88;
    private static final int TOOLS = 3;
    private static final int MAX_SEARCH_LENGTH = 40;
    /** Ticks between two times the list is asked again. */
    private static final int REFRESH_INTERVAL = 20;

    private final SectView view = new SectView();
    private final SectDrag drag = new SectDrag(view);
    private boolean opened = true;
    private int untilRefresh;
    /** What was asked for last, to ask at once when the player chooses something else. */
    private Optional<GlobalPos> asked = Optional.empty();
    /** The highest group there was when a new one was asked for. */
    private OptionalInt groupBefore = OptionalInt.empty();
    @Nullable
    private EditBox searchBox;
    private SectColumns columns;
    private SectName name;
    private SectList list;
    private FormationDetail formationDetail;

    @Override
    public Component name() {
        return SectScreen.text("tab.formations");
    }

    @Override
    public int count() {
        return view.lines().size();
    }

    // THE SERVER

    void update(SectPayload payload) {
        view.update(payload.lines(), payload.groups());
        chooseNewGroup();
    }

    void update(SectDetailPayload payload) {
        view.update(payload);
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
        SectScreen.send(SectEdit.NEW_GROUP, SectEdit.Args.of(SectGroup.NONE,
                SectScreen.text("group.new_name", view.groups().size() + 1).getString()));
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
            name.write();
        }
    }

    // LAYOUT

    @Override
    public UiElement build(Font font, int width, int height, Fields fields) {
        columns = SectColumns.of(width);
        int toolsHeight = columns.both() ? Page.BUTTON_HEIGHT : Page.BUTTON_HEIGHT * 2 + BUTTON_GAP;
        int bodyHeight = height - toolsHeight - GAP;
        list = new SectList(view, drag, font, columns.listWidth(), bodyHeight);
        UiElement tools = buildTools(font, width, fields);
        // Without the list, its tools do not show either
        UiElement detail = buildDetail(font, columns.detailWidth(),
                columns.both() ? bodyHeight : columns.detailHeight(height), fields);
        name.follow();
        return UiContainer.column(GAP, tools.visibleWhen(this::showsList),
                columns.arrange(list.panel(), detail, this::showsList, view::chooseNothing));
    }

    /** On a narrow screen, what is chosen takes the place of the list and of its tools. */
    private boolean showsList() {
        return columns.both() || view.choice().isEmpty() || drag.isHolding();
    }

    private UiElement buildTools(Font font, int width, Fields fields) {
        String written = searchBox == null ? "" : searchBox.getValue();
        boolean inOneRow = columns.both();
        int toolWidth = inOneRow ? TOOL_WIDTH : (width - BUTTON_GAP * (TOOLS - 1)) / TOOLS;
        UiTextField search = Page.field(font, inOneRow ? width - (toolWidth + BUTTON_GAP) * TOOLS : width,
                SectScreen.text("search"), MAX_SEARCH_LENGTH);
        searchBox = search.box();
        fields.add(searchBox);
        searchBox.setValue(written);
        searchBox.setResponder(searched -> {
            view.filter.search(searched);
            view.sort();
        });
        UiContainer buttons = UiContainer.row(BUTTON_GAP,
                Page.button(toolWidth, SectFilter::kindName, () -> {
                    SectFilter.nextKind();
                    view.sort();
                }).tooltip(SectScreen.text("filter.tip")),
                Page.button(toolWidth, SectFilter::orderName, () -> {
                    SectFilter.nextOrder();
                    view.sort();
                }).tooltip(SectScreen.text("order.tip")),
                Page.button(toolWidth, SectScreen.text("group.new"), this::addGroup)
                        .enabledWhen(() -> view.isKnown() && view.groups().size() < SectEdit.MAX_GROUPS)
                        .tooltip(SectScreen.text("group.new.tip", SectEdit.MAX_GROUPS)));
        return (inOneRow ? UiContainer.row(BUTTON_GAP) : UiContainer.column(BUTTON_GAP)).add(search, buttons)
                .batched();
    }

    private UiElement buildDetail(Font font, int width, int height, Fields fields) {
        name = new SectName(view, font, width, fields, name);
        formationDetail = new FormationDetail(view, width);
        UiElement formation = formationDetail.build(height - SectName.HEIGHT - GAP);
        return UiContainer.column(GAP, name.element(),
                formation.visibleWhen(() -> view.chosenLine().isPresent()),
                new UiLive<>(() -> view.chosenGroup().map(group -> new GroupShown(group, view.lines())),
                        shown -> shown.map(one -> GroupDetail.of(one.group(), view, width))
                                .orElseGet(UiContainer.column(0)::add))
                        .visibleWhen(() -> view.chosenGroup().isPresent()),
                Page.hint(SectScreen.text("choose")).wrap(width)
                        .visibleWhen(() -> view.isKnown() && view.choice().isEmpty()));
    }

    /** What the detail of a group is made from. */
    private record GroupShown(SectGroup group, List<SectLine> lines) {
    }

    @Override
    public void update(int mouseX, int mouseY) {
        name.follow();
        searchBox.visible = showsList();
        drag.update(list, mouseX, mouseY);
    }

    @Override
    public void renderOver(GuiGraphics graphics, Font font, int mouseX, int mouseY) {
        drag.render(graphics, font, list, mouseX, mouseY);
    }

    // INPUT

    @Override
    public void enter(EditBox box) {
        if (box == name.box()) {
            name.apply();
        }
    }

    @Override
    public boolean cancel() {
        if (drag.isMoving()) {
            drag.cancel();
            return true;
        }
        return name.cancel();
    }

    @Override
    public boolean release(double mouseX, double mouseY) {
        return drag.release(list, mouseX, mouseY);
    }
}
