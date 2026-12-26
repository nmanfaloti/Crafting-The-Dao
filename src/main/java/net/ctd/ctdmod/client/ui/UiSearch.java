package net.ctd.ctdmod.client.ui;

import java.text.Normalizer;
import java.util.Locale;
import java.util.regex.Pattern;

/** What a player searches in a list, whatever the accents and the capital letters. */
public final class UiSearch {
    private static final Pattern ACCENTS = Pattern.compile("\\p{M}+");

    private String searched = "";

    /** @param text written by the player */
    public void set(String text) {
        searched = simplify(text.strip());
    }

    public boolean isEmpty() {
        return searched.isEmpty();
    }

    /** @param simplified see {@link #simplify} */
    public boolean isIn(String simplified) {
        return simplified.contains(searched);
    }

    /** A text without what the search does not look at. */
    public static String simplify(String text) {
        return ACCENTS.matcher(Normalizer.normalize(text, Normalizer.Form.NFD)).replaceAll("")
                .replace("œ", "oe").replace("Œ", "oe").toLowerCase(Locale.ROOT);
    }
}
