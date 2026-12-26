package net.ctd.ctdmod.client.formation;

import java.util.List;
import java.util.Optional;
import java.util.function.Predicate;
import java.util.function.Supplier;
import java.util.stream.Stream;

import net.ctd.ctdmod.client.render.formation.FormationPreview;
import net.ctd.ctdmod.client.ui.CTDMenuScreen;
import net.ctd.ctdmod.client.ui.UiAnchor;
import net.ctd.ctdmod.client.ui.UiContainer;
import net.ctd.ctdmod.client.ui.UiElement;
import net.ctd.ctdmod.client.ui.UiPerTick;
import net.ctd.ctdmod.client.ui.UiTheme;
import net.ctd.ctdmod.client.ui.widget.UiButton;
import net.ctd.ctdmod.client.ui.widget.UiLabel;
import net.ctd.ctdmod.client.ui.widget.UiLive;
import net.ctd.ctdmod.client.ui.widget.UiPanel;
import net.ctd.ctdmod.client.ui.widget.UiScrollPanel;
import net.ctd.ctdmod.formation.CenterAction;
import net.ctd.ctdmod.formation.FormationAction;
import net.ctd.ctdmod.formation.FormationMask;
import net.ctd.ctdmod.formation.FormationRunner;
import net.ctd.ctdmod.formation.breach.BreachRules;
import net.ctd.ctdmod.menu.FormationMenu;
import net.ctd.ctdmod.network.FormationActionPayload;
import net.minecraft.network.chat.Component;
import net.minecraft.world.entity.player.Inventory;
import net.neoforged.neoforge.network.PacketDistributor;

/**
 * Screen of a formation: what it does now and its buttons on the left, the guests of its owner and its journal on the
 * right.
 */
public class FormationScreen extends CTDMenuScreen<FormationMenu> {
    private static final int MARGIN = 8;
    private static final int PADDING = 8;
    private static final int GAP = 10;
    private static final int MAX_WIDTH = 420;
    private static final int MAX_HEIGHT = 250;
    /** Share of the width for the left part. */
    private static final float LEFT_SHARE = 0.55f;
    private static final int LINE_GAP = 3;
    private static final int BUTTON_HEIGHT = 16;
    private static final int ROW_HEIGHT = BUTTON_HEIGHT + LINE_GAP;
    private static final int BUTTON_ROWS = 2;
    /** What a running formation can add: its fusion, and the order, setting and action of its effect. */
    private static final int MOST_EXTRA_ROWS = 4;
    /** Title and state. */
    private static final int HEADER_HEIGHT = 24;
    /** Room kept under the buttons for what the player was told last. */
    private static final int NOTICE_HEIGHT = 20;
    /** Room kept by a scroll panel for its bar. */
    private static final int SCROLLBAR_ROOM = 6;
    private static final int TITLE_HEIGHT = 9;

    // What the effect lets the owner do
    private final Supplier<Optional<CenterAction>> centerAction =
            new UiPerTick<>(() -> menu.formation().flatMap(FormationRunner::centerAction));
    private final Supplier<Optional<CenterAction>> setting =
            new UiPerTick<>(() -> menu.formation().flatMap(FormationRunner::setting));
    private final Supplier<Optional<CenterAction>> order =
            new UiPerTick<>(() -> menu.formation().flatMap(FormationRunner::order));
    private final UiPerTick<Optional<CenterAction>> fusion =
            new UiPerTick<>(() -> menu.formation().flatMap(formation -> formation.fusion().setting()));
    private final Supplier<Optional<CenterAction>> fusionPower =
            new UiPerTick<>(() -> menu.formation().flatMap(formation -> formation.fusion().powerAction()));

    public FormationScreen(FormationMenu menu, Inventory inventory, Component title) {
        super(menu, title);
    }

    static Component text(String key, Object... args) {
        return Component.translatable("gui.ctdmod.formation." + key, args);
    }

    private boolean is(Predicate<FormationRunner> condition) {
        return menu.formation().filter(condition).isPresent();
    }

    private boolean isOwner() {
        return is(formation -> formation.canBeUsedBy(minecraft.player));
    }

    private boolean isActive() {
        return is(FormationRunner::isActive);
    }

    private boolean isBreached() {
        return is(FormationRunner::isBreached);
    }

    // LAYOUT

    @Override
    protected void build() {
        int innerWidth = Math.min(width - MARGIN * 2, MAX_WIDTH) - PADDING * 2;
        int innerHeight = Math.min(height - MARGIN * 2, MAX_HEIGHT) - PADDING * 2;
        int leftWidth = Math.round((innerWidth - GAP) * LEFT_SHARE);
        int rightWidth = innerWidth - GAP - leftWidth;
        add(UiPanel.row(GAP, buildLeft(leftWidth, innerHeight), buildRight(rightWidth, innerHeight)),
                UiAnchor.CENTER, 0);
    }

    private UiElement buildLeft(int width, int height) {
        int infoHeight = height - HEADER_HEIGHT - BUTTON_ROWS * ROW_HEIGHT - NOTICE_HEIGHT - LINE_GAP * 2;
        UiContainer left = UiContainer.column(LINE_GAP,
                UiContainer.column(LINE_GAP, UiLabel.of(title).color(UiTheme.TEXT_TITLE).wrap(width),
                        UiLabel.of(this::state).color(this::stateColor)));
        for (int i = 0; i <= MOST_EXTRA_ROWS; i++) {
            int extra = i;
            left.add(buildInfo(width, infoHeight - ROW_HEIGHT * extra).visibleWhen(() -> extraRows() == extra));
        }
        return left.add(buildButtons(width))
                .add(new UiLive<>(this::remark, remark -> UiLabel.of(remark).color(UiTheme.WARNING).wrap(width))
                        .visibleWhen(() -> !remark().getString().isEmpty()));
    }

    private UiElement buildInfo(int width, int height) {
        return new UiScrollPanel(height, LINE_GAP, FormationInfo.of(menu, width - SCROLLBAR_ROOM, this::onClose));
    }

    private Component state() {
        if (menu.status().paused()) {
            return text("paused");
        }
        if (isBreached()) {
            return text("breached", menu.formation().map(FormationRunner::breachedSeconds).orElse(0));
        }
        return text(isActive() ? "active" : "off");
    }

    private int stateColor() {
        return isBreached() ? UiTheme.DANGER_TEXT
                : isActive() && !menu.status().paused() ? UiTheme.GOOD_TEXT : UiTheme.TEXT_HINT;
    }

    /** What the player was told last, or else what keeps the formation from starting. */
    private Component remark() {
        Component notice = menu.status().notice();
        return notice.getString().isEmpty() ? menu.status().problem().orElse(Component.empty()) : notice;
    }

    // BUTTONS

    private UiElement buildButtons(int width) {
        int buttonWidth = (width - LINE_GAP) / 2;
        boolean keepsPlan = is(FormationRunner::keepsPlan);
        int topWidth = keepsPlan ? (width - LINE_GAP * 2) / 3 : buttonWidth;
        UiButton toggle = button(topWidth, () -> text(isActive() ? "turn_off" : "turn_on"), FormationAction.TOGGLE);
        toggle.enabledWhen(() -> !isBreached());
        UiButton crystals = button(topWidth, () -> text("crystals"), FormationAction.TAKE_CRYSTALS);
        crystals.enabledWhen(() -> is(FormationRunner::hasCrystals)).tooltip(text("crystals.tip"));
        UiButton plan = button(topWidth, () -> text("plan"), FormationAction.TAKE_PLAN);
        plan.enabledWhen(() -> is(FormationRunner::canTakePlan)).tooltip(text("plan.tip"));
        UiButton mask = button(buttonWidth, () -> text(isMasked() ? "show" : "mask"), FormationAction.MASK);
        mask.tooltip(text("mask.tip"));
        UiButton alerts = button(buttonWidth, () -> text(menu.status().alerts() ? "alerts.on" : "alerts.off"),
                FormationAction.ALERTS);
        alerts.tooltip(text("alerts.tip"));
        UiButton effect = button(width, () -> centerAction.get().map(CenterAction::name).orElse(Component.empty()),
                FormationAction.EFFECT);
        effect.tooltip(() -> centerAction.get().map(action -> List.of(action.description())).orElse(List.of()));
        effect.visibleWhen(this::canAct);
        UiButton orders = button(width, () -> order.get().map(CenterAction::name).orElse(Component.empty()),
                FormationAction.ORDER);
        orders.tooltip(() -> order.get().map(given -> List.of(given.description())).orElse(List.of()));
        orders.visibleWhen(this::canOrder);
        UiButton settings = button(width, () -> setting.get().map(CenterAction::name).orElse(Component.empty()),
                FormationAction.SETTING);
        settings.tooltip(() -> setting.get().map(choice -> List.of(choice.description())).orElse(List.of()));
        settings.visibleWhen(this::canSet);
        UiButton fusions = button(width, () -> fusion.get().map(CenterAction::name).orElse(Component.empty()),
                FormationAction.FUSION);
        fusions.tooltip(() -> fusion.get().map(choice -> List.of(choice.description())).orElse(List.of()));
        fusions.visibleWhen(this::canMerge);
        UiButton powers = button(width, () -> fusionPower.get().map(CenterAction::name).orElse(Component.empty()),
                FormationAction.FUSION_POWER);
        powers.tooltip(() -> fusionPower.get().map(action -> List.of(action.description())).orElse(List.of()));
        powers.visibleWhen(this::canUsePower);
        UiButton preview = new UiButton(buttonWidth, BUTTON_HEIGHT,
                () -> text(FormationPreview.isShown(menu.core()) ? "preview.hide" : "preview"), this::togglePreview);
        preview.tooltip(text("preview.tip"));
        UiButton corners = button(buttonWidth, () -> text("corners"), FormationAction.PLACE_CORNERS);
        corners.tooltip(text("corners.tip"));
        UiContainer build = UiContainer.row(LINE_GAP, preview, corners).visibleWhen(this::canPreview);
        UiButton repair = button(width, () -> text("repair"), FormationAction.REPAIR);
        repair.tooltip(text("repair.tip", Math.round(BreachRules.of(minecraft.level).repairQi() * 100)));
        repair.visibleWhen(this::canRepair);
        UiContainer top = UiContainer.row(LINE_GAP, toggle, crystals);
        if (keepsPlan) {
            top.add(plan);
        }
        return UiContainer.column(LINE_GAP, top,
                UiContainer.row(LINE_GAP, mask, alerts), build, fusions, powers, orders, settings, effect,
                repair);
    }

    /** A formation lacks corners, runs or is breached: only the buttons of its effect can be there together. */
    private int extraRows() {
        return (int) Stream.of(canPreview(), canMerge(), canUsePower(), canOrder(), canSet(), canAct(),
                canRepair())
                .filter(shown -> shown).count();
    }

    private boolean canSet() {
        return isOwner() && setting.get().isPresent();
    }

    private boolean canMerge() {
        return isOwner() && fusion.get().isPresent();
    }

    private boolean canUsePower() {
        return isOwner() && fusionPower.get().isPresent();
    }

    private boolean canOrder() {
        return isOwner() && order.get().isPresent();
    }

    private boolean canRepair() {
        return isOwner() && isBreached();
    }

    private boolean canPreview() {
        return isOwner() && is(formation -> formation.missingShape().isPresent());
    }

    private boolean canAct() {
        return isOwner() && centerAction.get().isPresent();
    }

    /** A button that the player only sees if they may use it. */
    private UiButton button(int width, Supplier<Component> label, FormationAction action) {
        return new UiButton(width, BUTTON_HEIGHT, label,
                () -> PacketDistributor.sendToServer(new FormationActionPayload(menu.containerId, action)))
                .visibleWhen(() -> is(formation -> action.isAllowed(formation, minecraft.player)));
    }

    private boolean isMasked() {
        return is(formation -> FormationMask.isMasked(formation, minecraft.player));
    }

    private void togglePreview() {
        FormationPreview.toggle(minecraft.level, menu.core());
        onClose();
    }

    // GUESTS AND JOURNAL

    private UiElement buildRight(int width, int height) {
        GuestPanel guests = new GuestPanel(menu, font, width);
        addField(guests.nameField(), guests::addWritten);
        int guestsHeight = (height - GAP) / 2;
        int listHeight = guestsHeight - TITLE_HEIGHT - GuestPanel.FIELD_HEIGHT - LINE_GAP * 2;
        UiElement journal = buildJournal(width, height - guestsHeight - GAP);
        UiElement longJournal = buildJournal(width, height);
        return UiContainer.column(GAP, guests.build(listHeight).visibleWhen(this::isOwner),
                journal.visibleWhen(this::isOwner), longJournal.visibleWhen(() -> !isOwner()));
    }

    private UiElement buildJournal(int width, int height) {
        return UiContainer.column(LINE_GAP, UiLabel.of(text("journal")).color(UiTheme.TEXT_TITLE),
                new UiScrollPanel(height - TITLE_HEIGHT - LINE_GAP, LINE_GAP,
                        new UiLive<>(() -> menu.status().events(), events -> JournalView.of(events,
                                width - SCROLLBAR_ROOM))));
    }
}
