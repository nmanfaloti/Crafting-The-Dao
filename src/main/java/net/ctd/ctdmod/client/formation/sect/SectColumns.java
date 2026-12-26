package net.ctd.ctdmod.client.formation.sect;

import java.util.function.BooleanSupplier;

import net.ctd.ctdmod.client.page.Page;
import net.ctd.ctdmod.client.ui.UiContainer;
import net.ctd.ctdmod.client.ui.UiElement;

/**
 * A list on the left of a tab and what was chosen in it on the right. On a narrow screen, one takes the place of the
 * other.
 *
 * @param both whether there is room for the two
 */
record SectColumns(boolean both, int listWidth, int detailWidth) {
    static final int GAP = 5;
    private static final int COLUMN_GAP = 14;
    private static final int BACK_WIDTH = 88;
    /** Share of the width for the list. */
    private static final float LIST_SHARE = 0.52f;
    private static final int MIN_WIDTH_FOR_BOTH = 370;

    static SectColumns of(int width) {
        boolean both = width >= MIN_WIDTH_FOR_BOTH;
        int list = both ? Math.round((width - COLUMN_GAP) * LIST_SHARE) : width;
        return new SectColumns(both, list, both ? width - COLUMN_GAP - list : width);
    }

    /** What is left for the detail, out of the height of a column. */
    int detailHeight(int height) {
        return both ? height : height - Page.BUTTON_HEIGHT - GAP;
    }

    /**
     * @param showsList whether the list shows, when there is only room for one
     * @param back      goes back to the list
     */
    UiElement arrange(UiElement list, UiElement detail, BooleanSupplier showsList, Runnable back) {
        return both ? UiContainer.row(COLUMN_GAP, list, detail)
                : UiContainer.column(0, UiContainer.column(0, list).visibleWhen(showsList),
                        UiContainer.column(GAP, Page.button(BACK_WIDTH, SectScreen.text("back"), back), detail)
                                .visibleWhen(() -> !showsList.getAsBoolean()));
    }
}
