package net.ctd.ctdmod.client.ui;

/** Where a root element sits on the screen. */
public enum UiAnchor {
    TOP_LEFT(0f, 0f), TOP(0.5f, 0f), TOP_RIGHT(1f, 0f),
    LEFT(0f, 0.5f), CENTER(0.5f, 0.5f), RIGHT(1f, 0.5f),
    BOTTOM_LEFT(0f, 1f), BOTTOM(0.5f, 1f), BOTTOM_RIGHT(1f, 1f);

    private final float fx;
    private final float fy;

    UiAnchor(float fx, float fy) {
        this.fx = fx;
        this.fy = fy;
    }

    /** X of an element of the given width, {@code margin} pixels away from the screen edge. */
    public int x(int screenWidth, int elementWidth, int margin) {
        return Math.round((screenWidth - elementWidth) * fx + margin * (1f - 2f * fx));
    }

    public int y(int screenHeight, int elementHeight, int margin) {
        return Math.round((screenHeight - elementHeight) * fy + margin * (1f - 2f * fy));
    }
}
