package net.ctd.ctdmod.client.guide;

import java.util.ArrayDeque;
import java.util.Deque;

import com.mojang.blaze3d.platform.InputConstants;

import net.ctd.ctdmod.client.page.Page;
import net.ctd.ctdmod.client.page.PageRow;
import net.ctd.ctdmod.client.page.PageRule;
import net.ctd.ctdmod.client.page.PageScreen;
import net.ctd.ctdmod.client.page.PageSides;
import net.ctd.ctdmod.client.page.PageSign;
import net.ctd.ctdmod.client.ui.UiAnchor;
import net.ctd.ctdmod.client.ui.UiContainer;
import net.ctd.ctdmod.client.ui.UiElement;
import net.ctd.ctdmod.client.ui.UiTheme;
import net.ctd.ctdmod.client.ui.widget.UiScrollPanel;
import net.ctd.ctdmod.client.ui.widget.UiSpacer;
import net.ctd.ctdmod.client.ui.widget.UiTextField;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.components.EditBox;
import net.minecraft.resources.ResourceLocation;

/** The guide of the formations: its contents on the left, the open page on the right. */
public class GuideScreen extends PageScreen {
    private static final int MAX_WIDTH = 444;
    private static final int MAX_HEIGHT = 244;
    private static final int COLUMN_GAP = 14;
    private static final int GAP = 5;
    /** Share of the width for the contents. */
    private static final float CONTENTS_SHARE = 0.34f;
    private static final int LINE_GAP = 3;
    private static final int CHAPTER_GAP = 4;
    /** Room kept by a scroll panel for its bar. */
    private static final int SCROLLBAR_ROOM = 6;
    private static final int SIGN = 7;
    private static final int SIGN_GAP = 3;
    private static final int BACK_WIDTH = 50;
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

    private int contentsWidth() {
        return Math.round((pageWidth(MAX_WIDTH) - COLUMN_GAP) * CONTENTS_SHARE);
    }

    @Override
    protected void build() {
        contentsPanel = UiContainer.column(GAP, buildSearch(), buildContents());
        showPage();
    }

    private UiElement buildSearch() {
        String written = searchBox == null ? "" : searchBox.getValue();
        UiTextField field = Page.field(font, contentsWidth(), GuideWriter.text("search"), SEARCH_MAX_LENGTH);
        searchBox = addWidget(field.box());
        searchBox.setValue(written);
        searchBox.setResponder(search::set);
        return field;
    }

    private UiScrollPanel buildContents() {
        int listWidth = contentsWidth() - SCROLLBAR_ROOM;
        UiScrollPanel panel = new UiScrollPanel(pageHeight(MAX_HEIGHT) - Page.BUTTON_HEIGHT - GAP, CHAPTER_GAP);
        for (GuideContents.Chapter chapter : contents.chapters()) {
            UiContainer list = UiContainer.column(0);
            chapter.pages().forEach(entry -> list.add(name(entry, listWidth)));
            panel.add(UiContainer.column(1, heading(chapter, listWidth), new PageRule(listWidth, UiTheme.PANEL_BORDER),
                    list.visibleWhen(() -> isUnfolded(chapter))).visibleWhen(() -> search.findsIn(chapter)));
        }
        panel.add(Page.hint(GuideWriter.text("search.none")).wrap(listWidth)
                .visibleWhen(() -> contents.chapters().stream().noneMatch(search::findsIn)));
        return panel;
    }

    /** The name of a page, in line with the titles of the chapters. */
    private UiElement name(GuidePage entry, int width) {
        int indent = SIGN + SIGN_GAP;
        return new PageRow(width, () -> isOpen(entry), (mouseX, mouseY) -> open(entry),
                UiContainer.row(0, new UiSpacer(indent, 0), Page.note(entry.title())
                        .color(() -> isOpen(entry) ? UiTheme.TEXT_TITLE : UiTheme.TEXT)
                        .wrap(width - PageRow.PADDING * 2 - indent))).visibleWhen(() -> search.finds(entry));
    }

    private UiElement heading(GuideContents.Chapter chapter, int width) {
        return new PageRow(width, () -> false, (mouseX, mouseY) -> toggle(chapter), UiContainer.row(SIGN_GAP,
                sign(PageSign.Sign.ARROW.down()).visibleWhen(() -> isUnfolded(chapter)),
                sign(PageSign.Sign.ARROW).visibleWhen(() -> !isUnfolded(chapter)),
                Page.title(chapter.title()).wrap(width - PageRow.PADDING * 2 - SIGN - SIGN_GAP)));
    }

    private static UiElement sign(PageSign.Drawing drawing) {
        return new PageSign(drawing, SIGN, UiTheme.TEXT_TITLE);
    }

    private boolean isOpen(GuidePage entry) {
        return entry.id().equals(page.id());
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

    private void showPage() {
        GuideBookmark.set(page.id());
        int width = pageWidth(MAX_WIDTH) - contentsWidth() - COLUMN_GAP;
        UiElement header = Page.heading(new PageSides(width,
                Page.bigTitle(page.title()).wrap(width - BACK_WIDTH - GAP),
                Page.button(BACK_WIDTH, GuideWriter.text("back"), this::goBack)
                        .enabledWhen(() -> !previous.isEmpty())), width);
        header.measure(font); // A long name takes several lines
        UiScrollPanel text = new UiScrollPanel(pageHeight(MAX_HEIGHT) - header.height() - GAP, LINE_GAP);
        page.write(new GuideWriter(text, width - SCROLLBAR_ROOM, this::open));
        ui().clear();
        add(UiContainer.row(COLUMN_GAP, contentsPanel, UiContainer.column(GAP, header, text)), UiAnchor.CENTER, 0);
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
}
