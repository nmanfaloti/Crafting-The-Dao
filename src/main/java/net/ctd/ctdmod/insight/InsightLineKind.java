package net.ctd.ctdmod.insight;

/**
 * The kinds of tooltip lines and how each is shown. Add a kind by adding a constant.
 */
public enum InsightLineKind {
    /** What the block is doing. */
    STATUS(0xFFF2E6C9, "•", true, false),
    /** Something that blocks the block from working; shown even without the insight. */
    PROBLEM(0xFFFF6A55, "⚠", false, false),
    /** What the player should do next. */
    NEXT_STEP(0xFFE8C26E, "▶", true, false),
    /** Something the block still needs. */
    MISSING(0xFFFF8A3D, "✚", true, false),
    /** Extra information, shown while sneaking. */
    DETAIL(0xFFB0A588, "·", true, true);

    private final int color;
    private final String icon;
    private final boolean needsInsight;
    private final boolean sneakOnly;

    /**
     * @param color        ARGB colour of the line
     * @param icon         character drawn before the text
     * @param needsInsight hidden from players without the insight
     * @param sneakOnly    only shown while sneaking
     */
    InsightLineKind(int color, String icon, boolean needsInsight, boolean sneakOnly) {
        this.color = color;
        this.icon = icon;
        this.needsInsight = needsInsight;
        this.sneakOnly = sneakOnly;
    }

    public int color() {
        return color;
    }

    public String icon() {
        return icon;
    }

    /** Whether a line of this kind is shown to a player with or without the insight, sneaking or not. */
    public boolean isVisible(boolean hasInsight, boolean sneaking) {
        return (hasInsight || !needsInsight) && (sneaking || !sneakOnly);
    }
}
