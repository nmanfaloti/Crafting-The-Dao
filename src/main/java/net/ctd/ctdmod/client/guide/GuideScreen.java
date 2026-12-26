package net.ctd.ctdmod.client.guide;

import java.util.ArrayDeque;
import java.util.Deque;

import com.mojang.blaze3d.platform.InputConstants;

import net.ctd.ctdmod.client.ui.CTDScreen;
import net.ctd.ctdmod.client.ui.UiAnchor;
import net.ctd.ctdmod.client.ui.UiContainer;
import net.ctd.ctdmod.client.ui.UiElement;
import net.ctd.ctdmod.client.ui.UiTheme;
import net.ctd.ctdmod.client.ui.widget.UiButton;
import net.ctd.ctdmod.client.ui.widget.UiLabel;
import net.ctd.ctdmod.client.ui.widget.UiLink;
import net.ctd.ctdmod.client.ui.widget.UiPanel;
import net.ctd.ctdmod.client.ui.widget.UiScrollPanel;
import net.ctd.ctdmod.client.ui.widget.UiTextField;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.components.EditBox;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;

/** The guide of the formations: its contents on the left, the open page on the right. */
public class GuideScreen extends CTDScreen {
    private static final int MARGIN = 8;
    private static final int PADDING = 8;
    private static final int GAP = 8;
    private static final int MAX_WIDTH = 440;
    private static final int MAX_HEIGHT = 260;
    /** Share of the width for the contents. */
    private static final float CONTENTS_SHARE = 0.36f;
    private static final int LINE_GAP = 3;
    private static final int CHAPTER_GAP = 6;
    /** Room kept by a scroll panel for its bar. */
    private static final int SCROLLBAR_ROOM = 6;
    private static final String FOLDED_SIGN = "▶ ";
    private static final String UNFOLDED_SIGN = "▼ ";
    private static final int BACK_WIDTH = 50;
    private static final int BACK_HEIGHT = 14;
    private static final int SEARCH_HEIGHT = 14;
    private static final int SEARCH_MAX_LENGTH = 40;

    private final GuideContents contents;
    private final Deque<GuidePage> previous = new ArrayDeque<>();
    private GuidePage page;
    private final GuideSearch search = new GuideSearch();
    private EditBox searchBox;
    /** Kept when another page opens, so that it stays where it was scrolled. */
    private UiElement contentsPanel;

    private GuideScreen(GuideContents contents) {
        super(GuideWriter.text("title"));
        this.contents = contents;
        this.page = GuideBookmark.page().flatMap(contents::page).orElseGet(contents::firstPage);
    }

    /** Opens it at the last page that was read. */
    public static void open() {
        Minecraft minecraft = Minecraft.getInstance();
        minecraft.setScreen(new GuideScreen(GuideContents.of(minecraft.level.registryAccess())));
    }

    // LAYOUT

    private int innerWidth() {
        return Math.min(width - MARGIN * 2, MAX_WIDTH) - PADDING * 2;
    }

    private int innerHeight() {
        return Math.min(height - MARGIN * 2, MAX_HEIGHT) - PADDING * 2;
    }

    private int contentsWidth() {
        return Math.round(innerWidth() * CONTENTS_SHARE);
    }

    @Override
    protected void build() {
        contentsPanel = UiContainer.column(LINE_GAP, buildSearch(), buildContents());
        showPage();
    }

    private UiElement buildSearch() {
        String written = searchBox == null ? "" : searchBox.getValue();
        UiTextField field = new UiTextField(font, contentsWidth(), SEARCH_HEIGHT, GuideWriter.text("search"),
                SEARCH_MAX_LENGTH);
        searchBox = addWidget(field.box());
        searchBox.setValue(written);
        searchBox.setResponder(search::set);
        return field;
    }

    private UiScrollPanel buildContents() {
        int textWidth = contentsWidth() - SCROLLBAR_ROOM;
        UiScrollPanel panel = new UiScrollPanel(innerHeight() - SEARCH_HEIGHT - LINE_GAP, CHAPTER_GAP);
        for (GuideContents.Chapter chapter : contents.chapters()) {
            UiContainer list = UiContainer.column(LINE_GAP);
            for (GuidePage entry : chapter.pages()) {
                list.add(new UiLink(entry.title(), () -> open(entry))
                        .color(() -> entry.id().equals(page.id()) ? UiTheme.PROGRESS : UiTheme.TEXT)
                        .wrap(textWidth).visibleWhen(() -> search.finds(entry)));
            }
            panel.add(UiContainer.column(LINE_GAP,
                    new UiLink(() -> heading(chapter), () -> toggle(chapter))
                            .heading().color(UiTheme.TEXT_TITLE).wrap(textWidth),
                    list.visibleWhen(() -> isUnfolded(chapter))).visibleWhen(() -> search.findsIn(chapter)));
        }
        panel.add(UiLabel.of(GuideWriter.text("search.none")).color(UiTheme.TEXT_HINT).wrap(textWidth)
                .visibleWhen(() -> contents.chapters().stream().noneMatch(search::findsIn)));
        return panel;
    }

    /** What is searched is always shown. */
    private boolean isUnfolded(GuideContents.Chapter chapter) {
        return !search.isEmpty() || !GuideBookmark.isFolded(chapter);
    }

    private void toggle(GuideContents.Chapter chapter) {
        if (search.isEmpty()) {
            GuideBookmark.setFolded(chapter, !GuideBookmark.isFolded(chapter));
        }
    }

    private Component heading(GuideContents.Chapter chapter) {
        return Component.literal(isUnfolded(chapter) ? UNFOLDED_SIGN : FOLDED_SIGN)
                .append(chapter.title());
    }

    private void showPage() {
        GuideBookmark.set(page.id());
        int pageWidth = innerWidth() - contentsWidth() - GAP;
        int textWidth = pageWidth - SCROLLBAR_ROOM;
        UiScrollPanel text = new UiScrollPanel(innerHeight() - BACK_HEIGHT - LINE_GAP, LINE_GAP);
        page.write(new GuideWriter(text, textWidth, this::open));
        UiContainer header = UiContainer.row(GAP,
                UiLabel.of(page.title()).color(UiTheme.TEXT_TITLE).wrap(pageWidth - BACK_WIDTH - GAP),
                new UiButton(BACK_WIDTH, BACK_HEIGHT, GuideWriter.text("back"), this::goBack)
                        .enabledWhen(() -> !previous.isEmpty())).align(UiContainer.Align.CENTER);
        ui().clear();
        add(UiPanel.row(GAP, contentsPanel, UiContainer.column(LINE_GAP, header, text)), UiAnchor.CENTER, 0);
    }

    // NAVIGATION

    private void open(ResourceLocation id) {
        contents.page(id).ifPresent(this::open);
    }

    private void open(GuidePage next) {
        if (!next.id().equals(page.id())) {
            previous.push(page);
            turnTo(next);
        }
    }

    /** Also unfolds the chapter of the page, so that the contents show where it is. */
    private void turnTo(GuidePage next) {
        page = next;
        contents.chapters().stream().filter(chapter -> chapter.has(next))
                .forEach(chapter -> GuideBookmark.setFolded(chapter, false));
        showPage();
    }

    private void goBack() {
        turnTo(previous.pop());
    }

    @Override
    public boolean mouseClicked(double mouseX, double mouseY, int button) {
        if (!searchBox.isMouseOver(mouseX, mouseY)) {
            setFocused(null);
        }
        return super.mouseClicked(mouseX, mouseY, button);
    }

    /** While something is searched, the keys only write: the inventory key does not close the screen. */
    @Override
    public boolean keyPressed(int keyCode, int scanCode, int modifiers) {
        if (searchBox.isFocused() && keyCode != InputConstants.KEY_ESCAPE) {
            searchBox.keyPressed(keyCode, scanCode, modifiers);
            return true;
        }
        if (super.keyPressed(keyCode, scanCode, modifiers)) {
            return true;
        }
        if (minecraft.options.keyInventory.isActiveAndMatches(InputConstants.getKey(keyCode, scanCode))) {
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
