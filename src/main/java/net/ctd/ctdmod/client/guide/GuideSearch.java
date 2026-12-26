package net.ctd.ctdmod.client.guide;

import java.util.IdentityHashMap;
import java.util.Map;

import net.ctd.ctdmod.client.ui.UiSearch;

/** Finds the pages of the guide by a part of their name. */
final class GuideSearch {
    private final Map<GuidePage, String> titles = new IdentityHashMap<>();
    private final UiSearch search = new UiSearch();

    /** @param text written by the player */
    void set(String text) {
        search.set(text);
    }

    boolean isEmpty() {
        return search.isEmpty();
    }

    boolean finds(GuidePage page) {
        return isEmpty() || search.isIn(
                titles.computeIfAbsent(page, one -> UiSearch.simplify(one.title().getString())));
    }

    boolean findsIn(GuideContents.Chapter chapter) {
        return chapter.pages().stream().anyMatch(this::finds);
    }
}
